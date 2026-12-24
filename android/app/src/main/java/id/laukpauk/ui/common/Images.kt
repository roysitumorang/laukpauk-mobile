package id.laukpauk.ui.common

import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import id.laukpauk.R

/**
 * Image loading with Glide, for the XML screens (Compose: [NetworkImage], [AssetImage]). Bundled images live in
 * `assets/img/`; server images are the full URLs the API sends.
 */
object Images {

    /** A bundled image, e.g. `Images.asset(iv, "notifications/order.png")`. */
    @JvmStatic
    fun asset(view: ImageView, pathInAssetsImg: String?) {
        Glide.with(view).load("file:///android_asset/img/$pathInAssetsImg").into(view)
    }

    /** A server image with the "no image" placeholder while loading and on error. */
    @JvmStatic
    fun url(view: ImageView, url: String?) {
        Glide.with(view).load(url).apply(orNoImage(RequestOptions())).into(view)
    }

    /** Same as [url], cropped to a circle. */
    @JvmStatic
    fun circle(view: ImageView, url: String?) {
        Glide.with(view).load(url).apply(orNoImage(RequestOptions.circleCropTransform())).into(view)
    }

    /**
     * A server photo in a list or a tile: its small copy (400 px wide, made by the backend at upload), falling back to
     * the photo itself when there is none (photos stored before small copies existed).
     */
    @JvmStatic
    fun small(view: ImageView, url: String?) = small(view, url, orNoImage(RequestOptions()))

    /** Same as [small], cropped to a circle. */
    @JvmStatic
    fun smallCircle(view: ImageView, url: String?) =
        small(view, url, orNoImage(RequestOptions.circleCropTransform()))

    private fun small(view: ImageView, url: String?, options: RequestOptions) {
        Glide.with(view).load(smallCopy(url))
            .apply(options)
            .error(Glide.with(view).load(url).apply(options))
            .into(view)
    }

    private fun orNoImage(options: RequestOptions): RequestOptions =
        options.placeholder(R.drawable.no_image).error(R.drawable.no_image)

    /** A stored photo's small copy: .../0190...ab.webp -> .../0190...ab_thumb.webp; other URLs as they are. */
    internal fun smallCopy(url: String?): String {
        val u = url.orEmpty()
        return if (u.endsWith(".webp") && !u.endsWith("_thumb.webp")) u.removeSuffix(".webp") + "_thumb.webp" else u
    }

    /** A full image URL from the API, `http://` upgraded to `https://` (the app allows no cleartext). */
    private fun https(photo: String?): String {
        val p = photo.orEmpty().trim()
        return if (p.startsWith("http://", ignoreCase = true)) "https://" + p.substring(7) else p
    }

    /** A user photo: the full URL `GET buyer/users/me` sends. */
    @JvmStatic
    fun user(photo: String?): String = https(photo)

    /** A hero banner picture: the full URL `GET buyer/banners` sends. */
    @JvmStatic
    fun banner(photo: String?): String = https(photo)

    /** A voucher picture: the full URL `GET buyer/vouchers` sends. */
    @JvmStatic
    fun voucher(photo: String?): String = https(photo)

    /** A recipe photo: the full URL `buyer/recipes` sends. */
    @JvmStatic
    fun recipe(photo: String?): String = https(photo)

    /** A product category photo: the full URL `buyer/product_categories` sends. */
    @JvmStatic
    fun productCategory(photo: String?): String = https(photo)

    /** A product photo: the full URL `GET buyer/products` (and the sections, cart, ...) sends. */
    @JvmStatic
    fun product(photo: String?): String = https(photo)
}
