package com.fleur.store.data

class FakePrefs : android.content.SharedPreferences {
    private val values = HashMap<String, Any?>()
    override fun getAll(): MutableMap<String, *> = HashMap(values)
    override fun getString(key: String, defValue: String?): String? = values[key] as? String ?: defValue
    override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String>? = defValues
    override fun getInt(key: String, defValue: Int): Int = values[key] as? Int ?: defValue
    override fun getLong(key: String, defValue: Long): Long = values[key] as? Long ?: defValue
    override fun getFloat(key: String, defValue: Float): Float = values[key] as? Float ?: defValue
    override fun getBoolean(key: String, defValue: Boolean): Boolean = values[key] as? Boolean ?: defValue
    override fun contains(key: String): Boolean = values.containsKey(key)
    override fun edit(): android.content.SharedPreferences.Editor = Editor(values)
    override fun registerOnSharedPreferenceChangeListener(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener) = Unit

    private class Editor(private val values: HashMap<String, Any?>) : android.content.SharedPreferences.Editor {
        private val staged = HashMap<String, Any?>()
        private val removed = HashSet<String>()
        override fun putString(key: String, value: String?): android.content.SharedPreferences.Editor = apply { staged[key] = value }
        override fun putStringSet(key: String, values: MutableSet<String>?): android.content.SharedPreferences.Editor = apply { staged[key] = values }
        override fun putInt(key: String, value: Int): android.content.SharedPreferences.Editor = apply { staged[key] = value }
        override fun putLong(key: String, value: Long): android.content.SharedPreferences.Editor = apply { staged[key] = value }
        override fun putFloat(key: String, value: Float): android.content.SharedPreferences.Editor = apply { staged[key] = value }
        override fun putBoolean(key: String, value: Boolean): android.content.SharedPreferences.Editor = apply { staged[key] = value }
        override fun remove(key: String): android.content.SharedPreferences.Editor = apply { removed.add(key) }
        override fun clear(): android.content.SharedPreferences.Editor = apply { removed.addAll(values.keys) }
        override fun commit(): Boolean { applyNow(); return true }
        override fun apply() = applyNow()
        private fun applyNow() {
            removed.forEach { values.remove(it) }
            values.putAll(staged)
        }
    }
}
