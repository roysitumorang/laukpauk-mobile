package id.laukpauk.data

/** One page of an infinite scroll list: its items and the URL of the next page (null = last page). */
class Paged<T>(@JvmField val items: List<T>, next: String?) {

    @JvmField
    val next: String? = next?.takeUnless { it.isBlank() }

    companion object {
        @JvmStatic
        fun <T> empty(): Paged<T> = Paged(ArrayList(), null)
    }
}
