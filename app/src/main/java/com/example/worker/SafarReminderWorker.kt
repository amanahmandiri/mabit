package com.example.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.R.raw.safar_chime
import com.example.data.local.AppSettingsEntity
import com.example.data.local.QasmDatabase
import com.example.util.DateUtils
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay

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
        val settings = db.appSettingsDao().getSettings()
        val reminderSoundEnabled = settings?.reminderSoundEnabled ?: true
        val reminderSoundVolume = settings?.reminderSoundVolume ?: DEFAULT_SOUND_VOLUME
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

        val notification = NotificationCompat.Builder(appContext, REMINDER_CHANNEL_ID)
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
            .setSilent(true)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        if (reminderSoundEnabled && reminderSoundVolume > 0) {
            playReminderSound(city, reminderSoundVolume)
        }
        return Result.success()
    }

    private suspend fun playReminderSound(city: String, volume: Int) {
        val preferences = appContext.getSharedPreferences(SOUND_PREFERENCES, Context.MODE_PRIVATE)
        preferences.edit().putBoolean(STOP_REQUESTED_KEY, false).apply()

        val stopIntent = PendingIntent.getBroadcast(
            appContext,
            STOP_SOUND_REQUEST_CODE,
            Intent(appContext, StopReminderSoundReceiver::class.java).setAction(ACTION_STOP_SOUND),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val foregroundNotification = NotificationCompat.Builder(appContext, PLAYBACK_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Pengingat Safar: $city")
            .setContentText("Bunyi pengingat aktif (maksimal 3 menit)")
            .setOngoing(true)
            .setSilent(true)
            .addAction(android.R.drawable.ic_media_pause, "Hentikan bunyi", stopIntent)
            .build()

        val foregroundInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                PLAYBACK_NOTIFICATION_ID,
                foregroundNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            ForegroundInfo(PLAYBACK_NOTIFICATION_ID, foregroundNotification)
        }
        setForeground(foregroundInfo)

        val player = MediaPlayer.create(appContext, safar_chime)
            ?: throw IllegalStateException("Tidak dapat memuat bunyi pengingat safar.")
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build(),
        )
        val normalizedVolume = volume.coerceIn(0, 100) / 100f
        player.setVolume(normalizedVolume, normalizedVolume)
        player.isLooping = true
        val stopAt = SystemClock.elapsedRealtime() + MAX_SOUND_DURATION_MILLIS
        try {
            player.start()
            while (
                SystemClock.elapsedRealtime() < stopAt &&
                !preferences.getBoolean(STOP_REQUESTED_KEY, false)
            ) {
                delay(SOUND_STOP_POLL_INTERVAL_MILLIS)
            }
        } finally {
            if (player.isPlaying) player.stop()
            player.release()
            NotificationManagerCompat.from(appContext).cancel(PLAYBACK_NOTIFICATION_ID)
        }
    }

    companion object {
        const val REMINDER_CHANNEL_ID = "qasm_safar_reminder_v3"
        const val PLAYBACK_CHANNEL_ID = "qasm_safar_playback_v3"
        const val NOTIFICATION_ID = 2027
        const val PLAYBACK_NOTIFICATION_ID = 2028
        const val PERIODIC_WORK_NAME = "qasm_weekly_safar_reminder"
        const val TEST_WORK_NAME = "qasm_test_safar_reminder"
        const val SOUND_PREFERENCES = "safar_reminder_sound"
        const val STOP_REQUESTED_KEY = "stop_requested"
        const val ACTION_STOP_SOUND = "com.example.action.STOP_REMINDER_SOUND"
        const val DEFAULT_SOUND_VOLUME = 80
        private const val STOP_SOUND_REQUEST_CODE = 1002
        private const val SOUND_STOP_POLL_INTERVAL_MILLIS = 250L
        private val MAX_SOUND_DURATION_MILLIS = TimeUnit.MINUTES.toMillis(3)

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val reminder = NotificationChannel(
                    REMINDER_CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                    setSound(null, null)
                }
                val playback = NotificationChannel(
                    PLAYBACK_CHANNEL_ID,
                    context.getString(R.string.notification_playback_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = context.getString(R.string.notification_playback_channel_desc)
                    setSound(null, null)
                }
                manager.createNotificationChannels(listOf(reminder, playback))
            }
        }
    }
}

class StopReminderSoundReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == SafarReminderWorker.ACTION_STOP_SOUND) {
            context.getSharedPreferences(
                SafarReminderWorker.SOUND_PREFERENCES,
                Context.MODE_PRIVATE,
            ).edit().putBoolean(SafarReminderWorker.STOP_REQUESTED_KEY, true).apply()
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
