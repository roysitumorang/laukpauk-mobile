package id.laukpauk.data.model.home

/**
 * A section of the home or search screen (`GET buyer/contents`): a row of products, or banners that each open
 * one of what the section links to.
 */
class Content {
    @JvmField var id: String? = null
    /** The section's title. */
    @JvmField var divisionName: String? = null
    @JvmField var product: Boolean = false
    /** Banner sections: the [id.laukpauk.ui.startup.MainRouter] route a banner opens ("products", "recipes", ...). */
    @JvmField var route: String? = null
    /** The section's items (its newest ones on the home screen). */
    @JvmField var items: MutableList<ContentItem> = ArrayList()

    val isProduct: Boolean
        get() = product
}
