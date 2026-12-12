package id.laukpauk.data.model.home;

import com.squareup.moshi.Json;

import java.util.List;

/** Response envelopes of the home endpoints. */
public final class HomeResponses {
    private HomeResponses() {}

    public static class Banners {
        /** {@code GET buyer/banners}: the backend envelope's {@code data}. */
        public List<Banner> data;
    }


    /** {@code GET buyer/contents}: the backend envelope's {@code data}, a screen's visible sections. */
    public static class ContentList {
        public List<ContentData> data;
    }

    /** {@code GET buyer/contents/:id}: the backend envelope's {@code data}, a section with all its items. */
    public static class ContentOne {
        public ContentData data;
    }

    /** A section as the API sends it; {@link #toContent()} is what the screens use. */
    public static class ContentData {
        /** {@code content_type} of a products section; banners are 1. */
        public static final int TYPE_PRODUCTS = 0;

        public String id;
        public String title;
        @Json(name = "content_type")
        public int contentType;
        /** Banner sections: products, promotions, recipes or vouchers. */
        public String link;
        public List<ContentItemData> items;

        public Content toContent() {
            Content c = new Content();
            c.id = id;
            c.divisionName = title;
            c.product = contentType == TYPE_PRODUCTS;
            c.route = routeOf(link);
            if (items != null) {
                for (ContentItemData d : items) {
                    ContentItem item = d.toContentItem();
                    if (item != null) {
                        c.items.add(item);
                    }
                }
            }
            return c;
        }

        /** The MainRouter route that opens a link's {@code link_id} (as the legacy konten routes). */
        static String routeOf(String link) {
            if (link == null) {
                return null;
            }
            switch (link) {
                case "products":
                    return "produk";
                case "recipes":
                    return "resep";
                case "promotions":
                    return "promo";
                case "vouchers":
                    return "voucher";
                default:
                    return null;
            }
        }
    }

    public static class ContentItemData {
        public String id;
        /** Products sections: the product. */
        public id.laukpauk.data.model.product.BuyerProduct product;
        /** Banner sections: the picture's full URL ({@code photo_url}). */
        @Json(name = "photo_url")
        public String photo;
        @Json(name = "link_id")
        public String linkId;
        public String caption;

        /** Null for a product item without its product. */
        ContentItem toContentItem() {
            ContentItem item = new ContentItem();
            if (product != null) {
                HomeProduct p = product.toHomeProduct();
                item.id = p.id;
                item.name = p.name;
                item.photo = p.photo;
                item.productCategoryName = p.productCategoryName;
                item.shortDescription = p.shortDescription;
                item.stockAvailable = p.stockAvailable;
            } else if (photo != null) {
                item.id = id;
                item.item = photo;
                item.choice = linkId;
            } else {
                return null;
            }
            item.remarks = caption;
            return item;
        }
    }

    /** {@code GET buyer/product_categories}: the backend envelope's {@code data}, a page of categories. */
    public static class CategoryList {
        public CategoryPage data;
    }

    public static class CategoryPage {
        public CategoryLinks links;
        public List<ProductCategory> rows;
    }

    /** {@code next} is the full URL of the next page; empty on the last one. */
    public static class CategoryLinks {
        public String next;
    }
}
