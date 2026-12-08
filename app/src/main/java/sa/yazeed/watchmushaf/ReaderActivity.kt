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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Quran.load(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val lp = window.attributes
        lp.screenBrightness = Prefs.bright(this) / 100f
        window.attributes = lp
        view = ReaderView(this)
        view.fontSize = Prefs.font(this)
        view.open(intent.getIntExtra("unit", Prefs.pos(this)))
        setContentView(view)
    }

    private fun flip(forward: Boolean) {
        val now = SystemClock.uptimeMillis()
        if (now - lastFlip < 250) return
        lastFlip = now
        val ok = if (forward) view.next() else view.prev()
        if (ok) Prefs.setPos(this, view.start)
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        val prevKey = when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_PAGE_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            KeyEvent.KEYCODE_MEDIA_REWIND -> true
            else -> false
        }
        if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) flip(!prevKey)
        return true
    }

    override fun dispatchGenericMotionEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_SCROLL) {
            // دوران مع عقارب الساعة أو تمرير للأسفل = قيمة سالبة = التالي
            val v = if (e.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER))
                e.getAxisValue(MotionEvent.AXIS_SCROLL)
            else e.getAxisValue(MotionEvent.AXIS_VSCROLL)
            scrollAcc += v
            if (scrollAcc <= -1f) { scrollAcc = 0f; flip(true) }
            else if (scrollAcc >= 1f) { scrollAcc = 0f; flip(false) }
            return true
        }
        return super.dispatchGenericMotionEvent(e)
    }

    /** هل اللمسة قادمة من جهاز خارجي (خاتم أو فأرة بلوتوث) وليست من شاشة الساعة؟ */
    private fun fromRing(e: MotionEvent): Boolean {
        if (e.getToolType(0) == MotionEvent.TOOL_TYPE_MOUSE) return true
        if (e.isFromSource(InputDevice.SOURCE_MOUSE)) return true
        val d = e.device ?: return false
        return d.isExternal
    }

    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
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
                if (fromRing(e)) {
                    // الخاتم يرسل سحبة أو نقرة: سحب للأسفل أو لليمين = السابق، وغير ذلك = التالي
                    val back = if (kotlin.math.abs(dy) >= kotlin.math.abs(dx)) dy > w * 0.1f else dx > w * 0.1f
                    flip(!back)
                } else if (held > 900) finish()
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
        Prefs.setPos(this, view.start)
    }
}
