package id.laukpauk.ui.common;

import android.widget.ImageView;

import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;

import id.laukpauk.R;

/**
 * Image loading with Glide. Bundled images live in {@code assets/img/}; server images are the full URLs the API
 * sends.
 */
public final class Images {
    private Images() {}

    /** A bundled image, e.g. {@code Images.asset(iv, "notifications/order.png")}. */
    public static void asset(ImageView view, String pathInAssetsImg) {
        Glide.with(view).load("file:///android_asset/img/" + pathInAssetsImg).into(view);
    }

    /** A server image with the "no image" placeholder while loading and on error. */
    public static void url(ImageView view, String url) {
        Glide.with(view).load(url)
                .apply(new RequestOptions().placeholder(R.drawable.no_image).error(R.drawable.no_image))
                .into(view);
    }

    /** Same as {@link #url}, cropped to a circle. */
    public static void circle(ImageView view, String url) {
        Glide.with(view).load(url)
                .apply(RequestOptions.circleCropTransform().placeholder(R.drawable.no_image).error(R.drawable.no_image))
                .into(view);
    }

    /**
     * A server photo in a list or a tile: its small copy (400 px wide, made by the backend at upload), falling back to
     * the photo itself when there is none (photos stored before small copies existed).
     */
    public static void small(ImageView view, String url) {
        RequestOptions options = new RequestOptions().placeholder(R.drawable.no_image).error(R.drawable.no_image);
        Glide.with(view).load(smallCopy(url))
                .apply(options)
                .error(Glide.with(view).load(url).apply(options))
                .into(view);
    }

    /** Same as {@link #small}, cropped to a circle. */
    public static void smallCircle(ImageView view, String url) {
        RequestOptions options = RequestOptions.circleCropTransform()
                .placeholder(R.drawable.no_image).error(R.drawable.no_image);
        Glide.with(view).load(smallCopy(url))
                .apply(options)
                .error(Glide.with(view).load(url).apply(options))
                .into(view);
    }

    /** A stored photo's small copy: .../0190...ab.webp -> .../0190...ab_thumb.webp; other URLs as they are. */
    static String smallCopy(@Nullable String url) {
        String u = url == null ? "" : url;
        return u.endsWith(".webp") && !u.endsWith("_thumb.webp")
                ? u.substring(0, u.length() - ".webp".length()) + "_thumb.webp" : u;
    }

    /** A full image URL from the API, {@code http://} upgraded to {@code https://} (the app allows no cleartext). */
    private static String https(@Nullable String photo) {
        String p = photo == null ? "" : photo.trim();
        if (p.regionMatches(true, 0, "http://", 0, 7)) {
            return "https://" + p.substring(7);
        }
        return p;
    }

    /** A user photo: the full URL {@code GET buyer/users/me} sends. */
    public static String user(@Nullable String photo) {
        return https(photo);
    }

    /** A hero banner picture: the full URL {@code GET buyer/banners} sends. */
    public static String banner(@Nullable String photo) {
        return https(photo);
    }

    /** A voucher picture: the full URL {@code GET buyer/vouchers} sends. */
    public static String voucher(@Nullable String photo) {
        return https(photo);
    }

    /** A recipe photo: the full URL {@code buyer/recipes} sends. */
    public static String recipe(@Nullable String photo) {
        return https(photo);
    }

    /** A product category photo: the full URL {@code buyer/product_categories} sends. */
    public static String productCategory(@Nullable String photo) {
        return https(photo);
    }

    /** A product photo: the full URL {@code GET buyer/products} (and the sections, cart, ...) sends. */
    public static String product(@Nullable String photo) {
        return https(photo);
    }
}
