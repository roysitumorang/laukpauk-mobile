package id.laukpauk.data.model.home

/**
 * An item of a section: a product (its [HomeProduct] fields) or a banner ([item], [choice],
 * [remarks]). Built from [HomeResponses.ContentItemData].
 */
class ContentItem : HomeProduct() {
    /** Banner: the id passed to the section's route; null when it opens nothing in particular. */
    @JvmField var choice: String? = null
    /** Banner: the picture's full URL. */
    @JvmField var item: String? = null
    /** The caption. */
    @JvmField var remarks: String? = null
}
