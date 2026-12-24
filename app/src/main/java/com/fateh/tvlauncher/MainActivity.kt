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
import kotlin.math.*

class MainActivity : Activity() {
    private lateinit var root: FrameLayout
    private lateinit var page: LinearLayout
    private lateinit var shelf: LinearLayout
    private lateinit var backdrop: CinemaBackdrop
    private lateinit var heroTitle: TextView
    private lateinit var heroIcon: ImageView
    private lateinit var heroCaption: TextView
    private lateinit var clock: TextView
    private var apps: List<ApplicationInfo> = emptyList()
    private var selected: ApplicationInfo? = null
    private var allApps = false
    private var standby = false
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
        window.decorView.systemUiVisibility = 5894 or 1024 or 512 or 4096
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        apps = loadApps()
        selected = apps.firstOrNull { suggested(it.packageName) } ?: apps.firstOrNull()
        root = FrameLayout(this)
        backdrop = CinemaBackdrop()
        root.addView(backdrop, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        showHome(false)
        handler.post(clockTick)
    }

    override fun onDestroy() { handler.removeCallbacks(clockTick); super.onDestroy() }

    private fun showHome(showAll: Boolean) {
        standby = false
        allApps = showAll
        if (::page.isInitialized) root.removeView(page)
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            setPadding(dp(64), dp(22), dp(64), dp(12))
        }
        root.addView(page, FrameLayout.LayoutParams(-1, -1))
        buildTopBar()
        if (!showAll) buildHero()
        buildSectionTitle(showAll)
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
            setPadding(dp(5), dp(12), dp(18), dp(14))
        }
        scroller.addView(shelf)
        page.addView(scroller, LinearLayout.LayoutParams(-1, dp(190)))
        fillShelf(showAll)
        buildFooter()
        page.alpha = 0f
        page.translationY = dp(14).toFloat()
        page.animate().alpha(1f).translationY(0f).setDuration(360).start()
        if (shelf.childCount > 0) shelf.getChildAt(0).requestFocus()
    }

    private fun buildTopBar() {
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val brand = TextView(this).apply {
            text = "✦  FATEH"
            textSize = 23f
            letterSpacing = .16f
            typeface = Typeface.create("sans-serif-medium", 0)
            setTextColor(Color.WHITE)
        }
        bar.addView(brand, LinearLayout.LayoutParams(0, dp(52), 1.1f))
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        tabs.addView(navTab("الرئيسية", !allApps) { showHome(false) })
        tabs.addView(navTab("التطبيقات", allApps) { showHome(true) })
        bar.addView(tabs, LinearLayout.LayoutParams(0, dp(52), 2f))
        val settings = TextView(this).apply {
            text = "⚙"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(0xffedf4ff.toInt())
            background = pill(0x332c456a, 0x557d9bc5, 22)
            isFocusable = true
            setOnClickListener { settings() }
            focusEffect(this)
        }
        bar.addView(settings, LinearLayout.LayoutParams(dp(54), dp(46)))
        clock = TextView(this).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            textSize = 26f
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            typeface = Typeface.create("sans-serif-light", 0)
            setTextColor(Color.WHITE)
            setPadding(dp(22), 0, 0, 0)
        }
        bar.addView(clock, LinearLayout.LayoutParams(dp(102), dp(48)))
        page.addView(bar)
    }

    private fun navTab(label: String, active: Boolean, action: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 15f
        gravity = Gravity.CENTER
        setTextColor(if (active) Color.WHITE else 0xffa8b7ce.toInt())
        setPadding(dp(20), 0, dp(20), 0)
        isFocusable = true
        setOnClickListener { action() }
        focusEffect(this)
    }

    private fun buildHero() {
        val app = selected
        val hero = FrameLayout(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xff234d78.toInt(), 0xff142b4b.toInt(), 0xff0a1427.toInt())).apply { cornerRadius = dp(30).toFloat() }
            clipToOutline = true
        }
        val art = HeroArtwork()
        hero.addView(art, FrameLayout.LayoutParams(-1, -1))
        val shade = View(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xf0061429.toInt(), 0xd9061429.toInt(), 0x00102040)).apply { cornerRadius = dp(30).toFloat() }
        }
        hero.addView(shade, FrameLayout.LayoutParams(-1, -1))
        val copy = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(42), dp(18), 0, dp(18))
        }
        val eyebrow = TextView(this).apply {
            text = "مساحتك الترفيهية"
            textSize = 14f
            letterSpacing = .12f
            setTextColor(0xffa9c9ee.toInt())
        }
        heroTitle = TextView(this).apply {
            text = app?.let { packageManager.getApplicationLabel(it).toString() } ?: "FATEH TV"
            textSize = 40f
            typeface = Typeface.create("sans-serif-medium", 0)
            setTextColor(Color.WHITE)
            setPadding(0, dp(7), 0, dp(5))
            maxLines = 1
        }
        heroCaption = TextView(this).apply {
            text = "كل ما تحب مشاهدته، في مكان واحد"
            textSize = 16f
            setTextColor(0xffc5d5e9.toInt())
        }
        val open = TextView(this).apply {
            text = "▶    فتح التطبيق"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = pill(0xff2877c9.toInt(), 0xff80baff.toInt(), 30)
            isFocusable = true
            setPadding(dp(22), dp(12), dp(22), dp(12))
            setOnClickListener { selected?.let { launch(it) } }
            focusEffect(this)
        }
        copy.addView(eyebrow)
        copy.addView(heroTitle)
        copy.addView(heroCaption)
        copy.addView(open, LinearLayout.LayoutParams(-2, dp(46)).apply { topMargin = dp(20) })
        hero.addView(copy, FrameLayout.LayoutParams(dp(560), -1, Gravity.LEFT))
        heroIcon = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = pill(0x55334e72, 0x668cb4df, 30)
            elevation = dp(18).toFloat()
            if (app != null) setImageDrawable(packageManager.getApplicationIcon(app))
        }
        hero.addView(heroIcon, FrameLayout.LayoutParams(dp(142), dp(142), Gravity.RIGHT or Gravity.CENTER_VERTICAL).apply { rightMargin = dp(100) })
        val lp = LinearLayout.LayoutParams(-1, dp(244))
        lp.setMargins(0, dp(20), 0, dp(5))
        page.addView(hero, lp)
    }

    private fun buildSectionTitle(showAll: Boolean) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(13), 0, dp(3))
        }
        val title = TextView(this).apply {
            text = if (showAll) "جميع التطبيقات" else "تطبيقاتك المفضلة"
            textSize = 22f
            typeface = Typeface.create("sans-serif-medium", 0)
            setTextColor(Color.WHITE)
        }
        row.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        val hint = TextView(this).apply {
            text = if (showAll) "اضغط مطولاً لإضافة المفضلة" else "عرض الكل  ‹"
            textSize = 13f
            setTextColor(0xffa9c7e8.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(8), dp(12), dp(8))
            isFocusable = !showAll
            if (!showAll) setOnClickListener { showHome(true) }
            if (!showAll) focusEffect(this)
        }
        row.addView(hint)
        page.addView(row)
    }

    private fun fillShelf(showAll: Boolean) {
        shelf.removeAllViews()
        val favs = prefs.getStringSet("favorites", emptySet()) ?: emptySet()
        val items = if (showAll) apps else apps.filter { favs.contains(it.packageName) }.ifEmpty {
            apps.filter { suggested(it.packageName) }.take(8).ifEmpty { apps.take(8) }
        }
        items.forEach { app ->
            val tile = appCard(app)
            shelf.addView(tile, LinearLayout.LayoutParams(dp(174), dp(158)).apply {
                rightMargin = dp(19)
                leftMargin = dp(2)
            })
        }
        if (items.isEmpty()) shelf.addView(TextView(this).apply {
            text = "لم يتم العثور على تطبيقات قابلة للتشغيل"
            textSize = 16f
            setTextColor(0xffaabbd2.toInt())
        })
    }

    private fun appCard(app: ApplicationInfo): View {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            isClickable = true
            background = cardBackground(false)
            setPadding(dp(12), dp(12), dp(12), dp(10))
            setOnFocusChangeListener { v, focused ->
                v.animate().scaleX(if (focused) 1.10f else 1f).scaleY(if (focused) 1.10f else 1f)
                    .translationY(if (focused) -dp(5).toFloat() else 0f).setDuration(190).start()
                v.background = cardBackground(focused)
                if (focused) {
                    selected = app
                    backdrop.setAccent(app.packageName.hashCode())
                    updateHero(app)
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
        tile.addView(icon, LinearLayout.LayoutParams(dp(76), dp(76)))
        val label = TextView(this).apply {
            text = packageManager.getApplicationLabel(app).toString()
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(10), 0, 0)
        }
        tile.addView(label, LinearLayout.LayoutParams(-1, -2))
        return tile
    }

    private fun updateHero(app: ApplicationInfo) {
        if (!::heroTitle.isInitialized) return
        heroTitle.text = packageManager.getApplicationLabel(app).toString()
        heroIcon.setImageDrawable(packageManager.getApplicationIcon(app))
        heroCaption.text = "اختيارك الحالي • اضغط OK للتشغيل"
        backdrop.setAccent(app.packageName.hashCode())
    }

    private fun cardBackground(focused: Boolean) = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        if (focused) intArrayOf(0xff315e91.toInt(), 0xff1c385e.toInt()) else intArrayOf(0xdd1a2b43.toInt(), 0xdd101c30.toInt())
    ).apply {
        cornerRadius = dp(23).toFloat()
        setStroke(dp(if (focused) 2 else 1), if (focused) 0xffd8eaff.toInt() else 0x557e9ab9)
    }

    private fun buildFooter() {
        val footer = TextView(this).apply {
            text = "↑↓ التنقّل     •     OK فتح     •     ضغط مطوّل للمفضلة     •     MENU الإعدادات"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(0xff7188a8.toInt())
            setPadding(0, dp(8), 0, 0)
        }
        page.addView(footer, LinearLayout.LayoutParams(-1, dp(25)))
    }

    private fun focusEffect(v: View) {
        v.setOnFocusChangeListener { view, focused ->
            view.animate().scaleX(if (focused) 1.06f else 1f).scaleY(if (focused) 1.06f else 1f).setDuration(150).start()
            view.alpha = if (focused) 1f else .84f
        }
    }

    private fun pill(color: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), stroke)
    }

    private fun settings() {
        val options = arrayOf("أزرق سينمائي", "ليلي داكن", "بنفسجي فضائي", "تلقائي حسب الوقت", "شاشة الاستعداد")
        AlertDialog.Builder(this).setTitle("إعدادات FATEH TV").setItems(options) { _, which ->
            if (which == 4) showStandby() else {
                prefs.edit().putInt("theme", which).apply()
                backdrop.invalidate()
            }
        }.setNegativeButton("إغلاق", null).show()
    }

    private fun showStandby() {
        standby = true
        root.removeView(page)
        val screen = FrameLayout(this).apply { setBackgroundColor(Color.BLACK); isFocusableInTouchMode = true }
        val title = TextView(this).apply {
            text = "✦"
            textSize = 54f
            setTextColor(0xffd8e8ff.toInt())
            gravity = Gravity.CENTER
        }
        screen.addView(title, FrameLayout.LayoutParams(-1, -1))
        val time = TextView(this).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            textSize = 38f
            typeface = Typeface.create("sans-serif-light", 0)
            setTextColor(0xffdce8f8.toInt())
            gravity = Gravity.CENTER
        }
        screen.addView(time, FrameLayout.LayoutParams(-1, -1))
        val note = TextView(this).apply {
            text = "F A T E H"
            textSize = 12f
            letterSpacing = .45f
            setTextColor(0xff8294ae.toInt())
            gravity = Gravity.CENTER
        }
        screen.addView(note, FrameLayout.LayoutParams(-1, -1).apply { topMargin = dp(120) })
        screen.setOnClickListener { showHome(false) }
        screen.setOnKeyListener { _, _, _ -> showHome(false); true }
        root.addView(screen, FrameLayout.LayoutParams(-1, -1))
        screen.requestFocus()
        handler.postDelayed(object : Runnable {
            override fun run() {
                if (standby && time.parent != null) {
                    time.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                    handler.postDelayed(this, 1000)
                }
            }
        }, 1000)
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
        if (standby) { showHome(false); return true }
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN && !allApps) { showHome(true); return true }
        if (keyCode == KeyEvent.KEYCODE_BACK && allApps) { showHome(false); return true }
        if (keyCode == KeyEvent.KEYCODE_MENU) { settings(); return true }
        return super.onKeyDown(keyCode, event)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    inner class HeroArtwork : View(this@MainActivity) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val w = width.toFloat(); val h = height.toFloat()
            p.shader = RadialGradient(w*.78f,h*.46f,w*.68f,intArrayOf(0xff6aa6d8.toInt(),0xff274d78.toInt(),Color.TRANSPARENT),floatArrayOf(0f,.42f,1f),Shader.TileMode.CLAMP)
            c.drawRect(0f,0f,w,h,p); p.shader = null
            p.color = 0x337db9ed
            c.drawCircle(w*.79f,h*.50f,h*.36f,p)
            p.color = 0x227db9ed
            c.drawCircle(w*.79f,h*.50f,h*.25f,p)
            p.color = 0x447ca6d0
            for (i in 0..42) {
                val x = ((i*97)%997)/997f*w
                val y = ((i*53)%431)/431f*h
                c.drawCircle(x,y,if(i%5==0)2.1f else 1.1f,p)
            }
        }
    }

    inner class CinemaBackdrop : View(this@MainActivity) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var accent = 0
        fun setAccent(v: Int) { accent = v; invalidate() }
        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val mode = prefs.getInt("theme", 0)
            val base = when(mode) {
                1 -> 0xff030914.toInt()
                2 -> 0xff070b16.toInt()
                3 -> if (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) in 7..17) 0xff101d31.toInt() else 0xff040814.toInt()
                else -> 0xff050a15.toInt()
            }
            c.drawColor(base)
            val glow = when(mode) { 1 -> 0xff174d7b.toInt(); 2 -> 0xff24304d.toInt(); 3 -> 0xff354b70.toInt(); else -> 0xff1b4772.toInt() }
            p.shader = RadialGradient(width*.72f,height*.12f,width*.86f,intArrayOf((0x553f8bcf).toInt(),(glow and 0x00ffffff) or 0x22000000,Color.TRANSPARENT),null,Shader.TileMode.CLAMP)
            c.drawRect(0f,0f,width.toFloat(),height.toFloat(),p); p.shader=null
            p.color = 0x20ffffff
            c.drawCircle(width*.92f,height*.06f,width*.22f,p)
            p.color = 0x0c8ebeff
            c.drawCircle(width*.08f,height*.96f,width*.32f,p)
            p.color = 0x66ffffff
            for(i in 0..65) {
                val x = ((i*137+accent.absoluteValue%97)%997)/997f*width
                val y = ((i*71+accent.absoluteValue%53)%613)/613f*height
                c.drawCircle(x,y,if(i%9==0) 1.8f else .8f,p)
            }
        }
    }
}
