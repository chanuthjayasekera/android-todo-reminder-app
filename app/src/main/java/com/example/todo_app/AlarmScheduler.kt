package com.example.todo_app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object AlarmScheduler {

    private const val REQ_PREFIX = 7000
    private const val ACTION_TASK_ALARM = "com.example.todo_app.ALARM_TASK"

    private fun requestCode(id: String): Int {
        return REQ_PREFIX + ((id.hashCode() and 0x7fffffff) % 100000)
    }

    fun schedule(context: Context, item: TodoItem) {
        val due = item.dueAtMillis ?: return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(context, item, createIfMissing = true) ?: return

        // Don't schedule past times
        if (due <= System.currentTimeMillis()) return

        // Android 12+ exact alarm restrictions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            // fallback to inexact (still works, no crash)
            am.set(AlarmManager.RTC_WAKEUP, due, pi)
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, due, pi)
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, due, pi)
            }
        } catch (_: SecurityException) {
            // fallback if exact not allowed
            am.set(AlarmManager.RTC_WAKEUP, due, pi)
        }
    }

    fun cancel(context: Context, item: TodoItem) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(context, item, createIfMissing = false) ?: return
        am.cancel(pi)
        pi.cancel()
    }

    private fun pendingIntent(context: Context, item: TodoItem, createIfMissing: Boolean): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TASK_ALARM
            putExtra(AlarmReceiver.EXTRA_TASK_ID, item.id)
            putExtra(AlarmReceiver.EXTRA_TASK_TEXT, item.text) // ✅ key fixed
        }

        val flagsBase =
            (if (createIfMissing) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE) or
                    (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)

        return PendingIntent.getBroadcast(
            context,
            requestCode(item.id),
            intent,
            flagsBase
        )
    }
}
