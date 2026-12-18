package com.cortext9.xovryn

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.*

class MainActivity : Activity() {
    private lateinit var root: FrameLayout
    private lateinit var appList: LinearLayout
    private var drawerOpen = false
    private data class AppEntry(val label: String, val pkg: String, val icon: android.graphics.drawable.Drawable)
    private var apps = emptyList<AppEntry>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF09051C.toInt()
        window.navigationBarColor = 0xFF09051C.toInt()
        loadApps()
        buildHome()
    }

    private fun loadApps() {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = packageManager.queryIntentActivities(query, 0).mapNotNull { r ->
            val ai = r.activityInfo.applicationInfo
            if (ai.packageName == packageName) null else AppEntry(r.loadLabel(packageManager).toString(), ai.packageName, r.loadIcon(packageManager))
        }.distinctBy { it.pkg }.sortedBy { it.label.lowercase() }
    }

    private fun glass(): GradientDrawable = GradientDrawable().apply {
        cornerRadius = 32f; setColor(0xC51A1240.toInt()); setStroke(1, 0x665F4BBA)
    }

    private fun label(s: String, size: Float, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(Color.WHITE)
        if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }

    private fun buildHome() {
        root = FrameLayout(this)
        val wallpaper = ImageView(this).apply {
            setImageDrawable(android.graphics.drawable.Drawable.createFromStream(assets.open("xovryn_wallpaper.png"), null))
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        root.addView(wallpaper, FrameLayout.LayoutParams(-1, -1))
        wallpaper.animate().translationYBy(-14f).setDuration(42000).setInterpolator(DecelerateInterpolator()).withEndAction {
            wallpaper.animate().translationY(0f).setDuration(42000).start()
        }.start()
        root.addView(View(this).apply { setBackgroundColor(0x44050019) }, FrameLayout.LayoutParams(-1, -1))
        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 48, 24, 24) }
        root.addView(column, FrameLayout.LayoutParams(-1, -1))
        column.addView(label("10:24", 54f).apply { gravity = Gravity.CENTER })
        column.addView(label("XOVRYN  •  LIVE / DREAM / EXPLORE", 12f, true).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, 24) })
        column.addView(Space(this), LinearLayout.LayoutParams(1, 0, 1f))
        val search = EditText(this).apply {
            hint = "Search apps"; setHintTextColor(0xFFB9ADD9.toInt()); setTextColor(Color.WHITE)
            textSize = 16f; background = glass(); setPadding(18, 0, 18, 0); singleLine = true
            setOnClickListener { openDrawer() }
        }
        column.addView(search, LinearLayout.LayoutParams(-1, 56))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 18, 0, 0) }
        action(actions, "Apps", android.R.drawable.ic_menu_view) { openDrawer() }
        action(actions, "Live wallpaper", android.R.drawable.ic_menu_gallery) { chooseWallpaper() }
        action(actions, "Settings", android.R.drawable.ic_menu_preferences) { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
        column.addView(actions)
        setContentView(root)
    }

    private fun action(parent: LinearLayout, title: String, iconId: Int, click: () -> Unit) {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = glass(); setPadding(12, 14, 12, 14)
            isClickable = true; isFocusable = true; setOnClickListener { click() }
        }
        tile.addView(ImageView(this).apply { setImageResource(iconId); setColorFilter(Color.WHITE) }, LinearLayout.LayoutParams(28, 28))
        tile.addView(label(title, 11f).apply { setPadding(0, 6, 0, 0) })
        val lp = LinearLayout.LayoutParams(0, -2, 1f); lp.setMargins(5, 0, 5, 0); parent.addView(tile, lp)
    }

    private fun openDrawer() {
        if (drawerOpen) return
        drawerOpen = true
        val drawer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(20, 28, 20, 18)
            background = GradientDrawable().apply { setColor(0xF5080620.toInt()); cornerRadii = floatArrayOf(34f,34f,34f,34f,0f,0f,0f,0f) }
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(label("Applications", 24f, true), LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(Button(this).apply { text = "Close"; setOnClickListener { closeDrawer(drawer) } })
        drawer.addView(header)
        val filter = EditText(this).apply { hint = "Find an app"; setHintTextColor(0xFFB7A9D7.toInt()); setTextColor(Color.WHITE); background = glass(); setPadding(16, 0, 16, 0); singleLine = true }
        val filterLp = LinearLayout.LayoutParams(-1, 52); filterLp.setMargins(0, 16, 0, 12); drawer.addView(filter, filterLp)
        val scroll = ScrollView(this)
        appList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(appList); drawer.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        renderApps("")
        filter.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { renderApps(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        root.addView(drawer, FrameLayout.LayoutParams(-1, (resources.displayMetrics.heightPixels * .88f).toInt(), Gravity.BOTTOM))
        drawer.translationY = resources.displayMetrics.heightPixels.toFloat()
        drawer.animate().translationY(0f).setDuration(320).setInterpolator(DecelerateInterpolator()).start()
    }

    private fun renderApps(filter: String) {
        appList.removeAllViews()
        apps.filter { it.label.contains(filter, true) }.forEach { app ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; background = glass(); setPadding(14, 8, 14, 8) }
            row.addView(ImageView(this).apply { setImageDrawable(app.icon) }, LinearLayout.LayoutParams(42, 42))
            row.addView(label(app.label, 15f).apply { setPadding(14, 0, 0, 0) }, LinearLayout.LayoutParams(0, -2, 1f))
            row.setOnClickListener { packageManager.getLaunchIntentForPackage(app.pkg)?.let { startActivity(it) } }
            val lp = LinearLayout.LayoutParams(-1, 60); lp.setMargins(0, 4, 0, 4); appList.addView(row, lp)
        }
    }

    private fun closeDrawer(view: View) {
        view.animate().translationY(resources.displayMetrics.heightPixels.toFloat()).setDuration(260).withEndAction {
            root.removeView(view); drawerOpen = false
        }.start()
    }

    private fun chooseWallpaper() {
        val component = ComponentName(this, XovrynWallpaperService::class.java)
        startActivity(Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component))
    }
}
