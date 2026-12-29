package io.github.bozinsky2023.ingameassistant

import android.content.Context

/** Scelte dell'utente: giochi selezionati e app preferite (in ordine di aggiunta). */
class Prefs(context: Context) {
    private val store = context.getSharedPreferences("assistant", Context.MODE_PRIVATE)

    var games: Set<String>
        get() = store.getStringSet("games", emptySet()).orEmpty().toSet()
        set(value) = store.edit().putStringSet("games", value).apply()

    var favorites: List<String>
        get() = store.getString("favorites", "").orEmpty().split(',').filter { it.isNotEmpty() }
        set(value) = store.edit().putString("favorites", value.joinToString(",")).apply()
}
