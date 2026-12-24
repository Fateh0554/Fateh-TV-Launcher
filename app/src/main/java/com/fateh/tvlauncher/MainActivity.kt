package com.fateh.tvlauncher

import android.app.Activity
import android.app.AlertDialog
import android.content.pm.ApplicationInfo
import android.content.SharedPreferences
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.*
import java.util.Date
import java.util.Locale
import java.text.SimpleDateFormat
import kotlin.random.Random

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private lateinit var root: FrameLayout
    private lateinit var content: LinearLayout
    private lateinit var favoritesRow: LinearLayout
    private lateinit var appsGrid: GridLayout
    private lateinit var homeClock: TextView
    private lateinit var starField: StarFieldView
    private var showingHome = false
    private var showingAll = false
    private var apps: List<ApplicationInfo> = emptyList()
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (::homeClock.isInitialized && showingHome)
                homeClock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        prefs = getSharedPreferences("fateh_launcher", MODE_PRIVATE)
        apps = loadApps()
        root = FrameLayout(this).apply { isFocusableInTouchMode = true }
        starField = StarFieldView(this)
        root.addView(starField, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        showStandby()
        handler.post(tick)
    }

    override fun onDestroy() { handler.removeCallbacks(tick); super.onDestroy() }

    private fun showStandby() {
        showingHome = false; showingAll = false
        root.removeView(contentOrNull())
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val time = TextView(this).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            textSize = 58f; typeface = Typeface.create("sans-serif-thin", 0)
            letterSpacing = .08f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        }
        val date = TextView(this).apply {
            text = SimpleDateFormat("EEEE، d MMMM", Locale("ar")).format(Date())
            textSize = 16f; gravity = Gravity.CENTER; setTextColor(0xff9eacc8.toInt())
        }
        panel.addView(time); panel.addView(date)
        val hint = TextView(this).apply {
            text = "F A T E H   T V     •     اضغط أي زر للبدء"
            textSize = 12f; letterSpacing = .08f; gravity = Gravity.CENTER
            setTextColor(0xff8da8d8.toInt()); setPadding(0, dp(34), 0, 0)
        }
        panel.addView(hint)
        content = panel
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        root.requestFocus()
    }

    private fun contentOrNull(): View? = if (::content.isInitialized) content else null

    private fun showHome(all: Boolean = false) {
        showingHome = true; showingAll = all
        contentOrNull()?.let { root.removeView(it) }
        val compact = resources.configuration.screenHeightDp <= 500
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            setPadding(dp(54), dp(if (compact) 12 else 20), dp(54), dp(if (compact) 8 else 16))
        }
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        buildHeader()
        val title = TextView(this).apply {
            text = if (all) "التطبيقات" else "تطبيقاتك المفضلة"
            textSize = if (compact) 21f else 24f
            typeface = Typeface.create("sans-serif-medium", 0)
            setTextColor(Color.WHITE); setPadding(0, dp(if (compact) 22 else 34), 0, dp(if (compact) 10 else 16))
        }
        content.addView(title)
        favoritesRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            clipChildren = false; clipToPadding = false
        }
        val favScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipChildren = false; clipToPadding = false
            addView(favoritesRow)
        }
        content.addView(favScroll, LinearLayout.LayoutParams(-1, dp(if (compact) 158 else 190)))
        val actions = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; orientation = LinearLayout.HORIZONTAL }
        val allButton = actionButton(if (all) "⌂  الرئيسية" else "⌄  عرض كل التطبيقات")
        allButton.setOnClickListener { showHome(!all) }
        actions.addView(allButton, LinearLayout.LayoutParams(-2, dp(44)))
        val hint = TextView(this).apply {
            text = "  اضغط مطولاً على التطبيق لإضافته أو إزالته من المفضلة"
            textSize = 12f; setTextColor(0xff91a0bd.toInt())
        }
        actions.addView(hint)
        content.addView(actions, LinearLayout.LayoutParams(-1, dp(if (compact) 42 else 50)))
        appsGrid = GridLayout(this).apply {
            columnCount = 6; visibility = if (all) View.VISIBLE else View.GONE
        }
        val gridScroll = ScrollView(this).apply { isFocusable = false; addView(appsGrid) }
        content.addView(gridScroll, LinearLayout.LayoutParams(-1, 0, 1f))
        renderApps(all)
        animateIn(content)
        if (all) appsGrid.getChildAt(0)?.requestFocus() else favoritesRow.getChildAt(0)?.requestFocus()
    }

    private fun buildHeader() {
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val logo = TextView(this).apply {
            text = "✦  FATEH TV"; textSize = 19f; letterSpacing = .08f
            typeface = Typeface.create("sans-serif-medium", 0); setTextColor(Color.WHITE)
        }
        bar.addView(logo, LinearLayout.LayoutParams(0, dp(52), 1.4f))
        val status = TextView(this).apply {
            text = "الرئيسية     •     الأفلام والتطبيقات"
            textSize = 13f; gravity = Gravity.CENTER; setTextColor(0xffaab8d2.toInt())
        }
        bar.addView(status, LinearLayout.LayoutParams(0, dp(52), 2f))
        val settings = actionButton("⚙")
        settings.setOnClickListener { showSettings() }
        bar.addView(settings, LinearLayout.LayoutParams(dp(52), dp(48)))
        homeClock = TextView(this).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            textSize = 22f; gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            setTextColor(Color.WHITE); setPadding(dp(22), 0, 0, 0)
        }
        bar.addView(homeClock, LinearLayout.LayoutParams(dp(100), dp(48)))
        content.addView(bar)
    }

    private fun buildHero() {
        val hero = FrameLayout(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xff263d68.toInt(), 0xff111d38.toInt(), 0xff101326.toInt())).apply { cornerRadius = dp(26).toFloat() }
            setPadding(dp(30), dp(20), dp(30), dp(20))
        }
        val textColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL }
        val eyebrow = TextView(this).apply {
            text = "مساحتك الترفيهية"; textSize = 13f; setTextColor(0xffb9c9ee.toInt())
        }
        val headline = TextView(this).apply {
            text = "كل ما تحب… في مكان واحد"; textSize = 29f
            typeface = Typeface.create("sans-serif-medium", 0); setTextColor(Color.WHITE)
            setPadding(0, dp(7), 0, dp(5))
        }
        val sub = TextView(this).apply {
            text = "اختر تطبيقاً للانطلاق واستمتع بتجربة مشاهدة أجمل"
            textSize = 14f; setTextColor(0xffc1cbe0.toInt())
        }
        textColumn.addView(eyebrow); textColumn.addView(headline); textColumn.addView(sub)
        hero.addView(textColumn, FrameLayout.LayoutParams(-1, -1))
        val compact = resources.configuration.screenHeightDp <= 500
        val lp = LinearLayout.LayoutParams(-1, dp(if (compact) 124 else 154))
        lp.setMargins(0, dp(if (compact) 10 else 16), 0, dp(3))
        content.addView(hero, lp)
    }

    private fun renderApps(all: Boolean) {
        favoritesRow.removeAllViews(); appsGrid.removeAllViews()
        val saved = prefs.getStringSet("favorites", emptySet()) ?: emptySet()
        val favs = apps.filter { saved.contains(it.packageName) }.ifEmpty {
            apps.filter { isSuggested(it.packageName) }.take(6)
        }
        val compact = resources.configuration.screenHeightDp <= 500
        favs.take(8).forEach { favoritesRow.addView(appTile(it, true), LinearLayout.LayoutParams(dp(if (compact) 148 else 172), dp(if (compact) 148 else 176))) }
        if (favoritesRow.childCount == 0) {
            favoritesRow.addView(TextView(this).apply {
                text = "لا توجد مفضلة بعد — افتح كل التطبيقات واضغط مطولاً على أي تطبيق"
                textSize = 14f; setTextColor(0xffb5c2d9.toInt()); gravity = Gravity.CENTER_VERTICAL
            })
        }
        apps.forEach { info ->
            val tile = appTile(info, false)
            val lp = GridLayout.LayoutParams().apply {
                width = dp(150); height = dp(142); setMargins(dp(7), dp(7), dp(7), dp(7))
            }
            appsGrid.addView(tile, lp)
        }
    }

    private fun appTile(info: ApplicationInfo, favorite: Boolean): View {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            isFocusable = true; isClickable = true
            setPadding(dp(if (favorite) 14 else 10), dp(if (favorite) 12 else 8), dp(if (favorite) 14 else 10), dp(8))
            background = tileBackground(false)
            setOnFocusChangeListener { v, focused ->
                v.animate().scaleX(if (focused) 1.10f else 1f).scaleY(if (focused) 1.10f else 1f)
                    .alpha(if (focused) 1f else .88f).setDuration(180).start()
                v.background = tileBackground(focused)
            }
            setOnClickListener { launch(info) }
            setOnLongClickListener {
                toggleFavorite(info)
                Toast.makeText(this@MainActivity,
                    if ((prefs.getStringSet("favorites", emptySet()) ?: emptySet()).contains(info.packageName)) "أضيف للمفضلة" else "حذف من المفضلة",
                    Toast.LENGTH_SHORT).show()
                showHome(showingAll); true
            }
        }
        val icon = ImageView(this).apply {
            setImageDrawable(packageManager.getApplicationIcon(info))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val compact = resources.configuration.screenHeightDp <= 500
        val iconSize = if (favorite) { if (compact) 82 else 96 } else 62
        tile.addView(icon, LinearLayout.LayoutParams(dp(iconSize), dp(iconSize)))
        val label = TextView(this).apply {
            text = packageManager.getApplicationLabel(info).toString()
            textSize = 13f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(if (favorite) 10 else if (compact) 6 else 10), 0, 0)
        }
        tile.addView(label, LinearLayout.LayoutParams(-1, -2))
        return tile
    }

    private fun tileBackground(focused: Boolean) = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        if (focused) intArrayOf(0xff526f9f.toInt(), 0xff263d68.toInt())
        else intArrayOf(0xdd1b2944.toInt(), 0xdd111b30.toInt())
    ).apply {
        cornerRadius = dp(20).toFloat()
        setStroke(dp(if (focused) 2 else 1), if (focused) 0xffd8e5ff.toInt() else 0x445c78a8)
    }

    private fun launch(info: ApplicationInfo) {
        packageManager.getLaunchIntentForPackage(info.packageName)?.let {
            try { startActivity(it) } catch (_: Exception) {
                Toast.makeText(this, "تعذر فتح التطبيق", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun toggleFavorite(info: ApplicationInfo) {
        val set = (prefs.getStringSet("favorites", emptySet()) ?: emptySet()).toMutableSet()
        if (!set.add(info.packageName)) set.remove(info.packageName)
        prefs.edit().putStringSet("favorites", set).apply()
    }

    private fun showSettings() {
        val items = arrayOf("الخلفية: نجوم وسماء", "الخلفية: مجرة بنفسجية", "الخلفية: أزرق ليلي",
            "الخلفية: تلقائية حسب الوقت", "الحركة: تكبير ناعم", "الحركة: تلاشي", "الحركة: انزلاق")
        AlertDialog.Builder(this).setTitle("تخصيص FATEH TV").setItems(items) { _, i ->
            when (i) {
                0 -> prefs.edit().putString("wallpaper", "stars").apply()
                1 -> prefs.edit().putString("wallpaper", "galaxy").apply()
                2 -> prefs.edit().putString("wallpaper", "blue").apply()
                3 -> prefs.edit().putString("wallpaper", "auto").apply()
                4 -> prefs.edit().putString("animation", "zoom").apply()
                5 -> prefs.edit().putString("animation", "fade").apply()
                6 -> prefs.edit().putString("animation", "slide").apply()
            }
            starField.invalidate()
        }.setNegativeButton("إغلاق", null).show()
    }

    private fun animateIn(v: View) {
        v.alpha = 0f; v.translationY = dp(18).toFloat()
        v.animate().alpha(1f).translationY(0f).setDuration(420).start()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (!showingHome) { showHome(false); return true }
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN && !showingAll) { showHome(true); return true }
        if (keyCode == KeyEvent.KEYCODE_BACK && showingAll) { showHome(false); return true }
        if (keyCode == KeyEvent.KEYCODE_MENU) { showSettings(); return true }
        return super.onKeyDown(keyCode, event)
    }

    private fun loadApps(): List<ApplicationInfo> = packageManager.getInstalledApplications(0)
        .filter { packageManager.getLaunchIntentForPackage(it.packageName) != null }
        .filter { it.packageName != packageName }
        .sortedBy { packageManager.getApplicationLabel(it).toString().lowercase(Locale.getDefault()) }

    private fun isSuggested(p: String) = p.contains("youtube") || p.contains("netflix") ||
        p.contains("iptv") || p.contains("prince") || p.contains("drive_hunter")

    private fun actionButton(label: String) = TextView(this).apply {
        text = label; textSize = 15f; gravity = Gravity.CENTER
        setTextColor(Color.WHITE); isFocusable = true; isClickable = true
        background = GradientDrawable().apply {
            setColor(0x333c4b67); cornerRadius = dp(18).toFloat()
            setStroke(dp(1), 0x557d9acb)
        }
        setOnFocusChangeListener { v, f ->
            v.animate().scaleX(if (f) 1.06f else 1f).scaleY(if (f) 1.06f else 1f).setDuration(140).start()
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    inner class StarFieldView(context: android.content.Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stars = List(130) { Triple(Random(it).nextFloat(), Random(it + 90).nextFloat(), Random(it + 10).nextFloat() * 1.8f + .4f) }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val mode = prefs.getString("wallpaper", "auto")
            val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            val base = when (mode) {
                "blue" -> 0xff071630.toInt()
                "galaxy" -> 0xff120b27.toInt()
                "stars" -> 0xff050914.toInt()
                else -> if (h in 6..17) 0xff0d1e39.toInt() else 0xff030713.toInt()
            }
            canvas.drawColor(base)
            paint.shader = RadialGradient(width * .72f, height * .35f, width * .72f,
                intArrayOf(if (mode == "galaxy") 0x664e3c91 else 0x443b6095, Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint); paint.shader = null
            val phase = android.os.SystemClock.uptimeMillis() / 650.0
            stars.forEachIndexed { i, s ->
                val glow = (kotlin.math.sin(phase + i * 1.7) + 1) / 2
                paint.color = if (i % 12 == 0) 0xffc8dcff.toInt() else Color.WHITE
                paint.alpha = (30 + glow * 130).toInt()
                canvas.drawCircle(s.first * width, s.second * height, s.third * (1 + glow * .5).toFloat(), paint)
            }
            postInvalidateDelayed(150)
        }
    }
}