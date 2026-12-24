package id.laukpauk.data.model.delivery

/** A Google Places text-search hit, as shown in the address search box. */
class PlaceSuggestion(
    val name: String,
    val formattedAddress: String,
    val lat: Double,
    val lng: Double,
)
