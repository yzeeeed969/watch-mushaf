package sa.yazeed.watchmushaf

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader

/** نص المصحف (مجمع الملك فهد) مقسّم إلى وحدات: كل وحدة كلمة، وآخر كلمة في الآية معها رقم الآية. */
object Quran {
    var loaded = false
        private set

    lateinit var units: Array<String>      // الكلمات بالتسلسل
    lateinit var unitAya: IntArray         // فهرس الآية لكل كلمة
    lateinit var ayaSura: IntArray         // رقم السورة لكل آية
    lateinit var ayaNo: IntArray           // رقم الآية داخل السورة
    lateinit var ayaPage: IntArray         // رقم الصفحة في مصحف المدينة
    lateinit var ayaFirstUnit: IntArray    // أول كلمة في كل آية
    lateinit var suraNames: Array<String>
    val suraFirstAya = IntArray(115)       // فهرس أول آية لكل سورة (1..114)
    val suraAyaCount = IntArray(115)
    var basmala = ""

    @Synchronized
    fun load(ctx: Context) {
        if (loaded) return
        val u = ArrayList<String>(80000)
        val ua = ArrayList<Int>(80000)
        val s = ArrayList<Int>(6300)
        val n = ArrayList<Int>(6300)
        val p = ArrayList<Int>(6300)
        val f = ArrayList<Int>(6300)
        BufferedReader(InputStreamReader(ctx.assets.open("quran.txt"), Charsets.UTF_8)).use { r ->
            var line = r.readLine()
            while (line != null) {
                val parts = line.split('\t')
                if (parts.size >= 4) {
                    val ai = s.size
                    val sura = parts[0].toInt()
                    s.add(sura); n.add(parts[1].toInt()); p.add(parts[2].toInt())
                    f.add(u.size)
                    if (suraAyaCount[sura] == 0) suraFirstAya[sura] = ai
                    suraAyaCount[sura]++
                    val toks = parts[3].split(' ').filter { it.isNotEmpty() }
                    if (ai == 0) basmala = toks.dropLast(1).joinToString(" ")
                    val m = toks.size
                    var i = 0
                    while (i < m) {
                        if (m >= 2 && i == m - 2) {
                            u.add(toks[i] + " " + toks[i + 1]); ua.add(ai); i += 2
                        } else {
                            u.add(toks[i]); ua.add(ai); i += 1
                        }
                    }
                }
                line = r.readLine()
            }
        }
        units = u.toTypedArray()
        unitAya = ua.toIntArray()
        ayaSura = s.toIntArray()
        ayaNo = n.toIntArray()
        ayaPage = p.toIntArray()
        ayaFirstUnit = f.toIntArray()
        val names = ArrayList<String>(114)
        BufferedReader(InputStreamReader(ctx.assets.open("suras.txt"), Charsets.UTF_8)).use { r ->
            var line = r.readLine()
            while (line != null) {
                if (line.isNotBlank()) names.add(line.trim())
                line = r.readLine()
            }
        }
        suraNames = names.toTypedArray()
        loaded = true
    }

    fun suraName(sura: Int): String = suraNames[sura - 1]

    /** هل هذه الكلمة أول كلمة في سورة؟ */
    fun isSuraStart(unit: Int): Boolean {
        val a = unitAya[unit]
        return ayaNo[a] == 1 && ayaFirstUnit[a] == unit
    }

    fun unitOf(sura: Int, aya: Int): Int {
        val a = suraFirstAya[sura] + (aya - 1).coerceIn(0, suraAyaCount[sura] - 1)
        return ayaFirstUnit[a]
    }

    /** أول آية تبدأ في الصفحة المطلوبة. */
    fun unitOfPage(page: Int): Int {
        for (a in ayaPage.indices) if (ayaPage[a] >= page) return ayaFirstUnit[a]
        return 0
    }

    fun describe(unit: Int): String {
        val a = unitAya[unit.coerceIn(0, units.size - 1)]
        return "سورة " + suraName(ayaSura[a]) + " - آية " + ayaNo[a]
    }
}
