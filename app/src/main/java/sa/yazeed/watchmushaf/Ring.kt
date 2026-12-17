package sa.yazeed.watchmushaf

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import kotlin.math.abs

/** يحوّل ما يرسله الخاتم (زر، نقرة، سحبة، عجلة) إلى «بصمة» نصية ثابتة لكل زر. */
class RingDecoder {
    private var downX = 0f
    private var downY = 0f

    fun key(e: KeyEvent): String? {
        val d = e.device ?: return null
        if (!d.isExternal) return null
        return if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) "K" + e.keyCode else ""
    }

    /** يرجع null إن لم يكن الحدث من الخاتم، ونصًّا فارغًا إن كان منه ولم تكتمل الحركة بعد. */
    fun touch(e: MotionEvent, width: Float): String? {
        if (!fromRing(e)) return null
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { downX = e.x; downY = e.y }
            MotionEvent.ACTION_UP -> {
                val dx = e.x - downX
                val dy = e.y - downY
                val lim = width * 0.1f
                return if (abs(dx) < lim && abs(dy) < lim) "TAP"
                else if (abs(dy) >= abs(dx)) (if (dy < 0) "UP" else "DOWN")
                else (if (dx < 0) "LEFT" else "RIGHT")
            }
        }
        return ""
    }

    fun wheel(e: MotionEvent): String? {
        if (e.action != MotionEvent.ACTION_SCROLL) return null
        if (e.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) return null
        val v = e.getAxisValue(MotionEvent.AXIS_VSCROLL)
        val h = e.getAxisValue(MotionEvent.AXIS_HSCROLL)
        return if (abs(v) >= abs(h)) (if (v < 0) "WHEEL-" else "WHEEL+")
        else (if (h < 0) "HWHEEL-" else "HWHEEL+")
    }

    companion object {
        fun fromRing(e: MotionEvent): Boolean {
            if (e.getToolType(0) == MotionEvent.TOOL_TYPE_MOUSE) return true
            if (e.isFromSource(InputDevice.SOURCE_MOUSE)) return true
            val d = e.device ?: return false
            return d.isExternal
        }
    }
}
