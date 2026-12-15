package id.laukpauk.data.local;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * The values the app keeps between launches (SharedPreferences file {@link #FILE_NAME}), by plain key names such as
 * "authToken". At the first start after an update from the app's first version, its values are moved here from that
 * version's file ({@link #OLD_FILE_NAME}, keys prefixed {@link #OLD_KEY_PREFIX}), so its users stay signed in and
 * keep their delivery address.
 */
public final class Prefs {
    private final Context context;

    /** Created once by {@link id.laukpauk.di.AppContainer}; dependencies are injected, never looked up. */
    public Prefs(Context context) {
        this.context = context;
        moveOldFile();
    }

    public static final String FILE_NAME = "laukpauk";
    /** The file and key prefix of the app's first version, whose framework named them. */
    public static final String OLD_FILE_NAME = "FlutterSharedPreferences";
    public static final String OLD_KEY_PREFIX = "flutter.";

    private SharedPreferences sp() {
        return context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE);
    }

    /** Moves every value of {@link #OLD_FILE_NAME} into {@link #FILE_NAME}, once; then empties the old file. */
    private void moveOldFile() {
        SharedPreferences old = context.getSharedPreferences(OLD_FILE_NAME, Context.MODE_PRIVATE);
        java.util.Map<String, ?> values = old.getAll();
        if (values.isEmpty()) {
            return;
        }
        SharedPreferences.Editor editor = sp().edit();
        for (java.util.Map.Entry<String, ?> e : values.entrySet()) {
            String key = e.getKey();
            if (!key.startsWith(OLD_KEY_PREFIX)) {
                continue;
            }
            key = key.substring(OLD_KEY_PREFIX.length());
            Object value = e.getValue();
            if (value instanceof Boolean) {
                editor.putBoolean(key, (Boolean) value);
            } else if (value instanceof Long) {
                editor.putLong(key, (Long) value);
            } else if (value instanceof Integer) {
                editor.putInt(key, (Integer) value);
            } else if (value instanceof Float) {
                editor.putFloat(key, (Float) value);
            } else if (value instanceof String) {
                editor.putString(key, (String) value);
            }
        }
        // written before the old file is emptied, so a crash in between moves them again next time
        editor.commit();
        old.edit().clear().commit();
    }

    public String getString(String key) {
        return sp().getString(key, null);
    }

    public String getString(String key, String defaultValue) {
        String v = sp().getString(key, null);
        return v != null ? v : defaultValue;
    }

    public boolean getBool(String key, boolean defaultValue) {
        try {
            return sp().getBoolean(key, defaultValue);
        } catch (ClassCastException e) {
            return defaultValue;
        }
    }

    /** Returns null when the key is absent. */
    public Boolean getBoolOrNull(String key) {
        if (!sp().contains(key)) {
            return null;
        }
        try {
            return sp().getBoolean(key, false);
        } catch (ClassCastException e) {
            return null;
        }
    }

    public boolean contains(String key) {
        return sp().contains(key);
    }

    public void setString(String key, String value) {
        if (value == null) {
            remove(key);
        } else {
            sp().edit().putString(key, value).apply();
        }
    }

    public void setBool(String key, boolean value) {
        sp().edit().putBoolean(key, value).apply();
    }

    public void remove(String key) {
        sp().edit().remove(key).apply();
    }

    /**
     * Moves the value of {@code from} (any type) to {@code to}, unless {@code to} already has one; {@code from} is
     * removed either way. For keys renamed since an earlier version.
     */
    public void rename(String from, String to) {
        SharedPreferences prefs = sp();
        Object value = prefs.getAll().get(from);
        if (value == null) {
            return;
        }
        SharedPreferences.Editor editor = prefs.edit().remove(from);
        if (!prefs.contains(to)) {
            if (value instanceof Boolean) {
                editor.putBoolean(to, (Boolean) value);
            } else if (value instanceof Long) {
                editor.putLong(to, (Long) value);
            } else if (value instanceof Integer) {
                editor.putInt(to, (Integer) value);
            } else if (value instanceof Float) {
                editor.putFloat(to, (Float) value);
            } else {
                editor.putString(to, value.toString());
            }
        }
        editor.apply();
    }
}
