package sa.yazeed.watchmushaf

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("p", Context.MODE_PRIVATE)
    fun pos(c: Context) = sp(c).getInt("pos", 0)
    fun setPos(c: Context, v: Int) = sp(c).edit().putInt("pos", v).apply()
    fun font(c: Context) = sp(c).getInt("fs", 22)
    fun setFont(c: Context, v: Int) = sp(c).edit().putInt("fs", v.coerceIn(14, 40)).apply()
    fun bright(c: Context) = sp(c).getInt("br", 60)
    fun setBright(c: Context, v: Int) = sp(c).edit().putInt("br", v.coerceIn(5, 100)).apply()
}
