package sa.yazeed.watchmushaf

import android.app.Activity
import android.os.Bundle
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager

class ReaderActivity : Activity() {

    private lateinit var view: ReaderView
    private var lastFlip = 0L
    private var downTime = 0L
    private var scrollAcc = 0f
    private val exitRunnable = Runnable { finish() }
    private var downX = 0f
    private var downY = 0f
    private val ring = RingDecoder()
    private var ringNext = ""
    private var ringPrev = ""
    private var segs: List<IntArray> = emptyList()
    private var segIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Quran.load(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val lp = window.attributes
        lp.screenBrightness = Prefs.bright(this) / 100f
        window.attributes = lp
        ringNext = Prefs.ringNext(this)
        ringPrev = Prefs.ringPrev(this)
        view = ReaderView(this)
        view.fontSize = Prefs.font(this)
        if (intent.getBooleanExtra("segments", false)) segs = Prefs.segments(this)
        if (segs.isNotEmpty()) {
            segIndex = intent.getIntExtra("segIndex", 0).coerceIn(0, segs.size - 1)
            openSegment(segIndex, intent.getIntExtra("segPos", -1))
        } else {
            view.open(intent.getIntExtra("unit", Prefs.pos(this)))
        }
        setContentView(view)
    }

    private fun arabicNumber(n: Int): String =
        n.toString().map { if (it in '0'..'9') ('\u0660' + (it - '0')) else it }.joinToString("")

    /** يفتح مقطعًا من مقاطع الصلاة، من أوله أو من موضع محفوظ داخله. */
    private fun openSegment(index: Int, pos: Int) {
        segIndex = index
        val seg = segs[index]
        view.endLabel = if (index == segs.size - 1) "نهاية المقاطع" else "نهاية المقطع " + arabicNumber(index + 1)
        val from = if (pos >= seg[0] && pos < seg[1]) pos else seg[0]
        view.open(from, seg[1])
    }

    private fun saveProgress() {
        Prefs.setPos(this, view.start)
        if (segs.isNotEmpty()) Prefs.setSegProgress(this, segIndex, view.start)
    }

    private fun flip(forward: Boolean) {
        val now = SystemClock.uptimeMillis()
        if (now - lastFlip < 250) return
        lastFlip = now
        var ok = if (forward) view.next() else view.prev()
        if (!ok && segs.isNotEmpty()) {
            // نهاية المقطع أو بدايته: ننتقل إلى المقطع المجاور
            if (forward && segIndex < segs.size - 1) { openSegment(segIndex + 1, -1); ok = true }
            else if (!forward && segIndex > 0) { openSegment(segIndex - 1, -1); view.goToLast(); ok = true }
        }
        if (ok) saveProgress()
    }

    /** أمر قادم من الخاتم: إن عُرّفت أزراره فلا يعمل إلا «التالي» و«السابق»، وإلا فالسلوك القديم. */
    private fun ringCommand(sig: String, legacyForward: Boolean) {
        if (ringNext.isEmpty()) { flip(legacyForward); return }
        if (sig == ringNext) flip(true)
        else if (sig == ringPrev) flip(false)
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        val sig = ring.key(e)
        if (sig == null) {
            // أزرار الساعة نفسها: الزر السفلي = التالي
            if (e.keyCode == KeyEvent.KEYCODE_BACK && e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) flip(true)
            return true
        }
        if (sig.isEmpty()) return true
        val prevKey = when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_PAGE_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            KeyEvent.KEYCODE_MEDIA_REWIND -> true
            else -> false
        }
        ringCommand(sig, !prevKey)
        return true
    }

    override fun dispatchGenericMotionEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_SCROLL) {
            val w = ring.wheel(e)
            if (w != null) {
                ringCommand(w, w.endsWith("-"))
                return true
            }
            // إطار الساعة: دوران مع عقارب الساعة = قيمة سالبة = التالي
            scrollAcc += e.getAxisValue(MotionEvent.AXIS_SCROLL)
            if (scrollAcc <= -1f) { scrollAcc = 0f; flip(true) }
            else if (scrollAcc >= 1f) { scrollAcc = 0f; flip(false) }
            return true
        }
        return super.dispatchGenericMotionEvent(e)
    }

    private fun fromRing(e: MotionEvent): Boolean = RingDecoder.fromRing(e)

    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
        val sig = ring.touch(e, view.width.toFloat())
        if (sig != null) {
            if (sig.isNotEmpty()) ringCommand(sig, !(sig == "DOWN" || sig == "RIGHT"))
            return true
        }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downTime = e.eventTime; downX = e.x; downY = e.y
                // ضغطة مطولة من شاشة الساعة = خروج إلى القائمة مباشرة دون انتظار رفع الإصبع
                view.removeCallbacks(exitRunnable)
                if (!fromRing(e)) view.postDelayed(exitRunnable, 650)
            }
            MotionEvent.ACTION_MOVE -> {
                val lim = view.width * 0.12f
                if (kotlin.math.abs(e.x - downX) > lim || kotlin.math.abs(e.y - downY) > lim)
                    view.removeCallbacks(exitRunnable)
            }
            MotionEvent.ACTION_CANCEL -> view.removeCallbacks(exitRunnable)
            MotionEvent.ACTION_UP -> {
                view.removeCallbacks(exitRunnable)
                val held = e.eventTime - downTime
                val w = view.width.toFloat()
                val dx = e.x - downX
                val dy = e.y - downY
                if (held > 900) finish()
                // سحبة واضحة إلى اليمين = رجوع إلى القائمة، كما في بقية تطبيقات الساعة
                else if (dx > w * 0.3f && kotlin.math.abs(dy) < w * 0.3f) finish()
                else if (kotlin.math.abs(dx) > w * 0.15f || kotlin.math.abs(dy) > w * 0.15f) { /* سحبة أخرى: تجاهل */ }
                else if (e.x < w * 0.4f) flip(true)
                else if (e.x > w * 0.6f) flip(false)
            }
        }
        return true
    }

    override fun onPause() {
        super.onPause()
        saveProgress()
    }
}
