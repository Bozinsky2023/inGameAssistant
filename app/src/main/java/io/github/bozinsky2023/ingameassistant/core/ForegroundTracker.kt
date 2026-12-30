package io.github.bozinsky2023.ingameassistant.core

/** Copia essenziale di UsageEvents.Event; i valori di [type] sono quelli di Android. */
data class UsageEvent(val packageName: String, val className: String, val type: Int, val time: Long) {
    companion object {
        const val RESUMED = 1
        const val PAUSED = 2
        const val STOPPED = 23
        const val DESTROYED = 24
        const val SHUTDOWN = 26
        const val STARTUP = 27
    }
}

/**
 * Ricostruisce quali app sono visibili dagli eventi d'uso.
 *
 * Un'app resta visibile anche in pausa, finché non viene fermata: è ciò che accade al gioco
 * quando sopra di esso c'è una finestra fluttuante.
 */
class ForegroundTracker(private val homePackages: Set<String>) {
    private enum class State { RESUMED, PAUSED }

    private val activities = HashMap<Pair<String, String>, State>()
    private var countAtLast = 0

    /** Istante dell'ultimo evento visto: la lettura successiva riparte da qui, compreso. */
    var lastTime = 0L
        private set

    fun apply(events: List<UsageEvent>) {
        // La nuova lettura ripete gli eventi già visti nell'ultimo istante: vanno saltati.
        var skip = countAtLast
        for (event in events) {
            if (event.time < lastTime) continue
            if (event.time == lastTime && skip > 0) {
                skip--
                continue
            }
            if (event.time > lastTime) {
                lastTime = event.time
                countAtLast = 0
                skip = 0
            }
            countAtLast++
            handle(event)
        }
    }

    private fun handle(event: UsageEvent) {
        val key = event.packageName to event.className
        when (event.type) {
            UsageEvent.RESUMED -> {
                // Con la Home davanti nessun gioco è visibile, nemmeno se si è chiuso per un errore.
                if (event.packageName in homePackages) activities.clear()
                activities[key] = State.RESUMED
            }
            UsageEvent.PAUSED -> if (key in activities) activities[key] = State.PAUSED
            // Se è RESUMED si è fermata un'altra istanza della stessa schermata.
            UsageEvent.STOPPED, UsageEvent.DESTROYED ->
                if (activities[key] == State.PAUSED) activities.remove(key)
            UsageEvent.SHUTDOWN, UsageEvent.STARTUP -> activities.clear()
        }
    }

    fun isVisible(packageName: String) = activities.keys.any { it.first == packageName }

    /** Il primo tra [packages] che è visibile, preferendo quello attivo a quelli in pausa. */
    fun visibleAmong(packages: Set<String>): String? {
        val visible = activities.entries.filter { it.key.first in packages }
        return (visible.firstOrNull { it.value == State.RESUMED } ?: visible.firstOrNull())?.key?.first
    }

    fun reset() {
        activities.clear()
        countAtLast = 0
        lastTime = 0
    }
}
