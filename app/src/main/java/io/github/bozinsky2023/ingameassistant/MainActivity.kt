package io.github.bozinsky2023.ingameassistant

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.ListView
import android.widget.Switch
import android.widget.TextView
import java.util.concurrent.Executors

/** Il menù: permessi e scelta dei giochi su cui l'assistente si attiva. */
class MainActivity : Activity() {
    private val loader = Executors.newSingleThreadExecutor()
    private val adapter = GamesAdapter()
    private lateinit var prefs: Prefs
    private lateinit var header: View
    private var apps: List<Pair<AppEntry, AppIcon>>? = null
    private var showAll = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        showAll = savedInstanceState?.getBoolean(SHOW_ALL) ?: false
        setContentView(R.layout.activity_main)
        val list = findViewById<ListView>(R.id.list)
        list.setOnApplyWindowInsetsListener { view, insets ->
            val safe = insets.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
            )
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            WindowInsets.CONSUMED
        }
        header = layoutInflater.inflate(R.layout.main_header, list, false)
        list.addHeaderView(header, null, false)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, position, _ ->
            adapter.shown.getOrNull(position - list.headerViewsCount)?.let { toggle(it.first.packageName) }
        }
        header.findViewById<Switch>(R.id.show_all).apply {
            isChecked = showAll
            setOnCheckedChangeListener { _, checked ->
                showAll = checked
                refreshList()
            }
        }
        header.findViewById<View>(R.id.app_info).setOnClickListener {
            open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, ownUri()))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
        AssistantService.sync(this)
        loader.execute {
            val catalog = AppCatalog(this)
            val loaded = catalog.launchable().map { it to catalog.withIcon(it) }
            runOnUiThread {
                apps = loaded
                refreshList()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(SHOW_ALL, showAll)
    }

    override fun onDestroy() {
        loader.shutdown()
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val denied = grantResults.firstOrNull() == PackageManager.PERMISSION_DENIED
        // Se Android non mostra più la richiesta, resta solo la pagina delle impostazioni.
        if (denied && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
            open(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            )
        }
    }

    private fun toggle(game: String) {
        prefs.games = prefs.games.let { if (game in it) it - game else it + game }
        adapter.notifyDataSetChanged()
        refreshStatus()
        AssistantService.sync(this)
    }

    private fun refreshList() {
        val loaded = apps ?: return
        val games = prefs.games
        adapter.shown = loaded.filter { (app, _) -> showAll || app.isGame || app.packageName in games }
        adapter.notifyDataSetChanged()
        header.findViewById<TextView>(R.id.list_message).apply {
            visibility = if (adapter.shown.isEmpty()) View.VISIBLE else View.GONE
            setText(R.string.no_games)
        }
        refreshStatus()
    }

    private fun refreshStatus() {
        val text = when {
            !Permissions.ready(this) -> R.string.status_permissions
            prefs.games.isEmpty() -> R.string.status_games
            else -> R.string.status_active
        }
        header.findViewById<TextView>(R.id.status).setText(text)
    }

    @SuppressLint("BatteryLife") // facoltativo, e lo decide l'utente nella finestra di sistema
    private fun refreshPermissions() {
        row(R.id.permission_overlay, R.string.overlay_title, R.string.overlay_text, Permissions.overlay(this)) {
            open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, ownUri()))
        }
        row(R.id.permission_usage, R.string.usage_title, R.string.usage_text, Permissions.usage(this)) {
            open(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, ownUri()),
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
            )
        }
        row(
            R.id.permission_notifications, R.string.notifications_title, R.string.notifications_text,
            Permissions.notifications(this),
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        row(R.id.permission_battery, R.string.battery_title, R.string.battery_text, Permissions.battery(this)) {
            open(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, ownUri()),
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            )
        }
        header.findViewById<View>(R.id.restricted).visibility =
            if (Permissions.ready(this)) View.GONE else View.VISIBLE
        header.findViewById<TextView>(R.id.floating_support).setText(
            if (FloatingLauncher.isDeclared(this)) R.string.floating_yes else R.string.floating_no,
        )
        refreshStatus()
    }

    private fun row(id: Int, title: Int, text: Int, granted: Boolean, action: () -> Unit) {
        val row = header.findViewById<View>(id)
        row.findViewById<TextView>(R.id.title).setText(title)
        row.findViewById<TextView>(R.id.text).setText(text)
        row.findViewById<View>(R.id.granted).visibility = if (granted) View.VISIBLE else View.GONE
        row.findViewById<Button>(R.id.grant).apply {
            visibility = if (granted) View.GONE else View.VISIBLE
            contentDescription = getString(R.string.grant_description, getString(title))
            setOnClickListener { action() }
        }
    }

    private fun ownUri() = android.net.Uri.fromParts("package", packageName, null)

    /** Apre la prima pagina di impostazioni disponibile su questo telefono. */
    private fun open(vararg intents: Intent) {
        for (intent in intents) {
            try {
                startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // si prova la successiva
            }
        }
    }

    private inner class GamesAdapter : BaseAdapter() {
        var shown: List<Pair<AppEntry, AppIcon>> = emptyList()

        override fun getCount() = shown.size
        override fun getItem(position: Int) = shown[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, recycled: View?, parent: ViewGroup): View {
            val row = recycled ?: layoutInflater.inflate(R.layout.item_game, parent, false)
            val (app, icon) = shown[position]
            row.findViewById<ImageView>(R.id.icon).setImageBitmap(icon.icon)
            row.findViewById<TextView>(R.id.label).text = app.label
            row.findViewById<CheckBox>(R.id.check).isChecked = app.packageName in prefs.games
            return row
        }
    }

    private companion object {
        const val SHOW_ALL = "showAll"
    }
}
