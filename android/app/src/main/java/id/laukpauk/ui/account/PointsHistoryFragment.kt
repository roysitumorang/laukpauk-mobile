package id.laukpauk.ui.account

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.account.BuyerPoint
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.AuthGate
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency

/** The points history of the signed-in user. */
class PointsHistoryFragment : Fragment() {

    private val viewModel: PointsHistoryViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { PointsHistoryViewModel(c.userRepository) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val history = viewModel.history
            val tab by history.tab.collectAsStateWithLifecycle()
            val state by history.rows.state.collectAsStateWithLifecycle()
            PointsHistoryScreen(
                tab, state, history::select, history.rows::refresh, history::loadMore,
                onBack = { findNavController().navigateUp() },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        AuthGate.require(this) { viewModel.history.rows.start() }
    }
}

@Composable
private fun PointsHistoryScreen(
    tab: Int,
    state: LoadState<List<BuyerPoint>>,
    onSelect: (Int) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.account_points_title), onBack)
        AccountCard(Modifier.weight(1f).padding(9.dp)) {
            Text(
                stringResource(R.string.account_your_points),
                Modifier.padding(start = 10.dp, top = 20.dp, end = 10.dp, bottom = 5.dp),
                style = MaterialTheme.typography.titleLarge,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
            HistoryTabs(
                listOf(R.string.account_wallet_tab_all, R.string.account_wallet_tab_referral, R.string.account_points_tab_shopping),
                tab, state, R.string.account_points_empty, onSelect, onRefresh, onLoadMore,
            ) { _, point -> PointRow(point) }
        }
    }
}

/** The points earned or spent and what for. */
@Composable
private fun PointRow(point: BuyerPoint) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AssetImage("points.png", null, Modifier.size(35.dp))
        Column(Modifier.padding(start = 16.dp)) {
            Text(
                Currency.formatRupiah(point.amount, 0),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colorResource(if (point.amount >= 0) R.color.text_success else R.color.text_danger),
            )
            Text(
                point.description.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 480)
@Composable
private fun PointsHistoryScreenPreview() = LaukpaukTheme {
    val point = BuyerPoint().apply {
        amount = 2500
        description = "Belanja"
    }
    PointsHistoryScreen(0, LoadState(Resource.success(listOf(point)), isLoading = false), {}, {}, {}, {})
}
