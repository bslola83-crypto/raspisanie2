package app.lessons.widget

import org.json.JSONArray
import org.json.JSONObject
import android.content.Context
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class Lesson(val n: Int, val subject: String, val room: String)

object Sheet {
    private fun norm(s: String) =
        s.uppercase().filter { !it.isWhitespace() }.replace('A', '\u0410')

    private fun fetchCsv(sheet: String): String {
        val url = "https://docs.google.com/spreadsheets/d/${Config.SHEET_ID}/gviz/tq" +
            "?tqx=out:csv&headers=0&sheet=" + URLEncoder.encode(sheet, "UTF-8")
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 15000
        try {
            if (c.responseCode != 200) throw RuntimeException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    fun parseCsv(t: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val sb = StringBuilder()
        var q = false
        var i = 0
        while (i < t.length) {
            val ch = t[i]
            if (q) {
                if (ch == '"') {
                    if (i + 1 < t.length && t[i + 1] == '"') { sb.append('"'); i++ } else q = false
                } else sb.append(ch)
            } else {
                when (ch) {
                    '"' -> q = true
                    ',' -> { row.add(sb.toString()); sb.setLength(0) }
                    '\n' -> { row.add(sb.toString()); sb.setLength(0); rows.add(row); row = mutableListOf() }
                    '\r' -> {}
                    else -> sb.append(ch)
                }
            }
            i++
        }
        if (sb.isNotEmpty() || row.isNotEmpty()) { row.add(sb.toString()); rows.add(row) }
        return rows
    }

    fun lessonsFor(rows: List<List<String>>): List<Lesson> {
        val target = norm(Config.CLASS_NAME)
        for (r in rows.indices) {
            for (c in rows[r].indices) {
                if (norm(rows[r][c]) != target) continue
                val out = mutableListOf<Lesson>()
                var i = r + 1
                while (i < rows.size) {
                    val n = rows[i].getOrNull(0)?.trim()?.toIntOrNull() ?: break
                    val text = rows[i].getOrNull(c)?.trim().orEmpty()
                    if (text.isNotEmpty()) {
                        val parts = text.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
                        out.add(Lesson(n, parts.firstOrNull().orEmpty(), parts.getOrNull(1).orEmpty()))
                    }
                    i++
                }
                return out
            }
        }
        return emptyList()
    }

    /** day index 0 = понедельник. Бросает исключение, если не удалось скачать ни одной вкладки. */
    fun fetchWeek(): Map<Int, List<Lesson>> {
        val res = mutableMapOf<Int, List<Lesson>>()
        var lastErr: Exception? = null
        Config.DAY_SHEETS.forEachIndexed { idx, name ->
            try {
                res[idx] = lessonsFor(parseCsv(fetchCsv(name)))
            } catch (e: Exception) {
                lastErr = e
            }
        }
        if (res.isEmpty()) throw lastErr ?: RuntimeException("no data")
        return res
    }
}

object Store {
    private const val P = "sched"

    fun save(ctx: Context, d: Map<Int, List<Lesson>>) {
        val o = JSONObject()
        for ((k, v) in d) {
            val a = JSONArray()
            v.forEach { a.put(JSONObject().put("n", it.n).put("s", it.subject).put("r", it.room)) }
            o.put(k.toString(), a)
        }
        ctx.getSharedPreferences(P, 0).edit().putString("data", o.toString()).apply()
    }

    fun load(ctx: Context): Map<Int, List<Lesson>> {
        val s = ctx.getSharedPreferences(P, 0).getString("data", null) ?: return emptyMap()
        val o = JSONObject(s)
        val m = mutableMapOf<Int, List<Lesson>>()
        for (k in o.keys()) {
            val a = o.getJSONArray(k)
            m[k.toInt()] = (0 until a.length()).map {
                val j = a.getJSONObject(it)
                Lesson(j.getInt("n"), j.getString("s"), j.getString("r"))
            }
        }
        return m
    }
}
