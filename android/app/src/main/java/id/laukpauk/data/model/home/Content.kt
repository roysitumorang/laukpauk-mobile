package id.laukpauk.data.model.home

/**
 * A section of the home or search screen (`GET buyer/contents`): a row of products, or banners that each open
 * one of what the section links to.
 */
class Content {
    var id: String? = null
    /** The section's title. */
    var divisionName: String? = null
    var product: Boolean = false
    /** Banner sections: the [id.laukpauk.ui.startup.MainRouter] route a banner opens ("products", "recipes", ...). */
    var route: String? = null
    /** The section's items (its newest ones on the home screen). */
    var items: MutableList<ContentItem> = ArrayList()

    val isProduct: Boolean
        get() = product
}
