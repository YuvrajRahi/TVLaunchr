package com.example.minimaltvlauncher

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.LruCache
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

data class MediaItem(
    val title: String,
    val source: String,
    val category: String, // "Movie" or "Series"
    val genre: String,
    val duration: String,
    val synopsis: String,
    val targetPackage: String,
    val fallbackColors: IntArray,
    val posterUrl: String,
    val backdropUrl: String
)

data class AppEntry(
    val label: String,
    val packageName: String,
    val banner: Drawable,
    val launchIntent: Intent
)

class MainActivity : AppCompatActivity() {

    private lateinit var ivHeroBack: ImageView
    private lateinit var ivHeroFront: ImageView
    private lateinit var tvHeroSource: TextView
    private lateinit var tvHeroTitle: TextView
    private lateinit var tvMetaType: TextView
    private lateinit var tvMetaGenre: TextView
    private lateinit var tvMetaDuration: TextView
    private lateinit var tvHeroSynopsis: TextView
    private lateinit var tvRowTitle: TextView

    private lateinit var homeContainer: LinearLayout
    private lateinit var appsDrawerContainer: LinearLayout
    private lateinit var tabForYou: TextView
    private lateinit var tabMovies: TextView
    private lateinit var tabShows: TextView
    private lateinit var tabApps: TextView

    private lateinit var rvTrending: RecyclerView
    private lateinit var rvDock: RecyclerView
    private lateinit var rvAllApps: RecyclerView

    private var allApps = listOf<AppEntry>()
    private var currentSpotlightTitle = ""
    private val imageCache = LruCache<String, Bitmap>(24)

    private val catalog = listOf(
        MediaItem(
            title = "Low Tide",
            source = "New on Netflix",
            category = "Series",
            genre = "Thriller",
            duration = "2 seasons",
            synopsis = "A lighthouse keeper's daughter finds the one ship that never came back.",
            targetPackage = "com.netflix.ninja",
            fallbackColors = intArrayOf(Color.parseColor("#16232E"), Color.parseColor("#0B1016")),
            posterUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=400&q=80",
            backdropUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=1280&q=80"
        ),
        MediaItem(
            title = "Neon Orchard",
            source = "Trending on Apple TV",
            category = "Movie",
            genre = "Sci-Fi",
            duration = "2h 14m",
            synopsis = "The last farm on Earth grows under glass, and someone is stealing the light.",
            targetPackage = "com.apple.atve.androidtv.appletv",
            fallbackColors = intArrayOf(Color.parseColor("#2A1638"), Color.parseColor("#0F0A18")),
            posterUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=400&q=80",
            backdropUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=1280&q=80"
        ),
        MediaItem(
            title = "The Long Summer",
            source = "New on Prime Video",
            category = "Movie",
            genre = "Drama",
            duration = "1h 48m",
            synopsis = "Three friends, one road, and the last August before everything changes.",
            targetPackage = "com.amazon.amazonvideo.livingroom",
            fallbackColors = intArrayOf(Color.parseColor("#4A3219"), Color.parseColor("#14100C")),
            posterUrl = "https://images.unsplash.com/photo-1469474968028-56623f02e42e?w=400&q=80",
            backdropUrl = "https://images.unsplash.com/photo-1469474968028-56623f02e42e?w=1280&q=80"
        ),
        MediaItem(
            title = "Paper Moons",
            source = "Just added to Disney+",
            category = "Movie",
            genre = "Animation",
            duration = "1h 52m",
            synopsis = "A girl with a lantern keeps a floating city from drifting out to sea.",
            targetPackage = "com.disney.disneyplus",
            fallbackColors = intArrayOf(Color.parseColor("#1B2845"), Color.parseColor("#0D1324")),
            posterUrl = "https://images.unsplash.com/photo-1534447677768-be436bb09401?w=400&q=80",
            backdropUrl = "https://images.unsplash.com/photo-1534447677768-be436bb09401?w=1280&q=80"
        ),
        MediaItem(
            title = "Crimson Hall",
            source = "Popular on HBO Max",
            category = "Series",
            genre = "Mystery",
            duration = "1 season",
            synopsis = "Behind velvet curtains, four heirs compete for an estate that rewrites memories.",
            targetPackage = "com.hbo.hbonow",
            fallbackColors = intArrayOf(Color.parseColor("#3B1219"), Color.parseColor("#12080A")),
            posterUrl = "https://images.unsplash.com/photo-1509198397868-475647b2a1e5?w=400&q=80",
            backdropUrl = "https://images.unsplash.com/photo-1509198397868-475647b2a1e5?w=1280&q=80"
        ),
        MediaItem(
            title = "Deep Horizon",
            source = "Featured on Plex",
            category = "Movie",
            genre = "Documentary",
            duration = "1h 36m",
            synopsis = "Tracking giant humpbacks across uncharted arctic currents in 4K HDR.",
            targetPackage = "com.plexapp.android",
            fallbackColors = intArrayOf(Color.parseColor("#13313D"), Color.parseColor("#09151B")),
            posterUrl = "https://images.unsplash.com/photo-1568430462989-44163eb1752f?w=400&q=80",
            backdropUrl = "https://images.unsplash.com/photo-1568430462989-44163eb1752f?w=1280&q=80"
        ),
        MediaItem(
            title = "Orbit Zero",
            source = "Trending on YouTube",
            category = "Series",
            genre = "Sci-Fi",
            duration = "3 seasons",
            synopsis = "Stranded above a ringed gas giant, an engineer decodes a signal from home.",
            targetPackage = "com.google.android.youtube.tv",
            fallbackColors = intArrayOf(Color.parseColor("#2B2118"), Color.parseColor("#0F0D0B")),
            posterUrl = "https://images.unsplash.com/photo-1446776811953-b23d57bd21aa?w=400&q=80",
            backdropUrl = "https://images.unsplash.com/photo-1446776811953-b23d57bd21aa?w=1280&q=80"
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (appsDrawerContainer.visibility == View.VISIBLE) {
                    selectTab("FOR_YOU")
                }
            }
        })

        bindViews()
        setupTabsAndButtons()
        refreshApps()
        applyMediaFilter("FOR_YOU")
        updateHero(catalog[2]) // Start with "The Long Summer" spotlight
    }

    private fun bindViews() {
        ivHeroBack = findViewById(R.id.ivHeroBack)
        ivHeroFront = findViewById(R.id.ivHeroFront)
        tvHeroSource = findViewById(R.id.tvHeroSource)
        tvHeroTitle = findViewById(R.id.tvHeroTitle)
        tvMetaType = findViewById(R.id.tvMetaType)
        tvMetaGenre = findViewById(R.id.tvMetaGenre)
        tvMetaDuration = findViewById(R.id.tvMetaDuration)
        tvHeroSynopsis = findViewById(R.id.tvHeroSynopsis)
        tvRowTitle = findViewById(R.id.tvRowTitle)

        homeContainer = findViewById(R.id.homeContainer)
        appsDrawerContainer = findViewById(R.id.appsDrawerContainer)
        tabForYou = findViewById(R.id.tabForYou)
        tabMovies = findViewById(R.id.tabMovies)
        tabShows = findViewById(R.id.tabShows)
        tabApps = findViewById(R.id.tabApps)

        rvTrending = findViewById(R.id.rvTrending)
        rvDock = findViewById(R.id.rvDock)
        rvAllApps = findViewById(R.id.rvAllApps)

        rvTrending.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvDock.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvAllApps.layoutManager = GridLayoutManager(this, 6)
    }

    private fun setupTabsAndButtons() {
        tabForYou.setOnClickListener { selectTab("FOR_YOU") }
        tabMovies.setOnClickListener { selectTab("MOVIES") }
        tabShows.setOnClickListener { selectTab("SHOWS") }
        tabApps.setOnClickListener { selectTab("APPS") }

        findViewById<View>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }

        findViewById<View>(R.id.btnInputs).setOnClickListener {
            val tclInput = packageManager.getLaunchIntentForPackage("com.tcl.tv")
            if (tclInput != null) {
                startActivity(tclInput)
            } else {
                Toast.makeText(this, "TCL Input Service not found", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun selectTab(tab: String) {
        val tabs = listOf(tabForYou to "FOR_YOU", tabMovies to "MOVIES", tabShows to "SHOWS", tabApps to "APPS")
        for ((view, key) in tabs) {
            val active = key == tab
            view.isSelected = active
            view.setTextColor(if (active) Color.WHITE else Color.parseColor("#CBD5E1"))
        }

        if (tab == "APPS") {
            homeContainer.visibility = View.GONE
            appsDrawerContainer.visibility = View.VISIBLE
        } else {
            appsDrawerContainer.visibility = View.GONE
            homeContainer.visibility = View.VISIBLE
            applyMediaFilter(tab)
        }
    }

    private fun applyMediaFilter(tab: String) {
        val filtered = when (tab) {
            "MOVIES" -> {
                tvRowTitle.text = "Movies in your apps"
                catalog.filter { it.category == "Movie" }
            }
            "SHOWS" -> {
                tvRowTitle.text = "Shows in your apps"
                catalog.filter { it.category == "Series" }
            }
            else -> {
                tvRowTitle.text = "Trending in your apps"
                catalog
            }
        }
        rvTrending.adapter = PosterAdapter(filtered)
        if (filtered.isNotEmpty()) updateHero(filtered[0])
    }

    private fun updateHero(item: MediaItem) {
        if (currentSpotlightTitle == item.title) return
        currentSpotlightTitle = item.title

        tvHeroSource.text = item.source
        tvHeroTitle.text = item.title
        tvMetaType.text = item.category
        tvMetaGenre.text = item.genre
        tvMetaDuration.text = item.duration
        tvHeroSynopsis.text = item.synopsis

        val grad = GradientDrawable(GradientDrawable.Orientation.TL_BR, item.fallbackColors)
        ivHeroBack.setImageDrawable(ivHeroFront.drawable ?: grad)
        ivHeroFront.alpha = 0f
        ivHeroFront.setImageDrawable(grad)
        ivHeroFront.animate().alpha(1f).setDuration(320).start()

        loadBitmapAsync(item.backdropUrl) { bmp ->
            if (bmp != null && currentSpotlightTitle == item.title) {
                ivHeroFront.alpha = 0f
                ivHeroFront.setImageBitmap(bmp)
                ivHeroFront.animate().alpha(1f).setDuration(350).start()
            }
        }
    }

    private fun refreshApps() {
        val prefs = getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        val hidden = prefs.getStringSet("hidden_pkgs", emptySet()) ?: emptySet()
        val pinned = prefs.getStringSet("pinned_pkgs", emptySet()) ?: emptySet()

        val pm = packageManager
        val map = LinkedHashMap<String, AppEntry>()

        val leanback = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        for (info in pm.queryIntentActivities(leanback, 0)) {
            val pkg = info.activityInfo.packageName
            if (pkg == packageName || hidden.contains(pkg)) continue
            val intent = pm.getLeanbackLaunchIntentForPackage(pkg) ?: continue
            val drawable = info.activityInfo.loadBanner(pm) ?: info.loadIcon(pm)
            map[pkg] = AppEntry(info.loadLabel(pm).toString(), pkg, drawable, intent)
        }

        val standard = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        for (info in pm.queryIntentActivities(standard, 0)) {
            val pkg = info.activityInfo.packageName
            if (pkg == packageName || hidden.contains(pkg) || map.containsKey(pkg)) continue
            val intent = pm.getLaunchIntentForPackage(pkg) ?: continue
            map[pkg] = AppEntry(info.loadLabel(pm).toString(), pkg, info.loadIcon(pm), intent)
        }

        allApps = map.values.sortedBy { it.label.lowercase() }

        val preferredOrder = listOf(
            "com.netflix.ninja",
            "com.google.android.youtube.tv",
            "com.amazon.amazonvideo.livingroom",
            "com.disney.disneyplus",
            "com.hbo.hbonow",
            "com.apple.atve.androidtv.appletv",
            "com.plexapp.android",
            "com.spotify.tv.android",
            "com.crunchyroll.crunchyroid"
        )

        val dockList = if (pinned.isNotEmpty()) {
            allApps.filter { pinned.contains(it.packageName) }
        } else {
            val matched = preferredOrder.mapNotNull { map[it] }
            if (matched.size >= 4) matched.take(7) else allApps.take(7)
        }

        rvDock.adapter = DockAdapter(dockList)
        rvAllApps.adapter = GridAppAdapter(allApps)
    }

    private fun showAppOptions(app: AppEntry) {
        val prefs = getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        val pinned = prefs.getStringSet("pinned_pkgs", emptySet())?.toMutableSet() ?: mutableSetOf()
        val hidden = prefs.getStringSet("hidden_pkgs", emptySet())?.toMutableSet() ?: mutableSetOf()
        val isPinned = pinned.contains(app.packageName)

        val options = mutableListOf(
            if (isPinned) "Unpin from Bottom Dock" else "Pin to Bottom Dock",
            "App Info & Force Stop",
            "Hide from Launcher"
        )
        if (hidden.isNotEmpty()) {
            options.add("Restore Hidden Apps (${hidden.size})")
        }

        AlertDialog.Builder(this)
            .setTitle(app.label)
            .setItems(options.toTypedArray()) { _, which ->
                when (which) {
                    0 -> {
                        if (isPinned) pinned.remove(app.packageName) else pinned.add(app.packageName)
                        prefs.edit().putStringSet("pinned_pkgs", pinned).apply()
                        refreshApps()
                    }
                    1 -> {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${app.packageName}")
                        }
                        startActivity(intent)
                    }
                    2 -> {
                        hidden.add(app.packageName)
                        prefs.edit().putStringSet("hidden_pkgs", hidden).apply()
                        refreshApps()
                    }
                    3 -> {
                        prefs.edit().remove("hidden_pkgs").apply()
                        refreshApps()
                    }
                }
            }
            .show()
    }

    private fun loadBitmapAsync(url: String, callback: (Bitmap?) -> Unit) {
        imageCache.get(url)?.let {
            callback(it)
            return
        }
        lifecycleScope.launch(Dispatchers.IO) {
            val bmp = try {
                URL(url).openStream().use { BitmapFactory.decodeStream(it) }
            } catch (_: Exception) {
                null
            }
            if (bmp != null) imageCache.put(url, bmp)
            withContext(Dispatchers.Main) { callback(bmp) }
        }
    }

    private fun applyRoundCorners(view: View, radiusDp: Float) {
        val px = radiusDp * resources.displayMetrics.density
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                outline.setRoundRect(0, 0, v.width, v.height, px)
            }
        }
        view.clipToOutline = true
    }

    // 1. Trending 2:3 Poster Adapter
    inner class PosterAdapter(private val items: List<MediaItem>) :
        RecyclerView.Adapter<PosterAdapter.VH>() {

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val poster: ImageView = v.findViewById(R.id.ivPoster)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_poster, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            applyRoundCorners(holder.poster, 14f)
            holder.poster.setImageDrawable(
                GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, item.fallbackColors)
            )
            loadBitmapAsync(item.posterUrl) { bmp ->
                if (bmp != null) holder.poster.setImageBitmap(bmp)
            }

            holder.itemView.setOnFocusChangeListener { v, hasFocus ->
                val scale = if (hasFocus) 1.09f else 1.0f
                v.animate().scaleX(scale).scaleY(scale).setDuration(140).start()
                if (hasFocus) updateHero(item)
            }

            holder.itemView.setOnClickListener {
                val launch = packageManager.getLeanbackLaunchIntentForPackage(item.targetPackage)
                    ?: packageManager.getLaunchIntentForPackage(item.targetPackage)
                if (launch != null) {
                    startActivity(launch)
                } else {
                    Toast.makeText(this@MainActivity, "${item.title} (${item.source})", Toast.LENGTH_SHORT).show()
                }
            }
        }

        override fun getItemCount() = items.size
    }

    // 2. Floating Bottom Dock Adapter (with Animated White Tooltip Pill)
    inner class DockAdapter(private val apps: List<AppEntry>) :
        RecyclerView.Adapter<DockAdapter.VH>() {

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tooltip: TextView = v.findViewById(R.id.tvDockTooltip)
            val card: View = v.findViewById(R.id.dockCard)
            val banner: ImageView = v.findViewById(R.id.ivDockBanner)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_dock_app, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val app = apps[position]
            holder.tooltip.text = app.label
            applyRoundCorners(holder.banner, 14f)
            holder.banner.setImageDrawable(app.banner)

            holder.itemView.setOnFocusChangeListener { _, hasFocus ->
                val scale = if (hasFocus) 1.12f else 1.0f
                holder.card.animate().scaleX(scale).scaleY(scale).setDuration(130).start()
                holder.tooltip.animate()
                    .alpha(if (hasFocus) 1f else 0f)
                    .translationY(if (hasFocus) -4f else 6f)
                    .setDuration(130)
                    .start()
            }

            holder.itemView.setOnClickListener { startActivity(app.launchIntent) }
            holder.itemView.setOnLongClickListener {
                showAppOptions(app)
                true
            }
        }

        override fun getItemCount() = apps.size
    }

    // 3. Full Apps Drawer Grid Adapter
    inner class GridAppAdapter(private val apps: List<AppEntry>) :
        RecyclerView.Adapter<GridAppAdapter.VH>() {

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val icon: ImageView = v.findViewById(R.id.ivGridIcon)
            val name: TextView = v.findViewById(R.id.tvGridName)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_grid_app, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val app = apps[position]
            holder.name.text = app.label
            holder.icon.setImageDrawable(app.banner)

            holder.itemView.setOnFocusChangeListener { v, hasFocus ->
                val scale = if (hasFocus) 1.08f else 1.0f
                v.animate().scaleX(scale).scaleY(scale).setDuration(120).start()
            }

            holder.itemView.setOnClickListener { startActivity(app.launchIntent) }
            holder.itemView.setOnLongClickListener {
                showAppOptions(app)
                true
            }
        }

        override fun getItemCount() = apps.size
    }
}
