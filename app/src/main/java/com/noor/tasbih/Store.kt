package com.noor.tasbih

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class Zikr(val name: String, val arabic: String, var target: Int)
data class Saved(
    val id: Long,
    var name: String,
    var arabic: String,
    var count: Int,
    var target: Int,
    val note: String,
    val dedicate: String = "",
    val memory: Boolean = false
)
data class Bday(val id: Long, val name: String, val month: Int, val day: Int)
data class Chalisvan(
    val id: Long,
    val name: String,
    val target: Int,
    val start: String,
    val days: MutableMap<String, Int>
)

/** Current counter state, shared between screens (Tasbih, Edit/Resume). */
object Session {
    var zikr = 0
    var count = 0
    var chalisvan = 0L

    fun restore(c: Context, zikrCount: Int) {
        zikr = Store.getInt(c, "session_zikr").coerceIn(0, (zikrCount - 1).coerceAtLeast(0))
        count = Store.getInt(c, "session_count").coerceAtLeast(0)
        chalisvan = Store.getLong(c, "session_chalisvan")
    }

    fun persist(c: Context) {
        Store.putInt(c, "session_zikr", zikr)
        Store.putInt(c, "session_count", count)
        Store.putLong(c, "session_chalisvan", chalisvan)
    }
}

object Store {
    private fun sp(c: Context) = c.getSharedPreferences("noor", Context.MODE_PRIVATE)
    fun getInt(c: Context, k: String, d: Int = 0) = sp(c).getInt(k, d)
    fun putInt(c: Context, k: String, v: Int) = sp(c).edit().putInt(k, v).apply()
    fun getBool(c: Context, k: String, d: Boolean = false) = sp(c).getBoolean(k, d)
    fun putBool(c: Context, k: String, v: Boolean) = sp(c).edit().putBoolean(k, v).apply()
    fun getStr(c: Context, k: String, d: String = "") = sp(c).getString(k, d) ?: d
    fun putStr(c: Context, k: String, v: String) = sp(c).edit().putString(k, v).apply()
    fun getLong(c: Context, k: String, d: Long = 0L) = sp(c).getLong(k, d)
    fun putLong(c: Context, k: String, v: Long) = sp(c).edit().putLong(k, v).apply()

    fun remove(c: Context, vararg keys: String) {
        sp(c).edit().apply { keys.forEach { remove(it) } }.apply()
    }

    private fun day(d: Date) = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d)
    fun today() = day(Date())

    fun zikrs(c: Context): MutableList<Zikr> {
        val s = getStr(c, "zikrs")
        if (s.isEmpty()) return mutableListOf(
            Zikr(c.getString(R.string.zikr_subhanallah), c.getString(R.string.zikr_subhanallah_arabic), 33),
            Zikr(c.getString(R.string.zikr_alhamdulillah), c.getString(R.string.zikr_alhamdulillah_arabic), 33),
            Zikr(c.getString(R.string.zikr_allahu_akbar), c.getString(R.string.zikr_allahu_akbar_arabic), 34),
            Zikr("Kalma", "لَا إِلَٰهَ إِلَّا ٱللَّٰهُ", 100),
            Zikr("📿 Fatima", "سُبْحَانَ ٱللَّٰهِ", 33)
        )
        val a = JSONArray(s)
        val list = MutableList(a.length()) { val o = a.getJSONObject(it); Zikr(o.getString("n"), o.getString("a"), o.getInt("t")) }
        if (list.none { it.name.contains("Fatima") }) {
            list.add(Zikr("📿 Fatima", "سُبْحَانَ ٱللَّٰهِ", 33))
        }
        return list
    }
    fun saveZikrs(c: Context, l: List<Zikr>) {
        val a = JSONArray(); l.forEach { a.put(JSONObject().put("n", it.name).put("a", it.arabic).put("t", it.target)) }
        putStr(c, "zikrs", a.toString())
    }

    fun saved(c: Context): MutableList<Saved> {
        val a = JSONArray(getStr(c, "saved", "[]"))
        return MutableList(a.length()) {
            val o = a.getJSONObject(it)
            Saved(
                o.getLong("id"),
                o.getString("n"),
                o.getString("a"),
                o.getInt("c"),
                o.getInt("t"),
                o.getString("note"),
                o.optString("to", ""),
                o.optBoolean("mem", false)
            )
        }
    }
    fun saveSaved(c: Context, l: List<Saved>) {
        val a = JSONArray()
        l.forEach {
            a.put(
                JSONObject().put("id", it.id).put("n", it.name).put("a", it.arabic)
                    .put("c", it.count).put("t", it.target).put("note", it.note)
                    .put("to", it.dedicate).put("mem", it.memory)
            )
        }
        putStr(c, "saved", a.toString())
    }

    fun chalisvans(c: Context): MutableList<Chalisvan> {
        val a = JSONArray(getStr(c, "chalisvans", "[]"))
        return MutableList(a.length()) {
            val o = a.getJSONObject(it)
            val daysObj = o.optJSONObject("d") ?: JSONObject()
            val days = mutableMapOf<String, Int>()
            daysObj.keys().forEach { key -> days[key] = daysObj.optInt(key) }
            Chalisvan(o.getLong("id"), o.getString("n"), o.getInt("t"), o.getString("s"), days)
        }
    }

    fun saveChalisvans(c: Context, l: List<Chalisvan>) {
        val a = JSONArray()
        l.forEach { ch ->
            val days = JSONObject()
            ch.days.forEach { (key, value) -> days.put(key, value) }
            a.put(
                JSONObject().put("id", ch.id).put("n", ch.name)
                    .put("t", ch.target).put("s", ch.start).put("d", days)
            )
        }
        putStr(c, "chalisvans", a.toString())
    }

    /** Adds one Durood to today's chalisvan. Returns true when today's target is complete. */
    fun tapChalisvan(c: Context, id: Long): Boolean {
        val list = chalisvans(c)
        val ch = list.firstOrNull { it.id == id } ?: return false
        val key = today()
        val count = (ch.days[key] ?: 0) + 1
        ch.days[key] = count
        saveChalisvans(c, list)
        return count == ch.target
    }

    fun bdays(c: Context): MutableList<Bday> {
        val a = JSONArray(getStr(c, "bdays", "[]"))
        return MutableList(a.length()) { val o = a.getJSONObject(it); Bday(o.getLong("id"), o.getString("n"), o.getInt("m"), o.getInt("d")) }
    }
    fun saveBdays(c: Context, l: List<Bday>) {
        val a = JSONArray(); l.forEach { a.put(JSONObject().put("id", it.id).put("n", it.name).put("m", it.month).put("d", it.day)) }
        putStr(c, "bdays", a.toString())
    }

    /** Called on every tap: updates today's total and the daily streak. */
    fun bump(c: Context, zikrName: String) {
        putInt(c, "total_taps", getInt(c, "total_taps") + 1)
        val zikrTotals = JSONObject(getStr(c, "zikr_totals", "{}"))
        zikrTotals.put(zikrName, zikrTotals.optInt(zikrName) + 1)
        putStr(c, "zikr_totals", zikrTotals.toString())
        val t = today()
        if (getStr(c, "totd") != t) { putStr(c, "totd", t); putInt(c, "tot", 0) }
        putInt(c, "tot", getInt(c, "tot") + 1)
        val last = getStr(c, "last")
        if (last != t) {
            val y = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
            val streak = if (last == day(y.time)) getInt(c, "streak") + 1 else 1
            putInt(c, "streak", streak)
            putInt(c, "best_streak", maxOf(streak, getInt(c, "best_streak")))
            putInt(c, "active_days", getInt(c, "active_days") + 1)
            putStr(c, "last", t)
        }
    }
    fun todayTotal(c: Context) = if (getStr(c, "totd") == today()) getInt(c, "tot") else 0

    fun zikrTotals(c: Context): Map<String, Int> {
        val json = JSONObject(getStr(c, "zikr_totals", "{}"))
        return json.keys().asSequence().associateWith { json.optInt(it) }
    }

    fun completeChallengeToday(c: Context) {
        val t = today()
        if (getStr(c, "challenge_last_day") == t) return
        putInt(c, "challenge_days", (getInt(c, "challenge_days") + 1).coerceAtMost(7))
        putStr(c, "challenge_last_day", t)
    }
}
