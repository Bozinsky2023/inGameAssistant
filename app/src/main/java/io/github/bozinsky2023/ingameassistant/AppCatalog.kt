package io.github.bozinsky2023.ingameassistant

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import java.text.Collator

data class AppEntry(val packageName: String, val label: String, val isGame: Boolean)

data class AppIcon(val packageName: String, val label: String, val icon: Bitmap)

/** Le app installate che hanno un'icona nel launcher. Da usare fuori dal thread principale. */
class AppCatalog(private val context: Context) {
    private val packages = context.packageManager

    fun launchable(): List<AppEntry> {
        val collator = Collator.getInstance()
        return query(Intent.CATEGORY_LAUNCHER)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .map { AppEntry(it.packageName, it.loadLabel(packages).toString(), isGame(it)) }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
    }

    /** I launcher. La priorità negativa indica il ripiego interno di Impostazioni, che non lo è. */
    fun homePackages(): Set<String> =
        query(Intent.CATEGORY_HOME)
            .filter { it.priority >= 0 }
            .map { it.activityInfo.packageName }
            .toSet()

    fun withIcon(app: AppEntry): AppIcon {
        val size = context.resources.getDimensionPixelSize(R.dimen.app_icon)
        val drawable = try {
            packages.getApplicationIcon(app.packageName)
        } catch (_: PackageManager.NameNotFoundException) {
            packages.defaultActivityIcon
        }
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(Canvas(bitmap))
        return AppIcon(app.packageName, app.label, bitmap)
    }

    private fun query(category: String): List<ResolveInfo> =
        packages.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(category),
            PackageManager.ResolveInfoFlags.of(0),
        )

    @Suppress("DEPRECATION") // FLAG_IS_GAME: molti giochi meno recenti dichiarano solo questo
    private fun isGame(info: ApplicationInfo): Boolean =
        info.category == ApplicationInfo.CATEGORY_GAME ||
            info.flags and ApplicationInfo.FLAG_IS_GAME != 0
}
