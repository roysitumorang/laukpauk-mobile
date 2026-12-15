package id.laukpauk.data.local;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Replacement for Flutter's shared_preferences plugin.
 *
 * It deliberately uses the SAME file ("FlutterSharedPreferences") and the SAME key prefix
 * ("flutter.") as the plugin, so users who update from the Flutter build keep their login
 * token, cart code, saved delivery address/schedule, etc.
 *
 * Callers use the plain Dart key names (e.g. "authToken"); the prefix is added here.
 */
public final class Prefs {
    private final Context context;

    /** Created once by {@link id.laukpauk.di.AppContainer}; dependencies are injected, never looked up. */
    public Prefs(Context context) {
        this.context = context;
    }

    public static final String FILE_NAME = "FlutterSharedPreferences";
    public static final String KEY_PREFIX = "flutter.";

    private SharedPreferences sp() {
        return context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE);
    }

    public String getString(String key) {
        return sp().getString(KEY_PREFIX + key, null);
    }

    public String getString(String key, String defaultValue) {
        String v = sp().getString(KEY_PREFIX + key, null);
        return v != null ? v : defaultValue;
    }

    public boolean getBool(String key, boolean defaultValue) {
        try {
            return sp().getBoolean(KEY_PREFIX + key, defaultValue);
        } catch (ClassCastException e) {
            return defaultValue;
        }
    }

    /** Returns null when the key is absent (Dart: getBool(key) ?? null). */
    public Boolean getBoolOrNull(String key) {
        if (!sp().contains(KEY_PREFIX + key)) {
            return null;
        }
        try {
            return sp().getBoolean(KEY_PREFIX + key, false);
        } catch (ClassCastException e) {
            return null;
        }
    }

    public boolean contains(String key) {
        return sp().contains(KEY_PREFIX + key);
    }

    public void setString(String key, String value) {
        if (value == null) {
            remove(key);
        } else {
            sp().edit().putString(KEY_PREFIX + key, value).apply();
        }
    }

    public void setBool(String key, boolean value) {
        sp().edit().putBoolean(KEY_PREFIX + key, value).apply();
    }

    public void remove(String key) {
        sp().edit().remove(KEY_PREFIX + key).apply();
    }

    /**
     * Moves the value of {@code from} (any type) to {@code to}, unless {@code to} already has one; {@code from} is
     * removed either way. For keys renamed since an earlier version.
     */
    public void rename(String from, String to) {
        SharedPreferences prefs = sp();
        Object value = prefs.getAll().get(KEY_PREFIX + from);
        if (value == null) {
            return;
        }
        SharedPreferences.Editor editor = prefs.edit().remove(KEY_PREFIX + from);
        if (!prefs.contains(KEY_PREFIX + to)) {
            if (value instanceof Boolean) {
                editor.putBoolean(KEY_PREFIX + to, (Boolean) value);
            } else if (value instanceof Long) {
                editor.putLong(KEY_PREFIX + to, (Long) value);
            } else if (value instanceof Integer) {
                editor.putInt(KEY_PREFIX + to, (Integer) value);
            } else if (value instanceof Float) {
                editor.putFloat(KEY_PREFIX + to, (Float) value);
            } else {
                editor.putString(KEY_PREFIX + to, value.toString());
            }
        }
        editor.apply();
    }
}
