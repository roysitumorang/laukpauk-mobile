package id.laukpauk.data.local

import android.content.Context
import android.content.SharedPreferences

/**
 * The values the app keeps between launches (SharedPreferences file [FILE_NAME]), by plain key names such as
 * "authToken". At the first start after an update from the app's first version, its values are moved here from that
 * version's file ([OLD_FILE_NAME], keys prefixed [OLD_KEY_PREFIX]), so its users stay signed in and keep their
 * delivery address.
 */
class Prefs internal constructor(private val sp: SharedPreferences, old: SharedPreferences) {

    /** Created once by [id.laukpauk.di.AppContainer]; dependencies are injected, never looked up. */
    constructor(context: Context) : this(
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
        context.getSharedPreferences(OLD_FILE_NAME, Context.MODE_PRIVATE),
    )

    init {
        moveOldFile(old)
    }

    /** Moves every value of [OLD_FILE_NAME] into [FILE_NAME], once; then empties the old file. */
    private fun moveOldFile(old: SharedPreferences) {
        val values = old.all
        if (values.isEmpty()) {
            return
        }
        val editor = sp.edit()
        for ((key, value) in values) {
            if (key.startsWith(OLD_KEY_PREFIX)) {
                editor.putAny(key.removePrefix(OLD_KEY_PREFIX), value)
            }
        }
        // written before the old file is emptied, so a crash in between moves them again next time
        editor.commit()
        old.edit().clear().commit()
    }

    fun getString(key: String): String? = sp.getString(key, null)

    fun getString(key: String, defaultValue: String): String = getString(key) ?: defaultValue

    fun getBool(key: String, defaultValue: Boolean): Boolean = try {
        sp.getBoolean(key, defaultValue)
    } catch (e: ClassCastException) {
        defaultValue
    }

    fun contains(key: String): Boolean = sp.contains(key)

    /** Stores [value]; null removes the key. */
    fun setString(key: String, value: String?) {
        if (value == null) {
            remove(key)
        } else {
            sp.edit().putString(key, value).apply()
        }
    }

    fun setBool(key: String, value: Boolean) {
        sp.edit().putBoolean(key, value).apply()
    }

    fun remove(key: String) {
        sp.edit().remove(key).apply()
    }

    /**
     * Moves the value of [from] (any type) to [to], unless [to] already has one; [from] is removed either way. For
     * keys renamed since an earlier version.
     */
    fun rename(from: String, to: String) {
        val value = sp.all[from] ?: return
        val editor = sp.edit().remove(from)
        if (!sp.contains(to)) {
            editor.putAny(to, value)
        }
        editor.apply()
    }

    private fun SharedPreferences.Editor.putAny(key: String, value: Any?) {
        when (value) {
            is Boolean -> putBoolean(key, value)
            is Long -> putLong(key, value)
            is Int -> putInt(key, value)
            is Float -> putFloat(key, value)
            is String -> putString(key, value)
        }
    }

    companion object {
        const val FILE_NAME = "laukpauk"

        /** The file and key prefix of the app's first version, whose framework named them. */
        const val OLD_FILE_NAME = "FlutterSharedPreferences"
        const val OLD_KEY_PREFIX = "flutter."
    }
}
