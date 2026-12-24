package id.laukpauk.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Types
import id.laukpauk.data.model.search.SearchSuggestion
import id.laukpauk.util.Json as JsonTree
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kotlin DTOs read the backend's loosely typed JSON like the Java ones of [MoshiJsonTest], through the adapters
 * Moshi generates. Write a DTO as [Item] does: `@JsonClass(generateAdapter = true)`, `@JvmField var` properties
 * (Java code reads them as fields), and every String, object and list nullable.
 */
class KotlinDtoTest {

    private val moshi = ApiClient.createMoshi()

    @JsonClass(generateAdapter = true)
    class Item {
        @JvmField var flag: Boolean = false
        @JvmField var boxedFlag: Boolean? = null
        @JvmField var count: Int = 0
        @JvmField var boxedCount: Int? = null
        @JvmField var id: Long = 0
        @JvmField var price: Double = 0.0
        @JvmField var text: String? = null
        @Json(name = "nama_lain") @JvmField var renamed: String? = null
        @JvmField var nested: Nested? = null
        @JvmField var list: List<Nested?>? = null
        @JvmField var raw: Any? = null

        /** A default other than null/0/false, as in BuyerCartItem.productReadyStock. */
        @JvmField var onByDefault: Boolean = true
    }

    @JsonClass(generateAdapter = true)
    class Nested {
        @JvmField var value: String? = null
    }

    class WithoutAnnotation {
        @JvmField var value: String? = null
    }

    private fun item(json: String): Item = moshi.adapter(Item::class.java).fromJson(json)!!

    @Test
    fun scalarsAreLenient() {
        assertTrue(item("""{"flag":"1"}""").flag)
        assertTrue(item("""{"flag":1}""").flag)
        assertFalse(item("""{"flag":"0"}""").flag)
        assertEquals(12, item("""{"count":"12"}""").count)
        assertEquals(9007199254740993L, item("""{"id":"9007199254740993"}""").id)
        assertEquals(1.5, item("""{"price":"1,5"}""").price, 0.0)
        assertEquals("1500", item("""{"text":1500}""").text)
        assertEquals("""{"a":1}""", item("""{"text":{"a":1}}""").text)
        assertEquals("x", item("""{"nama_lain":"x"}""").renamed)
    }

    @Test
    fun nullIsZeroForPrimitivesAndNullForTheRest() {
        for (nothing in listOf("null", "\"\"")) {
            val i = item(
                """{"flag":$nothing,"count":$nothing,"boxedCount":$nothing,"id":$nothing,"price":$nothing,
                    "nested":$nothing,"list":$nothing,"onByDefault":$nothing}"""
            )
            assertFalse(nothing, i.flag)
            assertEquals(nothing, 0, i.count)
            assertNull(nothing, i.boxedCount)
            assertEquals(nothing, 0L, i.id)
            assertEquals(nothing, 0.0, i.price, 0.0)
            assertNull(nothing, i.nested)
            assertNull(nothing, i.list)
            assertFalse(nothing, i.onByDefault)
        }
        assertNull(item("""{"boxedFlag":null}""").boxedFlag)
        assertNull(item("""{"text":null}""").text)
        assertEquals(0, item("""{"boxedCount":"0"}""").boxedCount)
        assertTrue(item("{}").onByDefault)
    }

    @Test
    fun objectsAndLists() {
        assertNull(item("""{"nested":false}""").nested)
        assertNull(item("""{"list":false}""").list)
        assertEquals("v", item("""{"nested":"{\"value\":\"v\"}"}""").nested!!.value)
        val list = item("""{"list":[null,{"value":"w"}]}""").list!!
        assertNull(list[0])
        assertEquals("w", list[1]!!.value)
    }

    @Test
    fun untypedTreesKeepWholeNumbersWhole() {
        val raw = JsonTree.obj(item("""{"raw":{"id":1500,"total":12.5}}""").raw)
        assertEquals(1500L, raw["id"])
        assertEquals(12.5, raw["total"])
    }

    @Test
    fun appDtoRoundTrips() {
        val type = Types.newParameterizedType(List::class.java, SearchSuggestion::class.java)
        val adapter = moshi.adapter<List<SearchSuggestion>>(type)
        val json = """[{"id":"p1","isPackage":true,"productName":"Rendang"}]"""
        assertEquals(json, adapter.toJson(adapter.fromJson(json)))
    }

    /** Forgetting the annotation fails as soon as the adapter is asked for, not with empty data. */
    @Test
    fun aKotlinClassWithoutTheAnnotationIsRefused() {
        assertThrows(IllegalArgumentException::class.java) { moshi.adapter(WithoutAnnotation::class.java) }
    }
}
