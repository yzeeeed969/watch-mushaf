package sa.yazeed.watchmushaf

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.PointerIcon
import android.view.WindowManager
import android.widget.TextView

/** تعريف أزرار الخاتم: يضغط المستخدم زر «التالي» ثم زر «السابق»، وما عداهما يُهمل داخل القراءة. */
class RingSetupActivity : Activity() {

    private lateinit var text: TextView
    private val ring = RingDecoder()
    private var step = 0
    private var nextSig = ""
    private var lastAccept = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        text = TextView(this)
        text.setBackgroundColor(Color.BLACK)
        text.setTextColor(Color.WHITE)
        text.textSize = 16f
        text.gravity = Gravity.CENTER
        val pad = (resources.displayMetrics.widthPixels * 0.14f).toInt()
        text.setPadding(pad, pad, pad, pad)
        text.pointerIcon = PointerIcon.getSystemIcon(this, PointerIcon.TYPE_NULL)
        setContentView(text)
        show()
    }

    private fun show() {
        text.text = when (step) {
            0 -> "اضغط الآن في الخاتم\nالزر الذي تريده\nللتالي"
            1 -> "ممتاز\n\nاضغط الآن الزر الذي تريده\nللسابق"
            else -> "تم الحفظ\n\nبقية أزرار الخاتم لن تفعل شيئًا\n\nالمس الشاشة للرجوع"
        }
    }

    private fun got(sig: String) {
        val now = SystemClock.uptimeMillis()
        if (now - lastAccept < 900) return
        when (step) {
            0 -> { nextSig = sig; step = 1; lastAccept = now; show() }
            1 -> {
                if (sig == nextSig) {
                    text.text = "هذا الزر نفسه\n\nاضغط زرًا آخر\nللسابق"
                    lastAccept = now
                    return
                }
                Prefs.setRing(this, nextSig, sig)
                step = 2; lastAccept = now; show()
            }
        }
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        val s = ring.key(e)
        if (s == null) {
            // أزرار الساعة نفسها: زر الرجوع يُغلق الصفحة
            if (e.keyCode == KeyEvent.KEYCODE_BACK && e.action == KeyEvent.ACTION_UP) finish()
            return true
        }
        if (s.isNotEmpty()) got(s)
        return true
    }

    override fun dispatchGenericMotionEvent(e: MotionEvent): Boolean {
        val s = ring.wheel(e)
        if (s != null) { got(s); return true }
        return super.dispatchGenericMotionEvent(e)
    }

    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
        val s = ring.touch(e, text.width.toFloat())
        if (s == null) {
            // لمسة من شاشة الساعة
            if (e.actionMasked == MotionEvent.ACTION_UP && (step == 2 || e.eventTime - e.downTime > 600)) finish()
            return true
        }
        if (s.isNotEmpty()) got(s)
        return true
    }
}
