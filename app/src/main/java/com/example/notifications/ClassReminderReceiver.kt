package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppIconStyle
import com.example.data.TimetableDataSource
import com.example.data.UserPreferencesRepository
import com.example.domain.ScheduleResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ClassReminderReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action == ACTION_MUTE_TODAY) {
      val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
      if (notifId >= 0) {
        runCatching { NotificationManagerCompat.from(context).cancel(notifId) }
      }
      runCatching { NotificationManagerCompat.from(context).cancel(ONGOING_NOTIFICATION_ID) }
      val pendingResult = goAsync()
      CoroutineScope(Dispatchers.IO).launch {
        try {
          val todayIso = ScheduleResolver.formatIsoDate()
          val repo = UserPreferencesRepository(context)
          repo.updateOverrides { cur ->
            ScheduleResolver.pruneExpiredOverrides(
              cur.copy(mutedAlertDates = cur.mutedAlertDates + todayIso)
            )
          }
          val (profile, overrides, prefs) = repo.readSnapshot()
          val catalog = runCatching { TimetableDataSource().loadFromAssets(context) }.getOrNull()
          if (catalog != null && profile.onboardingCompleted) {
            ClassReminderScheduler.reschedule(context, catalog, profile, overrides, prefs)
          }
        } finally {
          pendingResult.finish()
        }
      }
      return
    }

    val title = intent.getStringExtra(EXTRA_TITLE) ?: "Upcoming class"
    val body = intent.getStringExtra(EXTRA_BODY) ?: "Tap to open Have Kya?."
    val channelId = intent.getStringExtra(EXTRA_CHANNEL_ID) ?: CHANNEL_CLASS_ALERTS
    val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, System.currentTimeMillis().toInt())
    val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)
    val iconStyle = AppIconStyle.fromStorage(intent.getStringExtra(EXTRA_ICON_STYLE))

    ensureChannels(context)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingOpen = PendingIntent.getActivity(
      context,
      notificationId,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val builder = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(R.drawable.ic_stat_timetable)
      .setLargeIcon(buildLargeIcon(context, iconStyle))
      .setColor(NOTIFICATION_ACCENT_COLOR)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setContentIntent(pendingOpen)
      .setAutoCancel(true)
      .setPriority(
        if (channelId == CHANNEL_QUIET_SUMMARY) NotificationCompat.PRIORITY_LOW
        else NotificationCompat.PRIORITY_DEFAULT
      )

    if (channelId == CHANNEL_CLASS_ALERTS && !isTest) {
      val muteIntent = Intent(context, ClassReminderReceiver::class.java).apply {
        action = ACTION_MUTE_TODAY
        putExtra(EXTRA_NOTIFICATION_ID, notificationId)
      }
      val pendingMute = PendingIntent.getBroadcast(
        context,
        notificationId + 10_000,
        muteIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      builder.addAction(0, "Mute today", pendingMute)
    }

    runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }

    if (!isTest) {
      val pendingResult = goAsync()
      CoroutineScope(Dispatchers.IO).launch {
        try {
          val repo = UserPreferencesRepository(context)
          val (profile, overrides, prefs) = repo.readSnapshot()
          val catalog = runCatching { TimetableDataSource().loadFromAssets(context) }.getOrNull()
          if (catalog != null && profile.onboardingCompleted) {
            val pruned = ScheduleResolver.pruneExpiredOverrides(overrides)
            ClassReminderScheduler.reschedule(context, catalog, profile, pruned, prefs)
          }
        } finally {
          pendingResult.finish()
        }
      }
    }
  }

  companion object {
    const val ACTION_MUTE_TODAY = "com.example.action.MUTE_TODAY"

    const val CHANNEL_CLASS_ALERTS = "class_reminders"
    const val CHANNEL_QUIET_SUMMARY = "quiet_summaries"
    const val CHANNEL_ONGOING_CLASS = "ongoing_room_status"

    const val ONGOING_NOTIFICATION_ID = 7701

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_CHANNEL_ID = "extra_channel_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_IS_TEST = "extra_is_test"
    const val EXTRA_ICON_STYLE = "extra_icon_style"
    const val NOTIFICATION_ACCENT_COLOR = 0xFFF95218.toInt()

    @Volatile
    private var cachedDarkIcon: Bitmap? = null
    @Volatile
    private var cachedLightIcon: Bitmap? = null

    fun buildLargeIcon(context: Context, iconStyle: AppIconStyle): Bitmap? {
      val existing = if (iconStyle == AppIconStyle.LIGHT) cachedLightIcon else cachedDarkIcon
      if (existing != null && !existing.isRecycled) return existing
      val decoded = runCatching {
        val resId = if (iconStyle == AppIconStyle.LIGHT) {
          R.drawable.app_icon_light
        } else {
          R.drawable.app_icon_dark
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
        BitmapFactory.decodeResource(context.applicationContext.resources, resId, opts)
      }.getOrNull()
      if (decoded != null) {
        if (iconStyle == AppIconStyle.LIGHT) cachedLightIcon = decoded else cachedDarkIcon = decoded
      }
      return decoded
    }

    fun ensureChannels(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val classChannel = NotificationChannel(
          CHANNEL_CLASS_ALERTS,
          "Class reminders",
          NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
          description = "Alerts before each class"
        }
        val quietChannel = NotificationChannel(
          CHANNEL_QUIET_SUMMARY,
          "Quiet summaries",
          NotificationManager.IMPORTANCE_LOW
        ).apply {
          description = "Recess break and evening summary"
        }
        val ongoingChannel = NotificationChannel(
          CHANNEL_ONGOING_CLASS,
          "Current & next room",
          NotificationManager.IMPORTANCE_LOW
        ).apply {
          description = "Quiet ongoing notification showing your current or next room"
          setShowBadge(false)
        }
        manager.createNotificationChannel(classChannel)
        manager.createNotificationChannel(quietChannel)
        manager.createNotificationChannel(ongoingChannel)
      }
    }
  }
}
