package id.laukpauk.util

import com.squareup.moshi.JsonAdapter

/**
 * Null-safe, type-tolerant helpers for untyped JSON, i.e. the tree [JsonTreeAdapter] produces: a JSON object is a
 * `Map<String, Any?>`, an array a `List<Any?>`, a whole number a `Long` and any other a `Double`, plus `String`,
 * `Boolean` and `null`.
 *
 * Use it only for genuinely dynamic payloads (route arguments, settings, the stored delivery schedule);
 * API responses are typed DTOs. The backend is loosely typed (ids as strings, counters as numbers, flags as
 * true/"1"/1, "no result" as the literal false), so the accessors coerce instead of throwing.
 */
object Json {

    private val TREE: JsonAdapter<Any> = JsonTreeAdapter().lenient()

    // ------------------------------------------------------------------ parsing / building

    /** Parses text into a tree. Returns null when the text is empty or not valid JSON. */
    @JvmStatic
    fun parse(text: String?): Any? {
        if (text.isNullOrBlank()) {
            return null
        }
        return try {
            TREE.fromJson(text)
        } catch (e: Exception) {
            null
        }
    }

    /** Parses text as an object; returns an empty (mutable) object when it is not one. */
    @JvmStatic
    fun parseObject(text: String?): MutableMap<String, Any?> = obj(parse(text))

    /** A new, ordered, mutable JSON object. */
    @JvmStatic
    fun newObject(): MutableMap<String, Any?> = LinkedHashMap()

    /** Builds an object from alternating key, value arguments: Json.of("a", 1, "b", "x"). */
    @JvmStatic
    fun of(vararg keyValues: Any?): MutableMap<String, Any?> {
        val o = newObject()
        for (i in 0 until keyValues.size - 1 step 2) {
            o[keyValues[i].toString()] = keyValues[i + 1]
        }
        return o
    }

    /** Serializes a tree (maps, lists, strings, numbers, booleans, null) to JSON text. */
    @JvmStatic
    fun toJson(tree: Any?): String = TREE.toJson(tree)

    // ------------------------------------------------------------------ elements

    @JvmStatic
    fun isObject(e: Any?): Boolean = e is Map<*, *>

    /** The element as an object, or a new EMPTY object (never null). */
    @JvmStatic
    @Suppress("UNCHECKED_CAST")
    fun obj(e: Any?): MutableMap<String, Any?> = if (e is Map<*, *>) e as MutableMap<String, Any?> else newObject()

    /** Text of a scalar; whole numbers without ".0" (3.0 -> "3"); objects/arrays as JSON text. */
    @JvmStatic
    @JvmOverloads
    fun asStr(e: Any?, def: String = ""): String = when (e) {
        null -> def
        is Number -> {
            val d = e.toDouble()
            if (d == Math.rint(d) && Math.abs(d) < 1e15) d.toLong().toString() else e.toString()
        }
        is String, is Boolean -> e.toString()
        else -> toJson(e)
    }

    // ------------------------------------------------------------------ object field access

    /** The raw member, or null when missing or JSON null. */
    @JvmStatic
    fun get(o: Map<String, *>?, key: String): Any? = o?.get(key)

    /** [def] when missing/null. */
    @JvmStatic
    @JvmOverloads
    fun str(o: Map<String, *>?, key: String, def: String = ""): String = asStr(get(o, key), def)

    /** null when missing/null. */
    @JvmStatic
    fun strOrNull(o: Map<String, *>?, key: String): String? = get(o, key)?.let { asStr(it) }

    /** True for true, a number other than 0, "1", "true" and "yes"; false for anything else. */
    @JvmStatic
    fun bool(o: Map<String, *>?, key: String): Boolean = when (val e = get(o, key)) {
        is Boolean -> e
        is Number -> e.toDouble() != 0.0
        is String -> e.trim().lowercase() in setOf("1", "true", "yes")
        else -> false
    }

    /** Nested object, or a new EMPTY object when missing / not an object. */
    @JvmStatic
    fun objectOrEmpty(o: Map<String, *>?, key: String): MutableMap<String, Any?> = obj(get(o, key))

    /** Nested object, or null when missing / not an object. */
    @JvmStatic
    fun objectOrNull(o: Map<String, *>?, key: String): MutableMap<String, Any?>? {
        val e = get(o, key)
        return if (isObject(e)) obj(e) else null
    }
}
