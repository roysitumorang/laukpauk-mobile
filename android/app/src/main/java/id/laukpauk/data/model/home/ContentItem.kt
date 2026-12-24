package id.laukpauk.data.model.home;

/**
 * An item of a section: a product (its {@link HomeProduct} fields) or a banner ({@link #item}, {@link #choice},
 * {@link #remarks}). Built from {@link HomeResponses.ContentItemData}.
 */
public class ContentItem extends HomeProduct {
    /** Banner: the id passed to the section's route; null when it opens nothing in particular. */
    public String choice;
    /** Banner: the picture's full URL. */
    public String item;
    /** The caption. */
    public String remarks;
}
