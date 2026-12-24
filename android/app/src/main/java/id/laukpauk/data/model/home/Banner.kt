package id.laukpauk.data.model.home;

import com.squareup.moshi.Json;

/**
 * A hero slider banner, one entry of {@code data} in {@code GET buyer/banners}.
 * {@code photo} is the full image URL ({@code photo_url}); {@code name} and {@code description} may be empty.
 */
public class Banner {
    public String id;
    public String name;
    public String description;
    @Json(name = "photo_url")
    public String photo;
    public Boolean visible;
}
