package com.familyboard.tv.data

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class NotionConfigTest {

    private class MapPrefs : SharedPreferences {
        val map = mutableMapOf<String, String>()

        override fun getString(key: String, def: String?): String? = map[key] ?: def
        override fun contains(key: String): Boolean = map.containsKey(key)
        override fun edit(): SharedPreferences.Editor = Editor()
        override fun getAll(): MutableMap<String, *> = map
        override fun getBoolean(key: String, def: Boolean): Boolean = def
        override fun getFloat(key: String, def: Float): Float = def
        override fun getInt(key: String, def: Int): Int = def
        override fun getLong(key: String, def: Long): Long = def
        override fun getStringSet(key: String, def: MutableSet<String>?): MutableSet<String>? = def
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        private inner class Editor : SharedPreferences.Editor {
            override fun apply() {}
            override fun commit(): Boolean = true
            override fun clear(): SharedPreferences.Editor { map.clear(); return this }
            override fun putString(key: String, value: String?): SharedPreferences.Editor {
                if (value == null) map.remove(key) else map[key] = value
                return this
            }
            override fun putStringSet(key: String, values: MutableSet<String>?): SharedPreferences.Editor {
                map[key] = values.orEmpty().joinToString(",")
                return this
            }
            override fun putInt(key: String, value: Int): SharedPreferences.Editor { map[key] = value.toString(); return this }
            override fun putLong(key: String, value: Long): SharedPreferences.Editor { map[key] = value.toString(); return this }
            override fun putFloat(key: String, value: Float): SharedPreferences.Editor { map[key] = value.toString(); return this }
            override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor { map[key] = value.toString(); return this }
            override fun remove(key: String): SharedPreferences.Editor { map.remove(key); return this }
        }
    }

    @Test
    fun `fromPrefs falls back to defaults when nothing is saved`() {
        assertEquals(NotionDbIds.DEFAULT, NotionDbIds.fromPrefs(MapPrefs()))
    }

    @Test
    fun `fromPrefs with a null fallback keeps empty ids empty`() {
        val ids = NotionDbIds.fromPrefs(MapPrefs(), fallback = null)
        assertEquals(NotionDbIds.EMPTY, ids)
    }

    @Test
    fun `fromPrefs with a null fallback keeps the saved ids and trims them`() {
        val prefs = MapPrefs()
        prefs.map["db_calendar"] = " db-cal "
        prefs.map["db_todos"] = "db-todos"
        val ids = NotionDbIds.fromPrefs(prefs, fallback = null)
        assertEquals("db-cal", ids.calendar)
        assertEquals("db-todos", ids.todos)
        assertEquals("", ids.shopping)
    }

    @Test
    fun `fromPrefs ignores blank ids and keeps the saved ones`() {
        val prefs = MapPrefs()
        prefs.map["db_calendar"] = "   "
        prefs.map["db_todos"] = "4122de7c-053e-8034-8f3f-d309d27c582a"
        val ids = NotionDbIds.fromPrefs(prefs)
        assertEquals(NotionDbIds.DEFAULT.calendar, ids.calendar)
        assertEquals("4122de7c-053e-8034-8f3f-d309d27c582a", ids.todos)
    }

    @Test
    fun `normalized trims values and falls back per field`() {
        val ids = NotionDbIds.normalized("", " x ", "  ", "y", "")
        assertEquals(NotionDbIds.DEFAULT.calendar, ids.calendar)
        assertEquals("x", ids.todos)
        assertEquals(NotionDbIds.DEFAULT.shopping, ids.shopping)
        assertEquals("y", ids.movies)
        assertEquals(NotionDbIds.DEFAULT.shows, ids.shows)
    }

    @Test
    fun `saveTo round trips through prefs`() {
        val prefs = MapPrefs()
        val ids = NotionDbIds.normalized(" a ", "b", "", "d", " e ")
        ids.saveTo(prefs)
        assertEquals(ids, NotionDbIds.fromPrefs(prefs))
    }
}