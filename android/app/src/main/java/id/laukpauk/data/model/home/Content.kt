package id.laukpauk.data.model.home;

import java.util.ArrayList;
import java.util.List;

/**
 * A section of the home or search screen ({@code GET buyer/contents}): a row of products, or banners that each open
 * one of what the section links to.
 */
public class Content {
    public String id;
    /** The section's title. */
    public String divisionName;
    public boolean product;
    /** Banner sections: the {@link id.laukpauk.ui.startup.MainRouter} route a banner opens ("products", "recipes", ...). */
    public String route;
    /** The section's items (its newest ones on the home screen). */
    public List<ContentItem> items = new ArrayList<>();

    public boolean isProduct() {
        return product;
    }
}
