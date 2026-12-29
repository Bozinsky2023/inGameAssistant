package io.github.bozinsky2023.ingameassistant

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import io.github.bozinsky2023.ingameassistant.core.UsageEvent

/** Legge dal sistema quali schermate sono state aperte e chiuse. */
class UsageReader(context: Context) {
    private val manager = context.getSystemService(UsageStatsManager::class.java)

    /** Eventi da [from] (compreso) a [to] (escluso), sempre con lo stesso filtro sui tipi. */
    fun events(from: Long, to: Long): List<UsageEvent> {
        val source: UsageEvents = manager.queryEvents(from, to) ?: return emptyList()
        val event = UsageEvents.Event()
        val result = ArrayList<UsageEvent>()
        while (source.getNextEvent(event)) {
            if (event.eventType in TYPES) {
                result += UsageEvent(
                    event.packageName.orEmpty(),
                    event.className.orEmpty(),
                    event.eventType,
                    event.timeStamp,
                )
            }
        }
        return result
    }

    private companion object {
        val TYPES = setOf(
            UsageEvent.RESUMED,
            UsageEvent.PAUSED,
            UsageEvent.STOPPED,
            UsageEvent.DESTROYED,
            UsageEvent.SHUTDOWN,
            UsageEvent.STARTUP,
        )
    }
}
