package id.laukpauk.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.model.home.Content
import id.laukpauk.data.model.home.ContentItem
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.data.model.search.SearchHistory
import id.laukpauk.data.model.search.SearchSuggestion
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.OnScrolledToEnd
import id.laukpauk.ui.home.BannerPager
import id.laukpauk.ui.home.ContentSection
import id.laukpauk.ui.home.PreviewPrices
import id.laukpauk.ui.home.PriceSource
import id.laukpauk.ui.home.ProductSection
import id.laukpauk.ui.home.SectionTitle
import id.laukpauk.ui.home.previewHomeProduct
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Dates
import java.util.Locale

/** What the search shows while nothing is searched for. [products] is null until they are loaded. */
data class SearchBrowse(
    val history: List<SearchHistory> = emptyList(),
    val products: List<HomeProduct>? = null,
    val sections: List<ContentSection> = emptyList(),
)

/** The search field above either [browse] or, once the field is focused or has text, what was found. */
@Composable
fun SearchScreen(
    state: SearchState,
    browse: SearchBrowse,
    prices: PriceSource,
    onTerm: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onLoadMore: () -> Unit,
    onOpenResult: (String?) -> Unit,
    onOpenProduct: (String?) -> Unit,
    onAllProducts: () -> Unit,
    onBanner: (Content, ContentItem) -> Unit,
    onRemoveHistory: (SearchHistory) -> Unit,
    onClearHistory: () -> Unit,
    onBack: () -> Unit,
) {
    val term = rememberTextFieldState()
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val isSearching = isFocused || term.text.isNotEmpty()
    LaunchedEffect(term) { snapshotFlow { term.text.toString() }.collect { onTerm(it) } }

    Column(Modifier.fillMaxSize()) {
        Field(term, interactions, isSearching, onSubmit, onBack)
        if (isSearching) {
            Results(state, onOpenResult, onLoadMore)
        } else {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 15.dp, end = 15.dp, bottom = 15.dp)) {
                if (browse.history.isNotEmpty()) {
                    History(browse.history, term::setTextAndPlaceCursorAtEnd, onRemoveHistory, onClearHistory)
                }
                ProductSection(browse.products, prices, { onOpenProduct(it.id) }, onAllProducts)
                browse.sections.forEach { Section(it, onOpenResult, onBanner) }
            }
        }
    }
}

@Composable
private fun Field(
    term: TextFieldState,
    interactions: MutableInteractionSource,
    isSearching: Boolean,
    onSubmit: (String) -> Unit,
    onBack: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val grey = colorResource(R.color.grey)
    val style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp)
    Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack, Modifier.size(56.dp)) {
            Icon(painterResource(R.drawable.ic_arrow_back_ios), stringResource(R.string.search_back), Modifier.size(20.dp), grey)
        }
        BasicTextField(
            term,
            Modifier.weight(1f),
            textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            onKeyboardAction = {
                focus.clearFocus()
                onSubmit(term.text.toString())
            },
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = interactions,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorator = { field ->
                Box {
                    if (term.text.isEmpty()) {
                        Text(stringResource(R.string.search_field_hint), style = style, color = grey, maxLines = 1)
                    }
                    field()
                }
            },
        )
        if (isSearching) {
            IconButton({
                term.clearText()
                focus.clearFocus()
            }) {
                Icon(
                    painterResource(R.drawable.ic_cancel), stringResource(R.string.search_delete),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun Results(state: SearchState, onOpen: (String?) -> Unit, onLoadMore: () -> Unit) {
    when (state) {
        SearchState.Prompt -> Message("product.png", stringResource(R.string.search_prompt))
        is SearchState.Empty -> Message("empty.png", stringResource(R.string.search_not_found, state.term))
        SearchState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator(Modifier.size(30.dp), strokeWidth = 3.dp)
        }
        is SearchState.Results -> {
            val list = rememberLazyListState()
            OnScrolledToEnd(list, onLoadMore)
            LazyColumn(Modifier.fillMaxSize(), list) {
                items(state.suggestions) { SuggestionRow(it, onOpen = { onOpen(it.id) }) }
            }
        }
    }
}

@Composable
private fun Message(image: String, text: String) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        AssetImage(image, null, Modifier.width(112.dp), ContentScale.FillWidth)
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** A found product: photo, a tag with its type, and its name. */
@Composable
private fun SuggestionRow(suggestion: SearchSuggestion, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 8.dp),
        Arrangement.spacedBy(16.dp),
        Alignment.CenterVertically,
    ) {
        if (suggestion.productPhoto.isNullOrEmpty()) {
            AssetImage("laukpauk.png", null, Modifier.size(50.dp))
        } else {
            NetworkImage(Images.product(suggestion.productPhoto), null, Modifier.size(50.dp).clip(CircleShape), small = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
            val type = suggestion.typeName
                ?: stringResource(if (suggestion.isPackage) R.string.search_type_package else R.string.search_type_product)
            Text(
                type.uppercase(Locale.ROOT),
                Modifier
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(7.5.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = Color.White,
            )
            Text(
                suggestion.productName.orEmpty().ifEmpty { stringResource(R.string.search_product_heading_empty) },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The last searches; tapping one searches it again. */
@Composable
private fun History(
    history: List<SearchHistory>,
    onSearch: (String) -> Unit,
    onRemove: (SearchHistory) -> Unit,
    onClear: () -> Unit,
) {
    val grey = colorResource(R.color.grey)
    Column(
        Modifier
            .padding(bottom = 15.dp)
            .background(colorResource(R.color.home_history_bg), MaterialTheme.shapes.medium)
            .padding(10.dp),
    ) {
        Row(Modifier.padding(bottom = 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_history), null, tint = grey)
            Text(
                stringResource(R.string.search_history_title), Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium, fontSize = 14.sp,
            )
            Text(
                stringResource(R.string.search_history_clear),
                Modifier.clickable(role = Role.Button, onClick = onClear),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        history.forEach { item ->
            Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable { onSearch(item.title.orEmpty()) }.padding(horizontal = 5.dp)) {
                    Text(item.title.orEmpty(), style = MaterialTheme.typography.bodyMedium, fontSize = 14.sp, color = grey)
                    Text(
                        // the server's time is RFC 3339, the phone's already "H:m:s d/M/yyyy"
                        if (item.id != null) Dates.dateTime(item.onTime) else item.onTime.orEmpty(),
                        Modifier.padding(top = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton({ onRemove(item) }, Modifier.size(32.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_close), stringResource(R.string.search_history_remove),
                        Modifier.size(16.dp), colorResource(R.color.text_muted),
                    )
                }
            }
        }
    }
}

/** A section of the search screen: product rows or banners. */
@Composable
private fun Section(section: ContentSection, onOpen: (String?) -> Unit, onBanner: (Content, ContentItem) -> Unit) {
    Column(Modifier.padding(bottom = 15.dp)) {
        SectionTitle(section.content.divisionName.orEmpty())
        val items = section.items.orEmpty()
        when {
            items.isEmpty() -> Unit
            section.content.isProduct -> items.forEach { ProductLine(it, onOpen = { onOpen(it.id) }) }
            else -> BannerPager(items, { onBanner(section.content, it) })
        }
    }
}

@Composable
private fun ProductLine(product: HomeProduct, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 8.dp),
        Arrangement.spacedBy(16.dp),
        Alignment.CenterVertically,
    ) {
        NetworkImage(Images.product(product.photo), null, Modifier.size(50.dp).clip(CircleShape), small = true)
        Column {
            Text(product.name.orEmpty(), style = MaterialTheme.typography.bodyMedium, fontSize = 14.sp)
            Text(
                product.productCategoryName.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun SearchScreenPreview() = LaukpaukTheme {
    val browse = SearchBrowse(listOf(SearchHistory("tempe", "10:01:00 24/12/2026")), listOf(previewHomeProduct()))
    SearchScreen(SearchState.Prompt, browse, PreviewPrices, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {}, {})
}

@Preview(showBackground = true)
@Composable
private fun SuggestionPreview() = LaukpaukTheme {
    SuggestionRow(SearchSuggestion().apply { productName = "Tahu Putih" }, {})
}
