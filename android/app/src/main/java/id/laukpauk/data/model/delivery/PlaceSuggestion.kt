package id.laukpauk.data.model.delivery

/** A Google Places text-search hit, as shown in the address search box. */
class PlaceSuggestion(
    @JvmField val name: String,
    @JvmField val formattedAddress: String,
    @JvmField val lat: Double,
    @JvmField val lng: Double,
)
