package io.github.bozinsky2023.ingameassistant.core

object AppLists {
    /** App aperte di recente, dalla più nuova, senza ripetizioni. */
    fun recents(events: List<UsageEvent>, exclude: Set<String>, launchable: Set<String>, limit: Int): List<String> =
        events.filter { it.type == UsageEvent.RESUMED }
            .sortedByDescending { it.time }
            .map { it.packageName }
            .distinct()
            .filter { it !in exclude && it in launchable }
            .take(limit)

    /** Aggiunge in fondo o toglie: l'ordine delle preferite è quello di aggiunta. */
    fun toggle(list: List<String>, packageName: String): List<String> =
        if (packageName in list) list - packageName else list + packageName

    fun installedOnly(list: List<String>, launchable: Set<String>): List<String> =
        list.filter { it in launchable }
}
