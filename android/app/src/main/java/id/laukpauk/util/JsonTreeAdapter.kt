package id.laukpauk.util

import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter

/**
 * Moshi adapter for untyped JSON (`Any`): objects become ordered `LinkedHashMap`s, arrays `ArrayList`s. Unlike
 * Moshi's built-in one, whole numbers are read as `Long` (and decimals as `Double`), so ids and amounts written back
 * as JSON or turned into text stay "1500", not "1500.0".
 */
class JsonTreeAdapter : JsonAdapter<Any>() {

    override fun fromJson(reader: JsonReader): Any? = when (reader.peek()) {
        JsonReader.Token.BEGIN_OBJECT -> {
            val map = LinkedHashMap<String, Any?>()
            reader.beginObject()
            while (reader.hasNext()) {
                val name = reader.nextName()
                map[name] = fromJson(reader)
            }
            reader.endObject()
            map
        }
        JsonReader.Token.BEGIN_ARRAY -> {
            val list = ArrayList<Any?>()
            reader.beginArray()
            while (reader.hasNext()) {
                list.add(fromJson(reader))
            }
            reader.endArray()
            list
        }
        JsonReader.Token.STRING -> reader.nextString()
        JsonReader.Token.NUMBER -> number(reader.nextString())
        JsonReader.Token.BOOLEAN -> reader.nextBoolean()
        JsonReader.Token.NULL -> reader.nextNull<Any>()
        else -> {
            reader.skipValue()
            null
        }
    }

    override fun toJson(writer: JsonWriter, value: Any?) {
        writer.jsonValue(value)
    }

    private fun number(s: String): Number {
        if (WHOLE.matches(s)) {
            return s.toLong()
        }
        val d = s.toDouble()
        if (d == Math.rint(d) && Math.abs(d) < 1e15 && '.' !in s) {
            return d.toLong() // 1e3
        }
        return d
    }

    private companion object {
        val WHOLE = Regex("-?\\d{1,18}")
    }
}
