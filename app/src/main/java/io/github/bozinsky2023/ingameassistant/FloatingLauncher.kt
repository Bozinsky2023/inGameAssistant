package io.github.bozinsky2023.ingameassistant

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import io.github.bozinsky2023.ingameassistant.core.Box
import io.github.bozinsky2023.ingameassistant.core.LaunchSpec

/** Apre un'app in finestra fluttuante con il solo supporto nativo di Android. */
class FloatingLauncher(private val context: Context) {

    /** Restituisce false se l'app non si può aprire in nessun modo. */
    fun launch(packageName: String, bounds: Box): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        // CLEAR_TASK: se l'app è già aperta a schermo intero, Android riusa quel task e ignora
        // le opzioni di finestra. Ripartire da un task nuovo le applica davvero.
        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK,
        )
        val plain = Intent(intent)
        val spec = LaunchSpec.forManufacturer(Build.MANUFACTURER)
        intent.putExtra("android.intent.extra.WINDOWING_MODE", spec.windowingMode)
        intent.putExtra("android.intent.extra.LAUNCH_WINDOWING_MODE", spec.windowingMode)
        spec.booleanExtras.forEach { intent.putExtra(it, true) }
        return start(intent, options(spec, bounds)) || start(plain, null)
    }

    private fun options(spec: LaunchSpec, bounds: Box): Bundle {
        val options = ActivityOptions.makeBasic()
        if (spec.useBounds) {
            options.launchBounds = Rect(bounds.left, bounds.top, bounds.right, bounds.bottom)
        }
        return options.toBundle().apply {
            putInt("android.activity.windowingMode", spec.windowingMode)
        }
    }

    private fun start(intent: Intent, options: Bundle?): Boolean = try {
        context.startActivity(intent, options)
        true
    } catch (e: RuntimeException) {
        Log.w("inGameAssistant", "Avvio non riuscito: ${intent.`package`}", e)
        false
    }

    companion object {
        /** Vero se il telefono dichiara di saper aprire le app in finestra, o se è un Nothing. */
        fun isDeclared(context: Context): Boolean =
            LaunchSpec.forManufacturer(Build.MANUFACTURER) == LaunchSpec.NOTHING ||
                context.packageManager.hasSystemFeature("android.software.freeform_window_management") ||
                try {
                    Settings.Global.getInt(context.contentResolver, "enable_freeform_support", 0) != 0
                } catch (_: SecurityException) {
                    false
                }
    }
}
