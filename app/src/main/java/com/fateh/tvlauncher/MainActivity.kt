package com.fateh.tvlauncher

import android.app.Activity
import android.app.AlertDialog
import android.content.pm.ApplicationInfo
import android.content.SharedPreferences
import android.graphics.*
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
    private lateinit var clock: TextView
    private lateinit var date: TextView
    private lateinit var content: LinearLayout
    private lateinit var favoritesRow: LinearLayout
    private lateinit var appsGrid: GridLayout
    private var showingHome = false
    private var showingAll = false
    private var apps: List<ApplicationInfo> = emptyList()
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            val now = Date()
            if (::clock.isInitialized) {
                clock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
                date.text = SimpleDateFormat("EEEE، d MMMM", Locale("ar")).format(now)
            }
            if (::homeClock.isInitialized && showingHome) {
                homeClock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
            }
            handler.postDelayed(this, 1000)
        }
    }
    private lateinit var homeClock: TextView
    private lateinit var starField: StarFieldView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        prefs = getSharedPreferences("fateh_launcher", MODE_PRIVATE)
        apps = loadApps()
        buildBase()
        showStandby()
        handler.post(tick)
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    private fun buildBase() {
        root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            isFocusableInTouchMode = true
        }
        setContentView(root)
        starField = StarFieldView(this)
        root.addView(starField, FrameLayout.LayoutParams(-1, -1))
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(42), dp(22), dp(42), dp(24))
        }
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
    }

    private fun showStandby() {
        showingHome = false
        showingAll = false
        root.removeView(content)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        content.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))
        clock = TextView(this).apply {
            textSize = 42f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            letterSpacing = .04f
        }
        date = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.rgb(155, 165, 185))
            gravity = Gravity.CENTER
        }
        content.addView(clock)
        content.addView(date)
        val hint = TextView(this).apply {
            text = "✦"
            textSize = 12f
            setTextColor(Color.rgb(130, 150, 190))
            gravity = Gravity.CENTER
            setPadding(0, dp(22), 0, 0)
        }
        content.addView(hint)
        content.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))
        content.alpha = 1f
        root.requestFocus()
    }

    private fun showHome(all: Boolean = false) {
        showingHome = true
        showingAll = all
        root.removeView(content)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(44), dp(22), dp(44), dp(22))
        }
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val settings = makeTextButton("⚙  الإعدادات", 17)
        settings.setOnClickListener { showSettings() }
        top.addView(settings, LinearLayout.LayoutParams(0, dp(48), 1f))
        val brand = TextView(this).apply {
            text = "FATEH TV"
            textSize = 15f
            letterSpacing = .18f
            setTextColor(Color.rgb(175, 195, 235))
            gravity = Gravity.CENTER
        }
        top.addView(brand, LinearLayout.LayoutParams(0, dp(48), 1f))
        homeClock = TextView(this).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            textSize = 25f
            setTextColor(Color.WHITE)
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
        }
        top.addView(homeClock, LinearLayout.LayoutParams(0, dp(48), 1f))
        content.addView(top)

        val heading = TextView(this).apply {
            text = if (all) "كل التطبيقات" else "المفضلة"
            textSize = 27f
            setTextColor(Color.WHITE)
            setPadding(0, dp(22), 0, dp(14))
        }
        content.addView(heading)

        favoritesRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        content.addView(favoritesRow, LinearLayout.LayoutParams(-1, dp(126)))
        val allButton = makeTextButton(if (all) "↑  رجوع للمفضلة" else "⌄  كل التطبيقات", 17)
        allButton.setOnClickListener { showHome(!all) }
        allButton.setOnKeyListener { _, key, event ->
            if (event.action == KeyEvent.ACTION_DOWN && key == KeyEvent.KEYCODE_DPAD_DOWN && !all) {
                showHome(true)
                true
            } else false
        }
        allButton.setPadding(dp(18), 0, dp(18), 0)
        content.addView(allButton, LinearLayout.LayoutParams(-2, dp(52)))

        appsGrid = GridLayout(this).apply {
            columnCount = 6
            rowCount = GridLayout.UNDEFINED
            useDefaultMargins = true
            visibility = if (all) View.VISIBLE else View.GONE
        }
        val scroll = ScrollView(this).apply {
            isFocusable = false
            addView(appsGrid)
        }
        content.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        renderApps(all)
        applyEntryAnimation(content)
        if (all) appsGrid.getChildAt(0)?.requestFocus() else favoritesRow.getChildAt(0)?.requestFocus()
    }

    private fun renderApps(all: Boolean) {
        favoritesRow.removeAllViews()
        appsGrid.removeAllViews()
        val favSet = prefs.getStringSet("favorites", setOf()) ?: setOf()
        val favs = apps.filter { favSet.contains(it.packageName) }.ifEmpty {
            apps.filter { isSuggested(it.packageName) }.take(6)
        }
        favs.take(6).forEach {
            favoritesRow.addView(appTile(it), LinearLayout.LayoutParams(dp(112), dp(116)))
        }
        if (favoritesRow.childCount == 0) {
            val empty = TextView(this).apply {
                text = "اضغط مطولاً على تطبيق لإضافته للمفضلة"
                setTextColor(Color.LTGRAY)
                textSize = 16f
            }
            favoritesRow.addView(empty)
        }
        apps.forEach { info ->
            val tile = appTile(info)
            val lp = GridLayout.LayoutParams().apply {
                width = dp(142)
                height = dp(122)
                setMargins(dp(5), dp(5), dp(5), dp(5))
            }
            appsGrid.addView(tile, lp)
        }
    }

    private fun appTile(info: ApplicationInfo): View {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            isClickable = true
            setPadding(dp(8), dp(7), dp(8), dp(7))
            background = rounded(Color.argb(135, 24, 35, 57), dp(18))
            setOnFocusChangeListener { v, has ->
                v.animate().scaleX(if (has) 1.08f else 1f).scaleY(if (has) 1.08f else 1f)
                    .setDuration(150).start()
                v.alpha = if (has) 1f else .82f
            }
            setOnClickListener { launch(info) }
            setOnLongClickListener {
                toggleFavorite(info)
                val isFav = (prefs.getStringSet("favorites", setOf()) ?: setOf()).contains(info.packageName)
                Toast.makeText(this@MainActivity, if (isFav) "أضيف للمفضلة" else "حذف من المفضلة", Toast.LENGTH_SHORT).show()
                showHome(showingAll)
                true
            }
        }
        val icon = ImageView(this).apply {
            setImageDrawable(packageManager.getApplicationIcon(info))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        tile.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
        val label = TextView(this).apply {
            text = packageManager.getApplicationLabel(info).toString()
            textSize = 13f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(8), 0, 0)
        }
        tile.addView(label, LinearLayout.LayoutParams(-1, -2))
        return tile
    }

    private fun launch(info: ApplicationInfo) {
        val intent = packageManager.getLaunchIntentForPackage(info.packageName)
        if (intent != null) try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "تعذر فتح التطبيق", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggleFavorite(info: ApplicationInfo) {
        val set = (prefs.getStringSet("favorites", setOf()) ?: setOf()).toMutableSet()
        if (!set.add(info.packageName)) set.remove(info.packageName)
        prefs.edit().putStringSet("favorites", set).apply()
    }

    private fun showSettings() {
        val options = arrayOf(
            "الخلفية: نجوم وسماء", "الخلفية: مجرة", "الخلفية: أزرق ليلي",
            "الخلفية: تلقائية حسب الوقت", "الأنيميشن: تكبير ناعم", "الأنيميشن: تلاشي", "الأنيميشن: انزلاق"
        )
        AlertDialog.Builder(this).setTitle("إعدادات FATEH TV")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> prefs.edit().putString("wallpaper", "stars").apply()
                    1 -> prefs.edit().putString("wallpaper", "galaxy").apply()
                    2 -> prefs.edit().putString("wallpaper", "blue").apply()
                    3 -> prefs.edit().putString("wallpaper", "auto").apply()
                    4 -> prefs.edit().putString("animation", "zoom").apply()
                    5 -> prefs.edit().putString("animation", "fade").apply()
                    6 -> prefs.edit().putString("animation", "slide").apply()
                }
                starField.invalidate()
                Toast.makeText(this, "تم حفظ الاختيار", Toast.LENGTH_SHORT).show()
            }.setNegativeButton("إغلاق", null).show()
    }

    private fun applyEntryAnimation(view: View) {
        when (prefs.getString("animation", "zoom")) {
            "fade" -> {
                view.alpha = 0f
                view.animate().alpha(1f).setDuration(450).start()
            }
            "slide" -> {
                view.translationY = dp(45).toFloat()
                view.alpha = 0f
                view.animate().translationY(0f).alpha(1f).setDuration(420).start()
            }
            else -> {
                view.scaleX = .94f
                view.scaleY = .94f
                view.alpha = 0f
                view.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(420).start()
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (!showingHome) {
            showHome(false)
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN && !showingAll) {
            showHome(true)
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_BACK && showingAll) {
            showHome(false)
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            showSettings()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun loadApps(): List<ApplicationInfo> {
        return packageManager.getInstalledApplications(0)
            .filter { packageManager.getLaunchIntentForPackage(it.packageName) != null }
            .filter { it.packageName != packageName }
            .sortedBy { packageManager.getApplicationLabel(it).toString().lowercase(Locale.getDefault()) }
    }

    private fun isSuggested(pkg: String) = pkg.contains("youtube") || pkg.contains("netflix") ||
            pkg.contains("iptv") || pkg.contains("prince") || pkg.contains("drive_hunter")

    private fun makeTextButton(text: String, size: Int) = TextView(this).apply {
        this.text = text
        textSize = size.toFloat()
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        isFocusable = true
        isClickable = true
        background = rounded(Color.argb(110, 35, 48, 75), dp(14))
        setOnFocusChangeListener { v, f -> v.alpha = if (f) 1f else .75f }
    }

    private fun rounded(color: Int, radius: Int) = android.graphics.drawable.GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
        setStroke(dp(1), Color.argb(45, 210, 225, 255))
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    inner class StarFieldView(context: android.content.Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stars = List(150) {
            Triple(
                Random(it).nextFloat(),
                Random(it + 90).nextFloat(),
                Random(it + 10).nextFloat() * 2.2f + .5f
            )
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val mode = prefs.getString("wallpaper", "auto")
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            val autoColor = if (hour in 6..17) Color.rgb(10, 29, 55) else Color.rgb(2, 5, 17)
            val base = when (mode) {
                "blue" -> Color.rgb(7, 22, 48)
                "galaxy" -> Color.rgb(22, 9, 43)
                "stars" -> Color.rgb(2, 5, 17)
                else -> autoColor
            }
            canvas.drawColor(base)
            if (mode == "galaxy") {
                paint.shader = RadialGradient(
                    width * .72f, height * .38f, width * .7f,
                    intArrayOf(Color.argb(100, 85, 55, 160), Color.TRANSPARENT),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                paint.shader = null
            }
            val phase = android.os.SystemClock.uptimeMillis() / 520.0
            stars.forEachIndexed { i, star ->
                val wave = (kotlin.math.sin(phase + i * 1.73) + 1.0) / 2.0
                paint.color = if (i % 13 == 0) Color.rgb(180, 205, 255) else Color.WHITE
                paint.alpha = (35 + wave * 175).toInt()
                val pulse = if (i % 9 == 0) 1.0 + wave * 0.65 else 1.0
                canvas.drawCircle(
                    star.first * width, star.second * height,
                    (star.third * pulse).toFloat(), paint
                )
            }
            postInvalidateDelayed(110)
        }
    }
}