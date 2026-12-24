package id.laukpauk.data.local

import android.content.SharedPreferences

/** SharedPreferences in memory. Like Android's, it throws ClassCastException for a value of another type. */
class FakeSharedPreferences(vararg values: Pair<String, Any>) : SharedPreferences {

    val values = linkedMapOf(*values)

    override fun getAll(): Map<String, *> = values.toMap()

    override fun getString(key: String, defValue: String?): String? =
        String::class.java.cast(values[key] ?: defValue)

    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? =
        (values[key] ?: defValues) as Set<String>?

    override fun getInt(key: String, defValue: Int): Int = (values[key] ?: defValue) as Int

    override fun getLong(key: String, defValue: Long): Long = (values[key] ?: defValue) as Long

    override fun getFloat(key: String, defValue: Float): Float = (values[key] ?: defValue) as Float

    override fun getBoolean(key: String, defValue: Boolean): Boolean = (values[key] ?: defValue) as Boolean

    override fun contains(key: String): Boolean = key in values

    override fun edit(): SharedPreferences.Editor = Editor()

    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener
    ) = Unit

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener
    ) = Unit

    private inner class Editor : SharedPreferences.Editor {
        private val changes = mutableListOf<() -> Unit>()

        private fun put(key: String, value: Any?): Editor = apply {
            changes += { if (value == null) values.remove(key) else values[key] = value }
        }

        override fun putString(key: String, value: String?) = put(key, value)

        override fun putStringSet(key: String, values: Set<String>?) = put(key, values)

        override fun putInt(key: String, value: Int) = put(key, value)

        override fun putLong(key: String, value: Long) = put(key, value)

        override fun putFloat(key: String, value: Float) = put(key, value)

        override fun putBoolean(key: String, value: Boolean) = put(key, value)

        override fun remove(key: String) = put(key, null)

        override fun clear(): SharedPreferences.Editor = apply { changes.add(0) { values.clear() } }

        override fun commit(): Boolean {
            changes.forEach { it() }
            return true
        }

        override fun apply() {
            commit()
        }
    }
}
