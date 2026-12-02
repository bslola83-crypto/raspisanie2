package app.lessons.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object Render {
    private val DAYS_ACC = listOf("понедельник", "вторник", "среду", "четверг", "пятницу", "субботу")
    private val FMT = DateTimeFormatter.ofPattern("HH:mm")

    private fun lessonsWord(n: Int): String {
        val m100 = n % 100
        val m10 = n % 10
        return when {
            m100 in 11..14 -> "уроков"
            m10 == 1 -> "урок"
            m10 in 2..4 -> "урока"
            else -> "уроков"
        }
    }

    fun update(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, ScheduleWidget::class.java))
        if (ids.isEmpty()) return
        val data = Store.load(ctx)
        val now = LocalDateTime.now()
        val v = RemoteViews(ctx.packageName, R.layout.widget)
        fill(v, data, now)
        val tap = PendingIntent.getBroadcast(
            ctx, 0,
            Intent(ctx, ScheduleWidget::class.java).setAction(ScheduleWidget.ACTION_REFRESH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        v.setOnClickPendingIntent(R.id.root, tap)
        mgr.updateAppWidget(ids, v)
        scheduleNext(ctx, data, now, ids)
    }

    private fun set(v: RemoteViews, head: String, title: String, time: String, info: String, extra: String) {
        v.setTextViewText(R.id.head, head)
        v.setTextViewText(R.id.title, title)
        v.setTextViewText(R.id.time, time)
        v.setTextViewText(R.id.info, info)
        v.setTextViewText(R.id.extra, extra)
    }

    private fun fill(v: RemoteViews, data: Map<Int, List<Lesson>>, now: LocalDateTime) {
        if (data.isEmpty()) {
            set(v, "Расписание", "Загрузка…", "", "Нужен интернет. Нажми на виджет, чтобы обновить.", "")
            return
        }
        val t = now.toLocalTime()
        for (off in 0..7) {
            val date = now.toLocalDate().plusDays(off.toLong())
            val dow = date.dayOfWeek.value - 1
            if (dow > 5) continue
            var list = (data[dow] ?: emptyList()).filter { Config.BELLS.containsKey(it.n) }
            if (off == 0) list = list.filter { Config.BELLS[it.n]!!.second.isAfter(t) }
            if (list.isEmpty()) continue
            val l = list[0]
            val (s, e) = Config.BELLS[l.n]!!
            val going = off == 0 && !s.isAfter(t)
            val head = when {
                going -> "Сейчас идёт"
                off == 0 -> "Следующий урок"
                off == 1 -> "Завтра"
                else -> "В ${DAYS_ACC[dow]}"
            }
            val room = if (l.room.isNotEmpty()) " · каб. ${l.room}" else ""
            val after = list.size - 1
            val info = when {
                off > 0 -> "Всего в этот день: ${list.size} ${lessonsWord(list.size)}"
                after == 0 -> "Это последний урок на сегодня"
                else -> "Ещё после него: $after ${lessonsWord(after)}"
            }
            val extra = if (off == 0 && after > 0) {
                val nx = list[1]
                "Далее: ${nx.subject} в ${FMT.format(Config.BELLS[nx.n]!!.first)}"
            } else ""
            set(v, head, "${l.n}. ${l.subject}$room", "${FMT.format(s)} – ${FMT.format(e)}", info, extra)
            return
        }
        set(v, "Расписание", "Уроков нет", "", "На ближайшие дни ничего не найдено", "")
    }

    private fun scheduleNext(ctx: Context, data: Map<Int, List<Lesson>>, now: LocalDateTime, ids: IntArray) {
        val dow = now.toLocalDate().dayOfWeek.value - 1
        val t = now.toLocalTime()
        val times = (data[dow] ?: emptyList()).mapNotNull { Config.BELLS[it.n] }
            .flatMap { listOf(it.first, it.second) }
            .filter { it.isAfter(t) }
        val at: LocalDateTime = times.minOrNull()?.let { now.toLocalDate().atTime(it) }
            ?: now.toLocalDate().plusDays(1).atTime(LocalTime.of(0, 5))
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(ctx, ScheduleWidget::class.java)
            .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        val pi = PendingIntent.getBroadcast(
            ctx, 1, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.setAndAllowWhileIdle(AlarmManager.RTC, millis, pi)
    }
}
