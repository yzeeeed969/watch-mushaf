package sa.yazeed.watchmushaf

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("p", Context.MODE_PRIVATE)
    fun pos(c: Context) = sp(c).getInt("pos", 0)
    fun setPos(c: Context, v: Int) = sp(c).edit().putInt("pos", v).apply()
    // حجم الخط: 0 = الأصلي، 1 = أكبر درجة، 2 = أكبر درجتين
    private val sizes = intArrayOf(22, 25, 28)
    val fontNames = arrayOf("الأصلي", "أكبر", "الأكبر")
    fun fontLevel(c: Context) = sp(c).getInt("fl", 0).coerceIn(0, 2)
    fun setFontLevel(c: Context, v: Int) = sp(c).edit().putInt("fl", v.coerceIn(0, 2)).apply()
    fun font(c: Context) = sizes[fontLevel(c)]
    fun bright(c: Context) = sp(c).getInt("br", 60)
    fun setBright(c: Context, v: Int) = sp(c).edit().putInt("br", v.coerceIn(5, 100)).apply()
    // بصمة زر «التالي» وزر «السابق» في الخاتم بعد تعريفهما
    fun ringNext(c: Context): String = sp(c).getString("rn", "") ?: ""
    fun ringPrev(c: Context): String = sp(c).getString("rp", "") ?: ""
    fun setRing(c: Context, next: String, prev: String) =
        sp(c).edit().putString("rn", next).putString("rp", prev).apply()
}
