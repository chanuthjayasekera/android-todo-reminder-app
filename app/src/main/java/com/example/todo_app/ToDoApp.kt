package com.example.todo_app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
fun ToDoApp() {
    val context = LocalContext.current
    val appContext = context.applicationContext

    // ✅ Android 13+ notification permission
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* ignore */ }
    )

    LaunchedEffect(Unit) {
        createTodoChannel(appContext)

        // ✅ Only request runtime notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val storage = remember { TodoStorage(appContext) }
    val soundFx = remember { SoundFx(appContext) }

    // ✅ Alarm scheduling is handled inside TodoScreen using AlarmManager (no AlarmScheduler class)
    TodoScreen(
        storage = storage,
        soundFx = soundFx
    )
}

private fun createTodoChannel(ctx: Context) {
    // ✅ Notification channels exist only on Android 8.0+ (API 26+)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channelId = "todo_reminders"

        val channel = NotificationChannel(
            channelId,
            "To-do Reminders",
            NotificationManager.IMPORTANCE_HIGH // loud + heads-up
        ).apply {
            description = "Task reminder notifications"
            enableVibration(true)
        }

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }
}
