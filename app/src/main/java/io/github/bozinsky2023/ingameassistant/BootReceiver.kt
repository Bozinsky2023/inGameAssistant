package io.github.bozinsky2023.ingameassistant

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Riattiva l'assistente dopo il riavvio del telefono o un aggiornamento dell'app. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            AssistantService.sync(context)
        }
    }
}
