package id.laukpauk.data.remote

import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonReader.Token
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import id.laukpauk.util.Json
import id.laukpauk.util.JsonTreeAdapter
import java.io.IOException
import java.lang.reflect.Type

/**
 * Makes Moshi accept the backend's loosely typed JSON:
 * - booleans: `true/false`, `1/0`, `"1"/"0"`, `"true"/"yes"`;
 * - numbers: JSON numbers or numeric strings (`"1500"`, `"1,5"`); `""`/null -> 0 for primitives;
 * - strings: numbers and booleans are accepted as text; an object/array where text was expected keeps its JSON;
 * - DTOs, lists and maps: `false`, `""`, `"0"` mean "nothing" (null); a JSON document encoded as a string
 *   (`"{\"a\":1}"`) is decoded.
 *
 * `Any` properties (untyped trees, see [Json]) are left to Moshi.
 */
class LenientJsonAdapterFactory : JsonAdapter.Factory {

    override fun create(type: Type, annotations: Set<Annotation>, moshi: Moshi): JsonAdapter<*>? {
        if (annotations.isNotEmpty()) {
            return null
        }
        // Kotlin's Int, Long, ... are Java's primitives, and Int?, Long?, ... their boxed classes
        val raw = Types.getRawType(type)
        return when {
            raw == PRIMITIVE_BOOLEAN || raw == BOXED_BOOLEAN -> BooleanAdapter(raw == PRIMITIVE_BOOLEAN)
            raw in NUMBERS -> NumberAdapter(raw)
            raw == String::class.java -> StringAdapter()
            isContainer(raw) -> EmptyMeansNullAdapter<Any>(moshi.nextAdapter(this, type, annotations))
            else -> null
        }
    }

    private fun isContainer(raw: Class<*>): Boolean =
        Collection::class.java.isAssignableFrom(raw) || Map::class.java.isAssignableFrom(raw) || raw.isArray ||
            !(raw.isPrimitive || raw.isEnum || PLATFORM.any { raw.name.startsWith(it) })

    private class EmptyMeansNullAdapter<T>(private val delegate: JsonAdapter<T>) : JsonAdapter<T>() {

        override fun fromJson(reader: JsonReader): T? = when (reader.peek()) {
            Token.NULL -> reader.nextNull<T>()
            Token.BOOLEAN -> {
                reader.nextBoolean()
                null
            }
            Token.STRING, Token.NUMBER -> decode(reader.nextString().trim())
            else -> delegate.fromJson(reader)
        }

        private fun decode(text: String): T? {
            if (text.isEmpty() || text == "0" || text.equals("false", ignoreCase = true)) {
                return null
            }
            return try {
                delegate.lenient().fromJson(text)
            } catch (e: IOException) {
                null
            } catch (e: RuntimeException) {
                null
            }
        }

        override fun toJson(writer: JsonWriter, value: T?) = delegate.toJson(writer, value)
    }

    private class BooleanAdapter(primitive: Boolean) : JsonAdapter<Boolean>() {

        private val empty: Boolean? = if (primitive) false else null

        override fun fromJson(reader: JsonReader): Boolean? = when (reader.peek()) {
            Token.NULL -> {
                reader.nextNull<Any>()
                empty
            }
            Token.BOOLEAN -> reader.nextBoolean()
            Token.NUMBER -> reader.nextDouble() != 0.0
            Token.STRING -> {
                val s = reader.nextString().trim()
                s == "1" || s.equals("true", ignoreCase = true) || s.equals("yes", ignoreCase = true)
            }
            else -> {
                reader.skipValue()
                empty
            }
        }

        override fun toJson(writer: JsonWriter, value: Boolean?) {
            writer.value(value)
        }
    }

    private class NumberAdapter(private val type: Class<*>) : JsonAdapter<Number>() {

        private val empty: Number? = if (type.isPrimitive) convert(0.0) else null

        override fun fromJson(reader: JsonReader): Number? = when (reader.peek()) {
            Token.NULL -> {
                reader.nextNull<Any>()
                empty
            }
            Token.NUMBER, Token.STRING -> parse(reader.nextString().trim())
            Token.BOOLEAN -> convert(if (reader.nextBoolean()) 1.0 else 0.0)
            else -> {
                reader.skipValue()
                empty
            }
        }

        private fun parse(text: String): Number? {
            if (text.isEmpty()) {
                return empty
            }
            if (type == Long::class.javaPrimitiveType || type == Long::class.javaObjectType) {
                try {
                    return text.toLong()
                } catch (e: NumberFormatException) {
                    // fall through to the double parse
                }
            }
            return try {
                convert(text.replace(",", ".").toDouble())
            } catch (e: NumberFormatException) {
                empty
            }
        }

        private fun convert(d: Double): Number = when (type) {
            Int::class.javaPrimitiveType, Int::class.javaObjectType -> d.toInt()
            Long::class.javaPrimitiveType, Long::class.javaObjectType -> d.toLong()
            Float::class.javaPrimitiveType, Float::class.javaObjectType -> d.toFloat()
            else -> d
        }

        override fun toJson(writer: JsonWriter, value: Number?) {
            writer.value(value)
        }
    }

    private class StringAdapter : JsonAdapter<String>() {

        override fun fromJson(reader: JsonReader): String? = when (reader.peek()) {
            Token.NULL -> reader.nextNull<String>()
            Token.BOOLEAN -> reader.nextBoolean().toString()
            Token.NUMBER, Token.STRING -> reader.nextString()
            // an object or array where text was expected: keep its JSON text
            else -> TREE.fromJson(reader)?.let { Json.toJson(it) }
        }

        override fun toJson(writer: JsonWriter, value: String?) {
            writer.value(value)
        }
    }

    private companion object {
        val TREE = JsonTreeAdapter()
        val PRIMITIVE_BOOLEAN = Boolean::class.javaPrimitiveType
        val BOXED_BOOLEAN = Boolean::class.javaObjectType
        val NUMBERS = listOf(Int::class, Long::class, Double::class, Float::class)
            .flatMap { listOf(it.javaPrimitiveType, it.javaObjectType) }
        val PLATFORM = listOf("java.", "javax.", "android.", "kotlin.")
    }
}
