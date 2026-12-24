package id.laukpauk.util;

import androidx.annotation.Nullable;

import com.squareup.moshi.JsonAdapter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Null-safe, type-tolerant helpers for untyped JSON, i.e. the tree Moshi produces for {@code Object}:
 * a JSON object is a {@code Map<String, Object>}, an array a {@code List<Object>}, a number a
 * {@code Double}, plus {@code String}, {@code Boolean} and {@code null}.
 *
 * Use it only for genuinely dynamic payloads (route arguments, settings, the stored delivery schedule);
 * API responses are typed DTOs. The backend is loosely typed (ids as strings, counters as numbers, flags as
 * true/"1"/1, "no result" as the literal false), so the accessors coerce instead of throwing.
 */
public final class Json {
    private Json() {}

    private static final JsonAdapter<Object> TREE = new JsonTreeAdapter().lenient();

    // ------------------------------------------------------------------ parsing / building

    /** Parses text into a tree. Returns null when the text is empty or not valid JSON. */
    @Nullable
    public static Object parse(@Nullable String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return TREE.fromJson(text);
        } catch (Exception e) {
            return null;
        }
    }

    /** Parses text as an object; returns an empty (mutable) object when it is not one. */
    public static Map<String, Object> parseObject(@Nullable String text) {
        return obj(parse(text));
    }

    /** A new, ordered, mutable JSON object. */
    public static Map<String, Object> newObject() {
        return new LinkedHashMap<>();
    }

    /** Builds an object from alternating key, value arguments: Json.of("a", 1, "b", "x"). */
    public static Map<String, Object> of(Object... keyValues) {
        Map<String, Object> o = newObject();
        if (keyValues != null) {
            for (int i = 0; i + 1 < keyValues.length; i += 2) {
                o.put(String.valueOf(keyValues[i]), keyValues[i + 1]);
            }
        }
        return o;
    }

    /** Serializes a tree (maps, lists, strings, numbers, booleans, null) to JSON text. */
    public static String toJson(@Nullable Object tree) {
        return TREE.toJson(tree);
    }

    // ------------------------------------------------------------------ type tests

    public static boolean isObject(@Nullable Object e) {
        return e instanceof Map;
    }

    // ------------------------------------------------------------------ element coercion

    /** The element as an object, or a new EMPTY object (never null). */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> obj(@Nullable Object e) {
        return e instanceof Map ? (Map<String, Object>) e : newObject();
    }

    public static String asStr(@Nullable Object e) {
        return asStr(e, "");
    }

    /** Text of a scalar; whole numbers without ".0" (3.0 -> "3"); objects/arrays as JSON text. */
    public static String asStr(@Nullable Object e, String def) {
        if (e == null) {
            return def;
        }
        if (e instanceof Number) {
            double d = ((Number) e).doubleValue();
            if (d == Math.rint(d) && Math.abs(d) < 1e15) {
                return String.valueOf((long) d);
            }
            return String.valueOf(e);
        }
        if (e instanceof String || e instanceof Boolean) {
            return String.valueOf(e);
        }
        return toJson(e);
    }

    /** Truthy values: true, 1, "1", "true", "yes". Falsy: false, 0, "0", "false", "", "no". */
    public static boolean asBool(@Nullable Object e, boolean def) {
        if (e instanceof Boolean) {
            return (Boolean) e;
        }
        if (e instanceof Number) {
            return ((Number) e).doubleValue() != 0.0;
        }
        if (e instanceof String) {
            String s = ((String) e).trim().toLowerCase();
            if (s.equals("1") || s.equals("true") || s.equals("yes")) {
                return true;
            }
            if (s.equals("0") || s.equals("false") || s.isEmpty() || s.equals("no")) {
                return false;
            }
        }
        return def;
    }

    // ------------------------------------------------------------------ object field access

    /** The raw member, or null when missing or JSON null. */
    @Nullable
    public static Object get(@Nullable Map<String, ?> o, String key) {
        return o == null ? null : o.get(key);
    }

    /** Empty string when missing/null. */
    public static String str(@Nullable Map<String, ?> o, String key) {
        return asStr(get(o, key), "");
    }

    public static String str(@Nullable Map<String, ?> o, String key, String def) {
        return asStr(get(o, key), def);
    }

    /** null when missing/null. */
    @Nullable
    public static String strOrNull(@Nullable Map<String, ?> o, String key) {
        Object e = get(o, key);
        return e == null ? null : asStr(e, "");
    }

    public static boolean bool(@Nullable Map<String, ?> o, String key) {
        return asBool(get(o, key), false);
    }

    /** Nested object, or a new EMPTY object when missing. */
    public static Map<String, Object> object(@Nullable Map<String, ?> o, String key) {
        return obj(get(o, key));
    }

    /** Nested object, or null when missing / not an object. */
    @Nullable
    public static Map<String, Object> objectOrNull(@Nullable Map<String, ?> o, String key) {
        Object e = get(o, key);
        return e instanceof Map ? obj(e) : null;
    }
}
