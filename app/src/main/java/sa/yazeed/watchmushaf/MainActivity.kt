package sa.yazeed.watchmushaf

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private var onMain = true
    private var openedReader = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Quran.load(this)
        showMain()
    }

    override fun onResume() {
        super.onResume()
        // بعد الخروج من القراءة نرجع دائمًا إلى القائمة الرئيسية
        if (onMain || openedReader) { openedReader = false; showMain() }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (onMain) super.onBackPressed() else showMain()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun column(): LinearLayout {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        val side = (resources.displayMetrics.widthPixels * 0.12f).toInt()
        val tb = (resources.displayMetrics.heightPixels * 0.16f).toInt()
        col.setPadding(side, tb, side, tb)
        val sv = ScrollView(this)
        sv.setBackgroundColor(Color.BLACK)
        sv.isVerticalScrollBarEnabled = false
        sv.addView(col)
        setContentView(sv)
        sv.requestFocus()
        return col
    }

    private fun label(text: String, size: Float, color: Int): TextView {
        val t = TextView(this)
        t.text = text
        t.textSize = size
        t.setTextColor(color)
        t.gravity = Gravity.CENTER
        t.setPadding(dp(4), dp(6), dp(4), dp(6))
        return t
    }

    private fun button(text: String, action: () -> Unit): TextView {
        val t = label(text, 15f, Color.WHITE)
        val bg = GradientDrawable()
        bg.setColor(Color.rgb(28, 60, 48))
        bg.cornerRadius = dp(22).toFloat()
        t.background = bg
        t.setPadding(dp(8), dp(10), dp(8), dp(10))
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, dp(4), 0, dp(4))
        t.layoutParams = lp
        t.setOnClickListener { action() }
        return t
    }

    private fun row(vararg views: View): LinearLayout {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER
        r.layoutDirection = View.LAYOUT_DIRECTION_LTR
        for (v in views) {
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            lp.setMargins(dp(2), dp(3), dp(2), dp(3))
            v.layoutParams = lp
            r.addView(v)
        }
        return r
    }

    private fun read(unit: Int) {
        Prefs.setPos(this, unit)
        openedReader = true
        startActivity(Intent(this, ReaderActivity::class.java).putExtra("unit", unit))
    }

    private fun showMain() {
        onMain = true
        val col = column()
        col.addView(label("مصحف الساعة", 14f, Color.rgb(242, 230, 191)))
        col.addView(button("متابعة\n" + Quran.describe(Prefs.pos(this))) { read(Prefs.pos(this)) })
        col.addView(button("اختيار السورة") { showSuras() })
        col.addView(button("اختيار الصفحة") {
            val a = Quran.unitAya[Prefs.pos(this).coerceIn(0, Quran.units.size - 1)]
            showNumber("رقم الصفحة", 1, 604, Quran.ayaPage[a], true) { p -> read(Quran.unitOfPage(p)) }
        })
        col.addView(button(if (Prefs.ringNext(this).isEmpty()) "ضبط أزرار الخاتم" else "إعادة ضبط أزرار الخاتم") {
            openedReader = true
            startActivity(Intent(this, RingSetupActivity::class.java))
        })
        col.addView(label("حجم الخط", 12f, Color.GRAY))
        val fs = label(Prefs.fontNames[Prefs.fontLevel(this)], 15f, Color.WHITE)
        col.addView(row(
            button("−") { Prefs.setFontLevel(this, Prefs.fontLevel(this) - 1); fs.text = Prefs.fontNames[Prefs.fontLevel(this)] },
            fs,
            button("+") { Prefs.setFontLevel(this, Prefs.fontLevel(this) + 1); fs.text = Prefs.fontNames[Prefs.fontLevel(this)] }
        ))
        col.addView(label("السطوع", 12f, Color.GRAY))
        val br = label(Prefs.bright(this).toString(), 16f, Color.WHITE)
        col.addView(row(
            button("−") { Prefs.setBright(this, Prefs.bright(this) - 10); br.text = Prefs.bright(this).toString() },
            br,
            button("+") { Prefs.setBright(this, Prefs.bright(this) + 10); br.text = Prefs.bright(this).toString() }
        ))
        col.addView(label("داخل القراءة: المس يسار الشاشة للتالي ويمينها للسابق. للرجوع: اسحب إلى اليمين أو اضغط مطولًا", 11f, Color.GRAY))
    }

    private fun showSuras() {
        onMain = false
        val col = column()
        col.addView(label("اختر السورة", 14f, Color.rgb(242, 230, 191)))
        col.addView(button("رجوع للقائمة") { showMain() })
        for (s in 1..114) {
            col.addView(button("$s - " + Quran.suraName(s)) {
                val count = Quran.suraAyaCount[s]
                if (count <= 1) read(Quran.unitOf(s, 1))
                else showNumber("سورة " + Quran.suraName(s) + "\nمن الآية", 1, count, 1, count > 30) { a ->
                    read(Quran.unitOf(s, a))
                }
            })
        }
    }

    private fun showNumber(title: String, lo: Int, hi: Int, init: Int, big: Boolean, done: (Int) -> Unit) {
        onMain = false
        val col = column()
        var value = init.coerceIn(lo, hi)
        col.addView(label(title, 13f, Color.rgb(242, 230, 191)))
        val num = label(value.toString(), 30f, Color.WHITE)
        col.addView(num)
        fun bump(d: Int) { value = (value + d).coerceIn(lo, hi); num.text = value.toString() }
        col.addView(row(button("−1") { bump(-1) }, button("+1") { bump(1) }))
        if (big) col.addView(row(button("−10") { bump(-10) }, button("+10") { bump(10) }))
        if (hi - lo >= 200) col.addView(row(button("−100") { bump(-100) }, button("+100") { bump(100) }))
        col.addView(button("ابدأ القراءة") { done(value) })
        col.addView(button("رجوع للقائمة") { showMain() })
    }
}
