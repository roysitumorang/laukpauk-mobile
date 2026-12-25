package id.laukpauk.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.home.ProductCategory
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.Loading
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.SearchField
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.theme.LaukpaukTheme
import java.util.Locale

/** Every product category whose name contains [query], three beside each other. */
@Composable
fun AllCategoriesScreen(
    state: LoadState<List<ProductCategory>>,
    query: String,
    onSearch: (String) -> Unit,
    onOpen: (ProductCategory) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(colorResource(R.color.alice_blue))) {
        TopBar(stringResource(R.string.home_all_categories_title), onBack)
        if (state.result == null) {
            Loading()
            return@Column
        }
        LowercaseSearchField(
            query, onSearch, stringResource(R.string.home_search_category_hint),
            Modifier.padding(start = 7.5.dp, top = 10.dp, end = 7.5.dp, bottom = 7.5.dp),
        )
        RefreshBox(isLoading = false, state.isRefreshing, onRefresh, Modifier.weight(1f)) {
            val categories = state.data.orEmpty().filter { it.name.orEmpty().contains(query, ignoreCase = true) }
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize().padding(horizontal = 7.5.dp)) {
                items(categories) { CategoryTile(it, { onOpen(it) }) }
                if (categories.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { EmptyBlock(stringResource(R.string.home_category_empty)) }
                }
            }
        }
    }
}

/** A search field that turns what is searched for into lower case. */
@Composable
private fun LowercaseSearchField(query: String, onSearch: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    val text = rememberTextFieldState(query)
    SearchField(
        text,
        {
            val lower = it.lowercase(Locale.getDefault())
            text.setTextAndPlaceCursorAtEnd(lower)
            onSearch(lower)
        },
        modifier,
        hint,
        onClear = { onSearch("") },
    )
}

@Composable
private fun CategoryTile(category: ProductCategory, onOpen: () -> Unit) {
    Box(Modifier.padding(2.5.dp).aspectRatio(1f).clip(MaterialTheme.shapes.medium).clickable(onClick = onOpen)) {
        NetworkImage(Images.productCategory(category.photo), null, Modifier.fillMaxSize(), small = true)
        Box(Modifier.fillMaxSize().background(colorResource(R.color.home_overlay_40)))
        Text(
            category.name.orEmpty(),
            Modifier.align(Alignment.BottomStart).padding(7.5.dp),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
        )
    }
}

@Preview(showBackground = true, heightDp = 480)
@Composable
private fun AllCategoriesScreenPreview() = LaukpaukTheme {
    val categories = listOf("Sayur", "Buah").map { name -> ProductCategory().apply { this.name = name } }
    AllCategoriesScreen(LoadState(Resource.success(categories), isLoading = false), "", {}, {}, {}, {})
}
