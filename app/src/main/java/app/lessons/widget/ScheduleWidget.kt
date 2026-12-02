package app.lessons.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

class ScheduleWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        Render.update(ctx)
        SyncWorker.enqueue(ctx)
    }

    override fun onEnabled(ctx: Context) {
        SyncWorker.enqueue(ctx)
        SyncWorker.syncNow(ctx)
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        super.onReceive(ctx, intent)
        if (intent.action == ACTION_REFRESH) {
            SyncWorker.syncNow(ctx)
            Render.update(ctx)
        }
    }

    companion object {
        const val ACTION_REFRESH = "app.lessons.widget.REFRESH"
    }
}
