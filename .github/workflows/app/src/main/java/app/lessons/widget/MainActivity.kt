package app.lessons.widget

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SyncWorker.enqueue(this)
        SyncWorker.syncNow(this)
        Toast.makeText(this, "Расписание обновляется. Добавь виджет «Расписание» на экран.", Toast.LENGTH_LONG).show()
        finish()
    }
}
