package com.example.todo_app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val appContext = context.applicationContext
        val storage = TodoStorage(appContext)

        CoroutineScope(Dispatchers.IO).launch {
            val items = storage.load()
            val now = System.currentTimeMillis()

            items.forEach { item ->
                val due = item.dueAtMillis
                if (due != null && due > now && !item.isDone) {
                    // Reschedule safely (handles Android 12+ restrictions)
                    AlarmScheduler.schedule(appContext, item)
                }
            }
        }
    }
}
