package sa.yazeed.watchmushaf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.PointerIcon
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** يعرض الآيات مالئة الشاشة الدائرية، شاشة بعد شاشة. */
class ReaderView(ctx: Context) : View(ctx) {

    private class Line(val text: String, val yc: Float, val header: Boolean)

    private val quranPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.createFromAsset(ctx.assets, "hafs_smart.ttf")
        color = Color.rgb(242, 230, 191)
    }
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        color = Color.rgb(150, 200, 170)
    }

    var fontSize = 22
    var start = 0
        private set
    private var end = 0
    private val back = ArrayList<Int>()
    private var lines: List<Line> = emptyList()
    private var dirty = true

    /** نهاية المقطع (غير شاملة). القراءة العادية: نهاية المصحف. */
    private var limit = Int.MAX_VALUE
    /** سطر يُكتب بعد آخر كلمة في المقطع، مثل «نهاية المقطع ١». */
    var endLabel: String? = null

    private fun lim(): Int = min(limit, Quran.units.size)

    fun open(unit: Int, until: Int = Int.MAX_VALUE) {
        start = unit.coerceIn(0, Quran.units.size - 1)
        limit = if (until <= start) Int.MAX_VALUE else until
        back.clear()
        dirty = true
        invalidate()
    }

    fun next(): Boolean {
        if (dirty) relayout()
        if (end >= lim() || end <= start) return false
        back.add(start)
        start = end
        dirty = true
        invalidate()
        return true
    }

    /** ينتقل إلى آخر شاشة في المقطع الحالي (للرجوع من مقطع إلى الذي قبله). */
    fun goToLast() {
        var guard = 0
        while (guard < 2000 && next()) guard++
    }

    fun prev(): Boolean {
        if (back.isEmpty()) return false
        start = back.removeAt(back.size - 1)
        dirty = true
        invalidate()
        return true
    }

    private fun width(p: Paint, t: String): Float =
        p.getRunAdvance(t, 0, t.length, 0, t.length, true, t.length)

    private fun relayout() {
        dirty = false
        val d = min(width, height).toFloat()
        if (d <= 0f) { lines = emptyList(); end = start; return }
        val scale = d / 450f
        val fs = fontSize * scale
        quranPaint.textSize = fs
        headPaint.textSize = fs * 0.72f
        val pitch = fs * 1.75f
        val margin = 10f * scale
        val r = d / 2f - margin
        val n = ((d - 2 * margin) / pitch).toInt()
        val top = (height - n * pitch) / 2f
        val cy = height / 2f

        val heads = ArrayList<String>()
        if (Quran.isSuraStart(start)) {
            val sura = Quran.ayaSura[Quran.unitAya[start]]
            heads.add("سورة " + Quran.suraName(sura))
            if (sura != 1 && sura != 9) heads.add(Quran.basmala)
        }
        var hi = 0
        val out = ArrayList<Line>()
        var i = start
        val total = lim()
        var endDone = false
        for (k in 0 until n) {
            val yc = top + (k + 0.5f) * pitch
            val dy = max(abs(yc - pitch / 2f - cy), abs(yc + pitch / 2f - cy))
            if (dy >= r) continue
            val cw = 2f * sqrt(r * r - dy * dy)
            if (hi < heads.size) {
                val h = heads[hi]
                val p = if (hi == 0) headPaint else quranPaint
                if (width(p, h) <= cw) { out.add(Line(h, yc, hi == 0)); hi++ }
                continue
            }
            if (i >= total) {
                // انتهى المقطع: نكتب سطر النهاية إن وُجد وكان له مكان
                val lab = endLabel
                if (lab != null && limit != Int.MAX_VALUE && !endDone && width(headPaint, lab) <= cw) {
                    out.add(Line(lab, yc, true)); endDone = true
                }
                break
            }
            val sb = StringBuilder()
            var count = 0
            while (i < total) {
                if (i != start && Quran.isSuraStart(i)) break
                val cand = if (count == 0) Quran.units[i] else sb.toString() + " " + Quran.units[i]
                if (width(quranPaint, cand) > cw) break
                sb.setLength(0); sb.append(cand)
                count++; i++
            }
            if (count > 0) out.add(Line(sb.toString(), yc, false))
            if (i < total && i != start && Quran.isSuraStart(i)) break
        }
        if (i == start && i < total) {
            // احتياط: لا تتوقف أبدًا على شاشة فارغة
            out.add(Line(Quran.units[i], cy, false)); i++
        }
        lines = out
        end = i
    }

    // إخفاء سهم المؤشر الذي يظهر عند ربط خاتم أو فأرة بلوتوث
    private val noPointer: PointerIcon = PointerIcon.getSystemIcon(ctx, PointerIcon.TYPE_NULL)

    init { pointerIcon = noPointer }

    override fun onResolvePointerIcon(event: MotionEvent, pointerIndex: Int): PointerIcon = noPointer

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        dirty = true
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Color.BLACK)
        if (dirty) relayout()
        val cx = width / 2f
        for (l in lines) {
            val p = if (l.header) headPaint else quranPaint
            val fm = p.fontMetrics
            val y = l.yc - (fm.ascent + fm.descent) / 2f
            val w = width(p, l.text)
            canvas.drawTextRun(l.text, 0, l.text.length, 0, l.text.length, cx - w / 2f, y, true, p)
        }
    }
}
