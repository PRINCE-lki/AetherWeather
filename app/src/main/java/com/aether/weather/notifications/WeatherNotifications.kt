package com.aether.weather.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aether.weather.AetherApplication
import com.aether.weather.MainActivity
import com.aether.weather.R
import com.aether.weather.domain.model.AppSettings
import com.aether.weather.domain.model.WeatherSnapshot
import com.aether.weather.domain.model.conditionFor
import com.aether.weather.domain.model.formatTemperature
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

object WeatherNotifications {
    const val CHANNEL_ID = "aether_weather_updates"
    private const val NOTIFICATION_ID = 4101
    private const val UNIQUE_WORK = "aether_weather_updates"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notifications_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notifications_channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun show(context: Context, snapshot: WeatherSnapshot, settings: AppSettings) {
        ensureChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val temperature = snapshot.current.temperatureC
            .formatTemperature(settings.tempUnit)
        val feels = snapshot.current.feelsLikeC
            .formatTemperature(settings.tempUnit)
        val high = snapshot.highC.formatTemperature(settings.tempUnit)
        val low = snapshot.lowC.formatTemperature(settings.tempUnit)
        val condition = conditionFor(snapshot.current.weatherCode).label
        val place = snapshot.location.name

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("$place · $temperature")
            .setContentText("$condition  ·  Feels like $feels")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$condition right now. Feels like $feels. Today's range $low – $high.")
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setColor(0xFF7CC7FF.toInt())
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val workManager = WorkManager.getInstance(context)
        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK)
            return
        }
        val request = PeriodicWorkRequestBuilder<WeatherUpdateWorker>(6, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setInitialDelay(20, TimeUnit.MINUTES)
            .build()
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

class NotificationScheduler(private val context: Context) {
    fun setEnabled(enabled: Boolean) = WeatherNotifications.setEnabled(context, enabled)
}

class WeatherUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AetherApplication ?: return Result.failure()
        val container = app.container
        val settings = container.settingsRepository.settings.first()

        if (!settings.notificationsEnabled) return Result.success()
        val location = settings.selectedLocation ?: return Result.success()

        return try {
            val snapshot = container.weatherRepository.load(location, force = true)
            WeatherNotifications.show(applicationContext, snapshot, settings)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
