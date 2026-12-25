package id.laukpauk.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.model.home.Banner
import id.laukpauk.data.model.home.Content
import id.laukpauk.data.model.home.ContentItem
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.data.model.home.ProductCategory
import id.laukpauk.data.model.home.WalletInfo
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.theme.LaukpaukColors
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency

sealed interface WalletState {
    data object SignedOut : WalletState
    data object Loading : WalletState
    data class Loaded(val info: WalletInfo) : WalletState
}

/** The entries of the wallet card and the screens they open. */
enum class WalletEntry(@StringRes val label: Int, val screen: Screen) {
    WALLET(R.string.home_wallet_balance, Screen.WalletHistory()),
    VOUCHER(R.string.home_wallet_voucher, Screen.Vouchers()),
    POINTS(R.string.home_wallet_points, Screen.PointsHistory),
    REFERRAL(R.string.home_wallet_code, Screen.ReferralCode),
}

/** The blocks of the home page. Null: not loaded yet. */
data class HomeUiState(
    val banners: List<Banner>? = null,
    val wallet: WalletState = WalletState.SignedOut,
    val categories: List<ProductCategory> = emptyList(),
    val buyAgain: List<HomeProduct> = emptyList(),
    val forYou: List<HomeProduct> = emptyList(),
    val products: List<HomeProduct>? = null,
    val recentlyViewed: List<HomeProduct> = emptyList(),
    val sections: List<Content>? = null,
    val isRefreshing: Boolean = false,
)

/** The home page: [header] above the blocks, each on white with a strip of grey between them. */
@Composable
fun HomeScreen(
    state: HomeUiState,
    prices: PriceSource,
    onWallet: (WalletEntry) -> Unit,
    onCategory: (ProductCategory) -> Unit,
    onOpen: (HomeProduct) -> Unit,
    onAllProducts: () -> Unit,
    onClearRecentlyViewed: () -> Unit,
    onSection: (Content) -> Unit,
    onBanner: (Content, ContentItem) -> Unit,
    onRefresh: () -> Unit,
    header: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(LaukpaukColors.Background)) {
        header()
        RefreshBox(isLoading = false, state.isRefreshing, onRefresh, Modifier.weight(1f)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
                Hero(state.banners)
                Wallet(state.wallet, onWallet)
                if (state.categories.isNotEmpty()) {
                    Categories(state.categories, onCategory)
                }
                if (state.buyAgain.isNotEmpty()) {
                    Block {
                        SectionTitle(stringResource(R.string.home_buy_again_title))
                        ProductRow(state.buyAgain, prices, onOpen)
                    }
                }
                if (state.forYou.isNotEmpty()) {
                    ForYou(state.forYou, prices, onOpen)
                }
                ProductSection(state.products, prices, onOpen, onAllProducts)
                if (state.recentlyViewed.isNotEmpty()) {
                    Block {
                        SectionTitle(
                            stringResource(R.string.home_recently_viewed_title),
                            link = stringResource(R.string.home_recently_viewed_clear), onLink = onClearRecentlyViewed,
                        )
                        ProductRow(state.recentlyViewed, prices, onOpen)
                    }
                }
                if (state.sections == null) {
                    CircularProgressIndicator(
                        Modifier.align(Alignment.CenterHorizontally).padding(vertical = 17.dp).size(30.dp),
                        strokeWidth = 3.dp,
                    )
                }
                state.sections?.forEach { Section(it, prices, onOpen, onSection, onBanner) }
            }
        }
    }
}

@Composable
private fun Block(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 14.dp),
        content = content,
    )
}

/** The promo banners, with a dot for each. */
@Composable
private fun Hero(banners: List<Banner>?) {
    val state = rememberPagerState { banners.orEmpty().size }
    AutoAdvance(state)
    Column(Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(2.4f).clip(MaterialTheme.shapes.large).background(LaukpaukColors.BrandTint),
            Alignment.Center,
        ) {
            if (banners == null) {
                CircularProgressIndicator(Modifier.size(30.dp), strokeWidth = 3.dp)
            }
            HorizontalPager(state) { page -> HeroPage(banners.orEmpty()[page]) }
        }
        Row(Modifier.padding(top = 6.dp).height(12.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(state.pageCount) { page ->
                val isCurrent = page == state.currentPage
                Box(
                    Modifier.padding(horizontal = if (isCurrent) 1.dp else 4.dp)
                        .size(if (isCurrent) 12.dp else 6.dp, 6.dp)
                        .background(if (isCurrent) LaukpaukColors.Brand else LaukpaukColors.Outline, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun HeroPage(banner: Banner) {
    Box(Modifier.fillMaxSize()) {
        if (banner.photo.isNullOrBlank()) {
            AssetImage("no-image-img.png", null, Modifier.fillMaxSize())
        } else {
            NetworkImage(Images.banner(banner.photo), null, Modifier.fillMaxSize())
        }
        Column(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
            if (!banner.name.isNullOrBlank()) {
                Text(banner.name.orEmpty(), style = MaterialTheme.typography.bodySmall, color = Color.White)
            }
            if (!banner.description.isNullOrBlank()) {
                Text(
                    banner.description.orEmpty(), Modifier.padding(top = 2.5.dp),
                    style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun Wallet(state: WalletState, onOpen: (WalletEntry) -> Unit) {
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.large)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WalletEntry.entries.forEach { entry ->
            if (entry != WalletEntry.WALLET) {
                VerticalDivider(Modifier.height(28.dp))
            }
            Column(
                Modifier.weight(1f).clickable { onOpen(entry) }.padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(entry.label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                walletValue(entry, state)?.let {
                    Text(
                        it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun walletValue(entry: WalletEntry, state: WalletState): String? = when {
    entry == WalletEntry.REFERRAL -> stringResource(R.string.home_wallet_referral)
    state is WalletState.Loading -> stringResource(R.string.home_wallet_fetching)
    state is WalletState.Loaded -> when (entry) {
        WalletEntry.WALLET -> Currency.formatRupiah(state.info.walletTotal, 0)
        WalletEntry.POINTS -> Currency.formatRupiah(state.info.points, 0)
        else -> {
            val count = state.info.voucherCount.toLong()
            if (count > 0) {
                stringResource(R.string.home_wallet_voucher_count, Currency.formatUnit(count))
            } else {
                stringResource(R.string.home_wallet_no_voucher)
            }
        }
    }
    else -> null
}

/** A round photo over each name. */
@Composable
private fun Categories(categories: List<ProductCategory>, onOpen: (ProductCategory) -> Unit) {
    LazyRow(Modifier.padding(top = 4.dp), contentPadding = PaddingValues(horizontal = 12.dp)) {
        items(categories) { category ->
            Column(
                Modifier.width(68.dp).clickable { onOpen(category) }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                NetworkImage(
                    Images.productCategory(category.photo), null,
                    Modifier.size(52.dp).clip(CircleShape).background(LaukpaukColors.BrandTint), small = true,
                )
                Text(
                    category.name.orEmpty(),
                    Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** "Untuk Anda": the products two by two. */
@Composable
private fun ForYou(products: List<HomeProduct>, prices: PriceSource, onOpen: (HomeProduct) -> Unit) = Block {
    SectionTitle(stringResource(R.string.home_for_you_title))
    products.chunked(2).forEach { pair ->
        Row(Modifier.height(IntrinsicSize.Min)) {
            pair.forEach { ProductTile(it, prices, { onOpen(it) }, Modifier.weight(1f).fillMaxHeight()) }
            if (pair.size == 1) {
                Box(Modifier.weight(1f))
            }
        }
    }
}

/** A konten block: a row of products with "Lihat Semua", or banners. */
@Composable
private fun Section(
    section: Content,
    prices: PriceSource,
    onOpen: (HomeProduct) -> Unit,
    onViewAll: (Content) -> Unit,
    onBanner: (Content, ContentItem) -> Unit,
) = Block {
    SectionTitle(
        section.divisionName.orEmpty(),
        link = if (section.isProduct) stringResource(R.string.home_view_all) else null,
        onLink = { onViewAll(section) },
    )
    when {
        section.items.isEmpty() -> EmptyBlock()
        section.isProduct -> ProductRow(section.items, prices, onOpen)
        else -> BannerPager(section.items, { onBanner(section, it) })
    }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun HomeScreenPreview() = LaukpaukTheme {
    val products = listOf(previewHomeProduct(), previewHomeProduct("Bebek"))
    val state = HomeUiState(
        banners = listOf(Banner().apply { name = "Selamat datang" }, Banner()),
        wallet = WalletState.Loaded(WalletInfo(25000, 2, 1500)),
        categories = listOf(ProductCategory().apply { name = "Sayur" }),
        forYou = products,
        products = products,
        sections = emptyList(),
    )
    HomeScreen(state, PreviewPrices, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}) {}
}
