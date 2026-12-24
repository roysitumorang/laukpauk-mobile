package id.laukpauk.ui.recipe

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.recipe.BuyerRecipe
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.OnScrolledToEnd
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.RefreshableEmptyState
import id.laukpauk.ui.common.SearchField
import id.laukpauk.ui.theme.LaukpaukTheme
import java.util.Locale

private const val DESCRIPTION_MAX = 30

/** The Resep tab: [header], search by name and the recipe cards. */
@Composable
fun RecipeScreen(
    state: LoadState<List<BuyerRecipe>>,
    query: String,
    onSearch: (String) -> Unit,
    onOpen: (BuyerRecipe) -> Unit,
    onLink: (String?) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    header: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        header()
        SearchField(
            rememberTextFieldState(query),
            onSearch,
            Modifier.padding(horizontal = 5.dp, vertical = 10.dp),
            hint = stringResource(R.string.recipe_search_hint),
            onClear = { onSearch("") },
        )
        RefreshBox(state.isLoading, state.isRefreshing, onRefresh, Modifier.weight(1f)) {
            val recipes = state.data.orEmpty()
            if (state.result != null && !state.isLoading && recipes.isEmpty()) {
                RefreshableEmptyState(stringResource(R.string.recipe_empty))
            } else {
                val list = rememberLazyListState()
                OnScrolledToEnd(list, onLoadMore)
                LazyColumn(Modifier.fillMaxSize(), list, PaddingValues(horizontal = 10.dp)) {
                    items(recipes) { RecipeCard(it, { onOpen(it) }, onLink) }
                }
            }
        }
    }
}

/** The photo, darkened, with the name, the start of the description and the links over it. */
@Composable
private fun RecipeCard(recipe: BuyerRecipe, onOpen: () -> Unit, onLink: (String?) -> Unit) {
    Card(
        onOpen,
        Modifier.padding(bottom = 10.dp),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(8.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(160.dp)) {
            NetworkImage(Images.recipe(recipe.photo), null, Modifier.fillMaxSize(), small = true)
            Box(Modifier.fillMaxSize().background(colorResource(R.color.recipe_overlay)))
            Column(Modifier.align(Alignment.BottomStart).padding(start = 15.dp, end = 15.dp, bottom = 10.dp)) {
                val description = recipe.description.orEmpty()
                Text(
                    recipe.name.orEmpty().uppercase(Locale.ROOT),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text(
                    if (description.length > DESCRIPTION_MAX) {
                        stringResource(R.string.recipe_read_more, description.take(DESCRIPTION_MAX))
                    } else {
                        description
                    },
                    Modifier.padding(top = 3.5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
            LinkIcon(
                R.drawable.ic_instagram, stringResource(R.string.recipe_instagram), { onLink(recipe.instagramLink) },
                Modifier.align(Alignment.TopEnd).padding(end = 40.dp),
            )
            LinkIcon(
                R.drawable.ic_send, stringResource(R.string.recipe_facebook), { onLink(recipe.facebookLink) },
                Modifier.align(Alignment.TopEnd).padding(end = 10.dp),
            )
        }
    }
}

@Composable
private fun LinkIcon(@DrawableRes icon: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.width(30.dp).height(40.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), label, Modifier.size(20.dp), tint = Color.White)
    }
}

internal fun previewRecipe() = BuyerRecipe().apply {
    id = "r1"
    name = "Sayur Asem"
    description = "Makanan rumahan yang enak dan gampang dibuat"
}

@Preview(showBackground = true, heightDp = 480)
@Composable
private fun RecipeScreenPreview() = LaukpaukTheme {
    RecipeScreen(
        LoadState(Resource.success(List(2) { previewRecipe() }), isLoading = false), "", {}, {}, {}, {}, {},
    ) {}
}
