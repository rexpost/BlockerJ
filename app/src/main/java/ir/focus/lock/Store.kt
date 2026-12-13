package ir.focus.lock

import android.content.Context
import android.icu.util.ULocale
import org.json.JSONArray
import org.json.JSONObject
import android.icu.util.Calendar as PCal

const val QUOTA = 0
const val WINDOW = 1
const val UNTIL = 2

data class Rule(
    val id: Long, val target: String, val name: String, val site: Boolean, val type: Int,
    val limit: Int = 0, val period: Int = 0, val from: Int = 0, val to: Int = 0, val until: Long = 0
)

object Store {
    private fun p(c: Context) = c.getSharedPreferences("s", 0)

    fun rules(c: Context): List<Rule> {
        val a = JSONArray(p(c).getString("r", "[]"))
        return List(a.length()) { a.getJSONObject(it) }.map {
            Rule(it.getLong("id"), it.getString("t"), it.getString("n"), it.getBoolean("s"), it.getInt("y"),
                it.getInt("l"), it.getInt("p"), it.getInt("f"), it.getInt("o"), it.getLong("u"))
        }
    }

    fun save(c: Context, list: List<Rule>) {
        val a = JSONArray()
        list.forEach {
            a.put(JSONObject().put("id", it.id).put("t", it.target).put("n", it.name).put("s", it.site)
                .put("y", it.type).put("l", it.limit).put("p", it.period).put("f", it.from)
                .put("o", it.to).put("u", it.until))
        }
        p(c).edit().putString("r", a.toString()).apply()
    }

    private fun periodStart(period: Int): Long {
        val c = PCal.getInstance(ULocale("fa_IR@calendar=persian"))
        listOf(PCal.HOUR_OF_DAY, PCal.MINUTE, PCal.SECOND, PCal.MILLISECOND).forEach { c.set(it, 0) }
        if (period == 1) while (c.get(PCal.DAY_OF_WEEK) != PCal.SATURDAY) c.add(PCal.DATE, -1)
        if (period == 2) c.set(PCal.DAY_OF_MONTH, 1)
        return c.timeInMillis
    }

    fun usedMs(c: Context, r: Rule): Long {
        val v = p(c).getString("u${r.id}", null)?.split(":") ?: return 0
        return if (v[0].toLong() == periodStart(r.period)) v[1].toLong() else 0
    }

    fun addUsage(c: Context, r: Rule, ms: Long) {
        p(c).edit().putString("u${r.id}", "${periodStart(r.period)}:${usedMs(c, r) + ms}").apply()
    }

    fun minuteNow(): Int {
        val c = java.util.Calendar.getInstance()
        return c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE)
    }

    fun blocked(c: Context, r: Rule): Boolean = when (r.type) {
        QUOTA -> usedMs(c, r) >= r.limit * 60_000L
        WINDOW -> minuteNow().let { if (r.from < r.to) it >= r.from && it < r.to else it >= r.from || it < r.to }
        else -> System.currentTimeMillis() < r.until
    }
}
