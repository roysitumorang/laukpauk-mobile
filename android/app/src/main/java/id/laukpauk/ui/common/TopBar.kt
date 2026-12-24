package id.laukpauk.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.ui.theme.LaukpaukTheme

/**
 * The top bar of the detail screens (`view_app_bar` in XML): white, back arrow, centred title, [actions] at the end, a
 * hairline below. [onBack] is null for a first screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier) {
        CenterAlignedTopAppBar(
            title = {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back_ios), stringResource(R.string.back))
                    }
                }
            },
            actions = actions,
            expandedHeight = 56.dp,
            windowInsets = WindowInsets(0), // MainActivity keeps every screen inside the system bars
        )
        HorizontalDivider()
    }
}

@Preview(showBackground = true)
@Composable
private fun TopBarPreview() = LaukpaukTheme { TopBar("Detail Transaksi", onBack = {}) }
