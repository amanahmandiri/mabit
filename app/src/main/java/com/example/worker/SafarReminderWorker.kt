package com.example.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppSettingsEntity
import com.example.data.local.QasmDatabase
import com.example.util.DateUtils
import java.util.Calendar
import java.util.concurrent.TimeUnit

class SafarReminderWorker(
    private val appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        ensureNotificationChannel(appContext)

        // Android 13+ runtime permission guard
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val db = QasmDatabase.getInstance(appContext)
        val reminderSoundEnabled = db.appSettingsDao().getSettings()?.reminderSoundEnabled ?: true
        val partners = db.partnerDao().getAll().associateBy { it.id }
        val turns = db.scheduleTurnDao().getAll()
        val anchorEpoch = DateUtils.ROTATION_START_JAN_2027.toEpochDay()
        val nextTurn = turns.firstOrNull {
            it.startDateEpochDay >= anchorEpoch &&
                it.status != com.example.data.local.ScheduleTurnEntity.TURN_STATUS_POSTPONED
        }

        val city = nextTurn?.let { partners[it.partnerId]?.city } ?: "Tujuan Berikutnya"
        val dateText = nextTurn?.let {
            DateUtils.formatDateRangeId(it.startDateEpochDay, it.endDateEpochDay)
        } ?: "Akhir pekan ini"
        val departure = nextTurn?.departureTime ?: "16:30 WIB"

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val channelId = if (reminderSoundEnabled) SOUND_CHANNEL_ID else SILENT_CHANNEL_ID
        val notificationBuilder = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle("Pengingat Giliran Qasm: $city")
            .setContentText("$dateText • Pamit Jumat $departure. Pastikan checklist adab pamit siap.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Jadwal akhir pekan menuju $city ($dateText), keberangkatan Jumat $departure. " +
                        "Jangan lupa selesaikan checklist nafkah, pamit hangat, dan doa safar."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O && reminderSoundEnabled) {
            notificationBuilder.setSound(Settings.System.DEFAULT_NOTIFICATION_URI)
        }

        NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notificationBuilder.build())
        return Result.success()
    }

    companion object {
        const val SOUND_CHANNEL_ID = "qasm_safar_reminder_sound_v2"
        const val SILENT_CHANNEL_ID = "qasm_safar_reminder_silent_v2"
        const val NOTIFICATION_ID = 2027
        const val PERIODIC_WORK_NAME = "qasm_weekly_safar_reminder"
        const val TEST_WORK_NAME = "qasm_test_safar_reminder"

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val sound = NotificationChannel(
                    SOUND_CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                    setSound(
                        Settings.System.DEFAULT_NOTIFICATION_URI,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                }
                val silent = NotificationChannel(
                    SILENT_CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                    setSound(null, null)
                }
                manager.createNotificationChannels(listOf(sound, silent))
            }
        }
    }
}

object SafarReminderScheduler {
    fun scheduleWeeklyReminder(context: Context, enabled: Boolean, preset: String) {
        val workManager = WorkManager.getInstance(context)
        if (!enabled) {
            workManager.cancelUniqueWork(SafarReminderWorker.PERIODIC_WORK_NAME)
            return
        }
        val initialDelayMs = computeInitialDelayMillis(preset)
        val request = PeriodicWorkRequestBuilder<SafarReminderWorker>(7, TimeUnit.DAYS)
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniquePeriodicWork(
            SafarReminderWorker.PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun sendTestReminderNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<SafarReminderWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            SafarReminderWorker.TEST_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    private fun computeInitialDelayMillis(preset: String): Long {
        val (targetDay, targetHour) = when (preset) {
            AppSettingsEntity.REMINDER_THURSDAY_EVENING -> Calendar.THURSDAY to 19
            AppSettingsEntity.REMINDER_FRIDAY_NOON -> Calendar.FRIDAY to 13
            else -> Calendar.FRIDAY to 8
        }
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, targetDay)
            set(Calendar.HOUR_OF_DAY, targetHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 7)
            }
        }
        return (next.timeInMillis - now.timeInMillis).coerceAtLeast(TimeUnit.MINUTES.toMillis(1))
    }

    fun presetLabel(preset: String): String = when (preset) {
        AppSettingsEntity.REMINDER_THURSDAY_EVENING -> "Kamis Malam, 19:00 WIB"
        AppSettingsEntity.REMINDER_FRIDAY_NOON -> "Jumat Siang, 13:00 WIB"
        else -> "Jumat Pagi, 08:00 WIB"
    }
}
