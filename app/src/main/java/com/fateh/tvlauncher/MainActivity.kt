package com.fateh.tvlauncher

import android.app.Activity
import android.app.AlertDialog
import android.content.pm.ApplicationInfo
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var root: FrameLayout
    private lateinit var page: LinearLayout
    private lateinit var shelf: LinearLayout
    private lateinit var clock: TextView
    private lateinit var backdrop: AtmosphereView
    private var apps: List<ApplicationInfo> = emptyList()
    private var selected: ApplicationInfo? = null
    private var allApps = false
    private val prefs by lazy { getSharedPreferences("fateh_launcher", MODE_PRIVATE) }
    private val handler = Handler(Looper.getMainLooper())
    private val clockTick = object : Runnable {
        override fun run() {
            if (::clock.isInitialized) clock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        apps = loadApps()
        selected = apps.firstOrNull { suggested(it.packageName) } ?: apps.firstOrNull()
        root = FrameLayout(this)
        backdrop = AtmosphereView()
        root.addView(backdrop, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        showHome(false)
        handler.post(clockTick)
    }

    override fun onDestroy() { handler.removeCallbacks(clockTick); super.onDestroy() }

    private fun showHome(showAll: Boolean) {
        allApps = showAll
        root.removeView(pageOrNull())
        val compact = resources.configuration.screenHeightDp <= 500
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            setPadding(dp(56), dp(if (compact) 8 else 18), dp(56), dp(8))
        }
        root.addView(page, FrameLayout.LayoutParams(-1, -1))
        buildTopBar(compact)
        if (!showAll) buildFeature(compact)
        buildShelfHeading(showAll)
        val scroller = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipChildren = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        shelf = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        scroller.addView(shelf)
        page.addView(scroller, LinearLayout.LayoutParams(-1, dp(if (compact) 142 else 178)))
        fillShelf(showAll, compact)
        buildFooter()
        page.alpha = 0f
        page.translationY = dp(12).toFloat()
        page.animate().alpha(1f).translationY(0f).setDuration(300).start()
        if (shelf.childCount > 0) shelf.getChildAt(0).requestFocus()
    }

    private fun pageOrNull(): View? = if (::page.isInitialized) page else null

    private fun buildTopBar(compact: Boolean) {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "✦  FATEH"
            textSize = if (compact) 19f else 22f
            letterSpacing = .12f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
        }
        bar.addView(brand, LinearLayout.LayoutParams(0, dp(48), 1.25f))
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        tabs.addView(navTab("الرئيسية", true) { showHome(false) })
        tabs.addView(navTab("الأفلام والتطبيقات", false) { showHome(true) })
        bar.addView(tabs, LinearLayout.LayoutParams(0, dp(48), 2f))
        val setting = TextView(this).apply {
            text = "⚙"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(0xffeaf0ff.toInt())
            background = rounded(0x332d4265, 0x557f9ac2, 18)
            isFocusable = true
            setOnClickListener { settings() }
            focusEffect(this)
        }
        bar.addView(setting, LinearLayout.LayoutParams(dp(54), dp(46)))
        clock = TextView(this).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            textSize = if (compact) 22f else 25f
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            typeface = Typeface.create("sans-serif-light", 0)
            setTextColor(Color.WHITE)
            setPadding(dp(22), 0, 0, 0)
        }
        bar.addView(clock, LinearLayout.LayoutParams(dp(100), dp(48)))
        page.addView(bar)
    }

    private fun navTab(label: String, active: Boolean, action: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 14f
        gravity = Gravity.CENTER
        setTextColor(if (active) Color.WHITE else 0xffaab7ce.toInt())
        setPadding(dp(16), 0, dp(16), 0)
        isFocusable = true
        setOnClickListener { action() }
        focusEffect(this)
    }

    private fun buildFeature(compact: Boolean) {
        val app = selected ?: apps.firstOrNull()
        val feature = FrameLayout(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xff20385f.toInt(), 0xff111d35.toInt(), 0xff0b1020.toInt())).apply {
                cornerRadius = dp(26).toFloat()
            }
            clipChildren = false
        }
        val glow = View(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0x334c83cf, 0x002d3f66)).apply { cornerRadius = dp(26).toFloat() }
        }
        feature.addView(glow, FrameLayout.LayoutParams(dp(360), -1, Gravity.RIGHT))
        val copy = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(34), dp(12), dp(10), dp(12))
        }
        val eyebrow = TextView(this).apply {
            text = "تجربتك الترفيهية"
            textSize = 13f
            letterSpacing = .08f
            setTextColor(0xffb6c9e8.toInt())
        }
        val name = TextView(this).apply {
            text = app?.let { packageManager.getApplicationLabel(it).toString() } ?: "FATEH TV"
            textSize = if (compact) 30f else 38f
            typeface = Typeface.create("sans-serif-medium", 0)
            setTextColor(Color.WHITE)
            setPadding(0, dp(5), 0, dp(4))
        }
        val desc = TextView(this).apply {
            text = "تابع محتواك المفضل، كل تطبيقاتك في مكان واحد"
            textSize = 14f
            setTextColor(0xffc1cde0.toInt())
        }
        copy.addView(eyebrow)
        copy.addView(name)
        copy.addView(desc)
        feature.addView(copy, FrameLayout.LayoutParams(0, -1, Gravity.LEFT).apply {
            width = dp(560)
        })
        if (app != null) {
            val icon = ImageView(this).apply {
                setImageDrawable(packageManager.getApplicationIcon(app))
                scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(dp(12), dp(12), dp(12), dp(12))
                background = rounded(0x332d4265, 0x447e9ac5, 28)
                elevation = dp(12).toFloat()
            }
            feature.addView(icon, FrameLayout.LayoutParams(dp(if (compact) 112 else 142), dp(if (compact) 112 else 142),
                Gravity.RIGHT or Gravity.CENTER_VERTICAL).apply { rightMargin = dp(70) })
        }
        val lp = LinearLayout.LayoutParams(-1, dp(if (compact) 160 else 202))
        lp.setMargins(0, dp(if (compact) 12 else 22), 0, dp(3))
        page.addView(feature, lp)
    }

    private fun buildShelfHeading(showAll: Boolean) {
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(7))
        }
        val title = TextView(this).apply {
            text = if (showAll) "كل التطبيقات" else "تطبيقاتك"
            textSize = 21f
            typeface = Typeface.create("sans-serif-medium", 0)
            setTextColor(Color.WHITE)
        }
        heading.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        val more = TextView(this).apply {
            text = if (showAll) "الرئيسية  ‹" else "عرض الكل  ‹"
            textSize = 13f
            setTextColor(0xffa9c3e8.toInt())
            gravity = Gravity.CENTER
            isFocusable = true
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener { showHome(!showAll) }
            focusEffect(this)
        }
        heading.addView(more)
        page.addView(heading)
    }

    private fun fillShelf(showAll: Boolean, compact: Boolean) {
        shelf.removeAllViews()
        val favoriteSet = prefs.getStringSet("favorites", emptySet()) ?: emptySet()
        val favorites = apps.filter { favoriteSet.contains(it.packageName) }
        val items = if (showAll) apps else (favorites.ifEmpty { apps.filter { suggested(it.packageName) }.take(8) })
        val width = if (compact) 142 else 166
        val height = if (compact) 132 else 164
        items.forEach { app ->
            val tile = appCard(app, compact)
            shelf.addView(tile, LinearLayout.LayoutParams(dp(width), dp(height)).apply {
                rightMargin = dp(16)
                leftMargin = dp(2)
            })
        }
        if (items.isEmpty()) {
            shelf.addView(TextView(this).apply {
                text = "لا توجد تطبيقات"
                textSize = 15f
                setTextColor(0xffaab7ce.toInt())
            })
        }
    }

    private fun appCard(app: ApplicationInfo, compact: Boolean): View {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            isClickable = true
            background = rounded(0xdd17243a.toInt(), 0x445e7599, 22)
            setPadding(dp(10), dp(10), dp(10), dp(8))
            setOnFocusChangeListener { v, focused ->
                v.animate().scaleX(if (focused) 1.12f else 1f).scaleY(if (focused) 1.12f else 1f)
                    .translationY(if (focused) -dp(5).toFloat() else 0f)
                    .setDuration(170).start()
                v.background = rounded(if (focused) 0xff263e63.toInt() else 0xdd17243a.toInt(),
                    if (focused) 0xffdce9ff.toInt() else 0x445e7599, 22)
                if (focused) {
                    selected = app
                    backdrop.invalidate()
                    updateFeatureName(app)
                }
            }
            setOnClickListener { launch(app) }
            setOnLongClickListener {
                toggleFavorite(app)
                Toast.makeText(this@MainActivity, "تم تحديث المفضلة", Toast.LENGTH_SHORT).show()
                showHome(allApps)
                true
            }
        }
        val icon = ImageView(this).apply {
            setImageDrawable(packageManager.getApplicationIcon(app))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        tile.addView(icon, LinearLayout.LayoutParams(dp(if (compact) 62 else 76), dp(if (compact) 62 else 76)))
        val label = TextView(this).apply {
            text = packageManager.getApplicationLabel(app).toString()
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(9), 0, 0)
        }
        tile.addView(label, LinearLayout.LayoutParams(-1, -2))
        return tile
    }

    private fun updateFeatureName(app: ApplicationInfo) {
        // The selected app drives the ambient backdrop and the large feature artwork.
        backdrop.setAccent(app.packageName.hashCode())
    }

    private fun buildFooter() {
        val footer = TextView(this).apply {
            text = "▲  تنقّل بالريموت     •     OK فتح التطبيق     •     ضغط مطوّل للمفضلة"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(0xff71819d.toInt())
            setPadding(0, dp(6), 0, 0)
        }
        page.addView(footer, LinearLayout.LayoutParams(-1, dp(26)))
    }

    private fun focusEffect(v: View) {
        v.setOnFocusChangeListener { view, focused ->
            view.animate().scaleX(if (focused) 1.06f else 1f).scaleY(if (focused) 1.06f else 1f)
                .setDuration(140).start()
            view.alpha = if (focused) 1f else .82f
        }
    }

    private fun rounded(color: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun settings() {
        val choices = arrayOf("خلفية ليلية", "خلفية زرقاء", "خلفية بنفسجية", "تلقائي")
        AlertDialog.Builder(this).setTitle("إعدادات FATEH TV").setItems(choices) { _, which ->
            prefs.edit().putInt("theme", which).apply()
            backdrop.invalidate()
        }.setNegativeButton("إغلاق", null).show()
    }

    private fun toggleFavorite(app: ApplicationInfo) {
        val set = (prefs.getStringSet("favorites", emptySet()) ?: emptySet()).toMutableSet()
        if (!set.add(app.packageName)) set.remove(app.packageName)
        prefs.edit().putStringSet("favorites", set).apply()
    }

    private fun launch(app: ApplicationInfo) {
        packageManager.getLaunchIntentForPackage(app.packageName)?.let {
            try { startActivity(it) } catch (_: Exception) {
                Toast.makeText(this, "تعذر فتح التطبيق", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadApps(): List<ApplicationInfo> = packageManager.getInstalledApplications(0)
        .filter { it.packageName != packageName && packageManager.getLaunchIntentForPackage(it.packageName) != null }
        .sortedBy { packageManager.getApplicationLabel(it).toString().lowercase(Locale.getDefault()) }

    private fun suggested(p: String) = p.contains("youtube") || p.contains("netflix") ||
        p.contains("iptv") || p.contains("prince") || p.contains("drive_hunter")

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN && !allApps) { showHome(true); return true }
        if (keyCode == KeyEvent.KEYCODE_BACK && allApps) { showHome(false); return true }
        if (keyCode == KeyEvent.KEYCODE_MENU) { settings(); return true }
        return super.onKeyDown(keyCode, event)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    inner class AtmosphereView : View(this@MainActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var accent = 0
        fun setAccent(value: Int) { accent = value; invalidate() }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val mode = prefs.getInt("theme", 0)
            val base = when (mode) {
                1 -> 0xff071a32.toInt()
                2 -> 0xff140d27.toInt()
                3 -> if (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) in 7..17) 0xff10213a.toInt() else 0xff050914.toInt()
                else -> 0xff050914.toInt()
            }
            canvas.drawColor(base)
            val hue = (accent ushr 1) and 0x003f3f3f
            val color = when (mode) {
                1 -> 0x334e8fce
                2 -> 0x335c439c
                else -> 0x333f6fa8
            }
            paint.shader = RadialGradient(width * .76f, height * .30f, width * .78f,
                intArrayOf(color, Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            paint.shader = null
            paint.color = 0x12ffffff
            canvas.drawCircle(width * .86f, height * .14f, width * .24f, paint)
            paint.color = 0x0affffff
            canvas.drawCircle(width * .1f, height * .92f, width * .30f, paint)
        }
    }
}
