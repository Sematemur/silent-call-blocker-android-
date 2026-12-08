package com.gizliengelleyici.app.data

import android.content.Context

interface KeyValueStore {
    fun getStringSet(key: String): Set<String>
    fun putStringSet(key: String, values: Set<String>)
}

class SharedPreferencesKeyValueStore(context: Context) : KeyValueStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    override fun getStringSet(key: String): Set<String> {
        // Return a defensive copy because SharedPreferences mutates the returned set across edits.
        return prefs.getStringSet(key, emptySet())?.toSet().orEmpty()
    }

    override fun putStringSet(key: String, values: Set<String>) {
        prefs.edit().putStringSet(key, values.toSet()).apply()
    }

    private companion object {
        const val PREFS_NAME = "blocked_numbers_prefs"
    }
}
