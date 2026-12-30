package io.github.bozinsky2023.ingameassistant

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.ImageView
import android.widget.TextView

/** La tendina: recenti, preferiti e "+", che apre la griglia di tutte le app. */
class Drawer(
    private val context: Context,
    private val windows: WindowManager,
    private val listener: Listener,
) {
    interface Listener {
        fun onLaunch(packageName: String)
        fun onGridRequested()
        fun onFavoriteToggled(packageName: String)
    }

    private var root: View? = null
    private var grid: GridAdapter? = null

    val isOpen get() = root != null

    @SuppressLint("InflateParams") // è la radice di una finestra: non ha un contenitore
    fun open(): Boolean {
        if (isOpen) return true
        val view = LayoutInflater.from(context).inflate(R.layout.drawer, null)
        val params = overlayParams("inGameAssistant:drawer").apply {
            width = ViewGroup.LayoutParams.MATCH_PARENT
            height = ViewGroup.LayoutParams.MATCH_PARENT
        }
        val content = view.findViewById<View>(R.id.drawer_content)
        view.setOnApplyWindowInsetsListener { _, insets ->
            val safe = insets.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
            )
            content.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            WindowInsets.CONSUMED
        }
        view.setOnClickListener { close() }
        view.findViewById<View>(R.id.add).setOnClickListener { toggleGrid() }
        if (!windows.tryAdd(view, params)) return false
        root = view
        val panel = view.findViewById<View>(R.id.panel)
        panel.translationX = -context.resources.getDimension(R.dimen.panel_width)
        panel.animate().translationX(0f).setDuration(160).start()
        return true
    }

    fun close() {
        val view = root ?: return
        root = null
        grid = null
        windows.removeViewImmediate(view)
    }

    fun showShortcuts(recents: List<AppIcon>, favorites: List<AppIcon>) {
        val view = root ?: return
        fill(view.findViewById(R.id.recents), recents)
        fill(view.findViewById(R.id.favorites), favorites)
        view.findViewById<View>(R.id.divider).visibility =
            if (recents.isEmpty()) View.GONE else View.VISIBLE
        grid?.let {
            it.favorites = favorites.map(AppIcon::packageName).toSet()
            it.notifyDataSetChanged()
        }
    }

    fun showGrid(apps: List<AppIcon>, favorites: Set<String>) {
        val view = root ?: return
        view.findViewById<View>(R.id.loading).visibility = View.GONE
        val adapter = GridAdapter(apps, favorites)
        grid = adapter
        view.findViewById<GridView>(R.id.grid).apply {
            this.adapter = adapter
            setOnItemClickListener { _, _, position, _ ->
                listener.onFavoriteToggled(apps[position].packageName)
            }
        }
    }

    private fun toggleGrid() {
        val panel = root?.findViewById<View>(R.id.grid_panel) ?: return
        if (panel.visibility == View.VISIBLE) {
            panel.visibility = View.GONE
        } else {
            panel.visibility = View.VISIBLE
            if (grid == null) listener.onGridRequested()
        }
    }

    private fun fill(column: ViewGroup, apps: List<AppIcon>) {
        column.removeAllViews()
        for (app in apps) {
            val item = LayoutInflater.from(context)
                .inflate(R.layout.item_shortcut, column, false) as ImageView
            item.setImageBitmap(app.icon)
            item.contentDescription = app.label
            item.setOnClickListener { listener.onLaunch(app.packageName) }
            column.addView(item)
        }
    }

    private inner class GridAdapter(val apps: List<AppIcon>, var favorites: Set<String>) : BaseAdapter() {
        override fun getCount() = apps.size
        override fun getItem(position: Int) = apps[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, recycled: View?, parent: ViewGroup): View {
            val cell = recycled
                ?: LayoutInflater.from(context).inflate(R.layout.item_grid, parent, false)
            val app = apps[position]
            val chosen = app.packageName in favorites
            cell.findViewById<ImageView>(R.id.icon).setImageBitmap(app.icon)
            cell.findViewById<TextView>(R.id.label).text = app.label
            cell.findViewById<View>(R.id.check).visibility = if (chosen) View.VISIBLE else View.GONE
            cell.isActivated = chosen
            cell.stateDescription = if (chosen) context.getString(R.string.favorite_state) else null
            return cell
        }
    }
}
