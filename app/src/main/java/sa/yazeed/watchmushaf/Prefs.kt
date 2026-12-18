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
    // مقاطع الصلاة: "بداية,نهاية;بداية,نهاية" بأرقام الكلمات، والنهاية غير شاملة
    fun segments(c: Context): List<IntArray> {
        val raw = sp(c).getString("segs", "") ?: ""
        val out = ArrayList<IntArray>()
        for (part in raw.split(';')) {
            val xy = part.split(',')
            if (xy.size == 2) {
                val a = xy[0].toIntOrNull(); val b = xy[1].toIntOrNull()
                if (a != null && b != null && b > a) out.add(intArrayOf(a, b))
            }
        }
        return out
    }
    fun setSegments(c: Context, list: List<IntArray>) =
        sp(c).edit().putString("segs", list.joinToString(";") { "" + it[0] + "," + it[1] }).apply()
    // موضع التوقف داخل المقاطع: رقم المقطع، وأول كلمة في الشاشة
    fun segIndex(c: Context) = sp(c).getInt("segi", -1)
    fun segPos(c: Context) = sp(c).getInt("segp", -1)
    fun setSegProgress(c: Context, index: Int, pos: Int) =
        sp(c).edit().putInt("segi", index).putInt("segp", pos).apply()
}
