package id.laukpauk.ui.common

/** The URLs of the server's images, for [NetworkImage]: the API sends full URLs. */
object Images {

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
    fun user(photo: String?): String = https(photo)

    /** A hero banner picture: the full URL `GET buyer/banners` sends. */
    fun banner(photo: String?): String = https(photo)

    /** A voucher picture: the full URL `GET buyer/vouchers` sends. */
    fun voucher(photo: String?): String = https(photo)

    /** A recipe photo: the full URL `buyer/recipes` sends. */
    fun recipe(photo: String?): String = https(photo)

    /** A product category photo: the full URL `buyer/product_categories` sends. */
    fun productCategory(photo: String?): String = https(photo)

    /** A product photo: the full URL `GET buyer/products` (and the sections, cart, ...) sends. */
    fun product(photo: String?): String = https(photo)
}
