package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppIconStyle
import com.example.data.BlockCategory
import com.example.data.DayOfWeekKey
import com.example.data.HeroStatus
import com.example.data.NotificationPrefs
import com.example.data.ScheduleBlock
import com.example.data.ScheduleOverrides
import com.example.data.StudentProfile
import com.example.data.TimeFormatters
import com.example.data.TimetableCatalog
import com.example.domain.ScheduleResolver
import java.util.Calendar

object ClassReminderScheduler {

  private const val MAX_REQUEST_CODES = 160
  private const val BASE_REQUEST_CODE = 4200

  fun canUseExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
    return alarmManager.canScheduleExactAlarms()
  }

  fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
      data = Uri.parse("package:${context.packageName}")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }

  fun formatEndOfDaySummary(nextDay: DayOfWeekKey, nextFirst: ScheduleBlock?): String {
    return if (nextFirst != null) {
      "${nextDay.fullName} · ${nextFirst.startTimeText} ${nextFirst.title} (${nextFirst.roomDisplay})"
    } else {
      "No early classes on ${nextDay.fullName}. Enjoy your evening."
    }
  }

  fun reschedule(
    context: Context,
    catalog: TimetableCatalog,
    profile: StudentProfile,
    overrides: ScheduleOverrides,
    prefs: NotificationPrefs
  ) {
    ClassReminderReceiver.ensureChannels(context)
    cancelAll(context)
    val effectiveOverrides = ScheduleResolver.pruneExpiredOverrides(overrides)
    updateOngoingRoomNotification(context, catalog, profile, effectiveOverrides, prefs)

    if (!prefs.classAlertsEnabled && !prefs.quietSummaryEnabled) return

    val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
    val useExact = canUseExactAlarms(context)
    val leadMin = NotificationPrefs.normalizeLeadTime(prefs.leadTimeMinutes)
    val nowMillis = System.currentTimeMillis()
    var code = BASE_REQUEST_CODE

    for (dayOffset in 0..6) {
      val cal = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, dayOffset)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
      val dayKey = ScheduleResolver.dayOfWeekKeyFromCalendar(cal) ?: continue
      val dateIso = ScheduleResolver.formatIsoDate(cal)
      if (dateIso in effectiveOverrides.dayOffDates || dateIso in effectiveOverrides.mutedAlertDates) {
        continue
      }
      val blocks = ScheduleResolver.resolveDay(catalog, profile, dayKey, effectiveOverrides, dateIso)

      // 1. Custom lead-time class reminders
      if (prefs.classAlertsEnabled) {
        blocks
          .filter {
            it.category != BlockCategory.FREE &&
              it.category != BlockCategory.RECESS &&
              !it.isCanceled
          }
          .forEach { block ->
            if (code >= BASE_REQUEST_CODE + MAX_REQUEST_CODES) return@forEach
            val triggerMin = (block.startMinutes - leadMin).coerceAtLeast(0)
            val triggerCal = (cal.clone() as Calendar).apply {
              set(Calendar.HOUR_OF_DAY, triggerMin / 60)
              set(Calendar.MINUTE, triggerMin % 60)
            }
            if (triggerCal.timeInMillis > nowMillis + 5_000L) {
              val teacherPart = if (block.fullTeacherName != "-" && block.fullTeacherName.isNotBlank()) {
                " · ${block.fullTeacherName}"
              } else ""
              val notePart = if (block.personalNote.isNotBlank()) "\nNote: ${block.personalNote}" else ""
              scheduleOne(
                context = context,
                alarmManager = alarmManager,
                requestCode = code++,
                triggerAtMillis = triggerCal.timeInMillis,
                channelId = ClassReminderReceiver.CHANNEL_CLASS_ALERTS,
                title = "In $leadMin min · ${block.title}",
                body = "${block.startTimeText} · ${block.roomDisplay}$teacherPart$notePart",
                useExact = useExact,
                iconStyle = profile.appIconStyle
              )
            }
          }
      }

      // 2. Quiet recess & end-of-day summary alerts
      if (prefs.quietSummaryEnabled) {
        val recess = blocks.firstOrNull { it.category == BlockCategory.RECESS }
        if (recess != null && code < BASE_REQUEST_CODE + MAX_REQUEST_CODES) {
          val recessCal = (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, recess.startMinutes / 60)
            set(Calendar.MINUTE, recess.startMinutes % 60)
          }
          if (recessCal.timeInMillis > nowMillis + 5_000L) {
            val afterRecess = blocks.firstOrNull {
              it.category != BlockCategory.FREE &&
                it.category != BlockCategory.RECESS &&
                !it.isCanceled &&
                it.startMinutes >= recess.endMinutes
            }
            val body = if (afterRecess != null) {
              "Next after recess: ${afterRecess.startTimeText} ${afterRecess.title} (${afterRecess.roomDisplay})"
            } else {
              "No more classes after recess."
            }
            scheduleOne(
              context = context,
              alarmManager = alarmManager,
              requestCode = code++,
              triggerAtMillis = recessCal.timeInMillis,
              channelId = ClassReminderReceiver.CHANNEL_QUIET_SUMMARY,
              title = "Recess break · ${recess.timeRangeText}",
              body = body,
              useExact = useExact,
              iconStyle = profile.appIconStyle
            )
          }
        }

        val lastEnd = blocks
          .filter { it.category != BlockCategory.FREE && !it.isCanceled }
          .maxOfOrNull { it.endMinutes }
        if (lastEnd != null && code < BASE_REQUEST_CODE + MAX_REQUEST_CODES) {
          val eodCal = (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, lastEnd / 60)
            set(Calendar.MINUTE, lastEnd % 60)
          }
          if (eodCal.timeInMillis > nowMillis + 5_000L) {
            val (nextDay, nextDateIso) = ScheduleResolver.nextActiveCollegeDate(
              cal,
              effectiveOverrides.dayOffDates,
              startOffsetDays = 1
            )
            val nextFirst = ScheduleResolver.resolveDay(
              catalog,
              profile,
              nextDay,
              effectiveOverrides,
              nextDateIso
            ).firstOrNull {
              it.category != BlockCategory.FREE &&
                it.category != BlockCategory.RECESS &&
                !it.isCanceled
            }
            val body = formatEndOfDaySummary(nextDay, nextFirst)
            scheduleOne(
              context = context,
              alarmManager = alarmManager,
              requestCode = code++,
              triggerAtMillis = eodCal.timeInMillis,
              channelId = ClassReminderReceiver.CHANNEL_QUIET_SUMMARY,
              title = "Done for ${dayKey.fullName}",
              body = body,
              useExact = useExact,
              iconStyle = profile.appIconStyle
            )
          }
        }
      }
    }
  }

  fun updateOngoingRoomNotification(
    context: Context,
    catalog: TimetableCatalog,
    profile: StudentProfile,
    overrides: ScheduleOverrides,
    prefs: NotificationPrefs
  ) {
    ClassReminderReceiver.ensureChannels(context)
    val manager = NotificationManagerCompat.from(context)
    val todayIso = ScheduleResolver.formatIsoDate()
    val shouldShow = prefs.ongoingRoomAlertEnabled &&
      profile.onboardingCompleted &&
      todayIso !in overrides.dayOffDates &&
      todayIso !in overrides.mutedAlertDates

    if (!shouldShow) {
      runCatching { manager.cancel(ClassReminderReceiver.ONGOING_NOTIFICATION_ID) }
      return
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    val snap = ScheduleResolver.computeTodaySnapshot(catalog, profile, null, overrides)
    val pair: Pair<String, String>? = when (val hero = snap.heroStatus) {
      is HeroStatus.InClass -> {
        val c = hero.current
        val nextPart = hero.next?.let { " · Next ${it.startTimeText} ${it.roomDisplay}" }.orEmpty()
        "${c.roomDisplay} · ${c.title}" to "In progress · ${hero.minutesLeft} min left$nextPart"
      }
      is HeroStatus.Upcoming -> {
        val n = hero.next
        "${n.roomDisplay} · ${n.title}" to "${TimeFormatters.formatCountdown(hero.minutesUntil)} · ${n.timeRangeText}"
      }
      is HeroStatus.NextDayPreview, is HeroStatus.DayOff -> null
    }

    if (pair == null) {
      runCatching { manager.cancel(ClassReminderReceiver.ONGOING_NOTIFICATION_ID) }
      return
    }

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingOpen = PendingIntent.getActivity(
      context,
      ClassReminderReceiver.ONGOING_NOTIFICATION_ID,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, ClassReminderReceiver.CHANNEL_ONGOING_CLASS)
      .setSmallIcon(R.drawable.ic_stat_timetable)
      .setLargeIcon(ClassReminderReceiver.buildLargeIcon(context, profile.appIconStyle))
      .setColor(ClassReminderReceiver.NOTIFICATION_ACCENT_COLOR)
      .setContentTitle(pair.first)
      .setContentText(pair.second)
      .setContentIntent(pendingOpen)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .build()

    runCatching { manager.notify(ClassReminderReceiver.ONGOING_NOTIFICATION_ID, notification) }
  }

  private fun scheduleOne(
    context: Context,
    alarmManager: AlarmManager,
    requestCode: Int,
    triggerAtMillis: Long,
    channelId: String,
    title: String,
    body: String,
    useExact: Boolean,
    iconStyle: AppIconStyle = AppIconStyle.DARK
  ) {
    val intent = Intent(context, ClassReminderReceiver::class.java).apply {
      putExtra(ClassReminderReceiver.EXTRA_TITLE, title)
      putExtra(ClassReminderReceiver.EXTRA_BODY, body)
      putExtra(ClassReminderReceiver.EXTRA_CHANNEL_ID, channelId)
      putExtra(ClassReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
      putExtra(ClassReminderReceiver.EXTRA_ICON_STYLE, iconStyle.storageValue)
    }
    val pending = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    if (useExact) {
      try {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        return
      } catch (_: SecurityException) {
        // Exact alarm permission revoked concurrently; fall through to inexact alarm.
      }
    }
    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
  }

  fun cancelAll(context: Context) {
    runCatching {
      NotificationManagerCompat.from(context).cancel(ClassReminderReceiver.ONGOING_NOTIFICATION_ID)
    }
    val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
    for (code in BASE_REQUEST_CODE until BASE_REQUEST_CODE + MAX_REQUEST_CODES) {
      val intent = Intent(context, ClassReminderReceiver::class.java)
      val pending = PendingIntent.getBroadcast(
        context,
        code,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
      )
      if (pending != null) {
        alarmManager.cancel(pending)
        pending.cancel()
      }
    }
  }

  fun sendTestAlert(
    context: Context,
    title: String,
    body: String,
    iconStyle: AppIconStyle = AppIconStyle.DARK
  ) {
    val intent = Intent(context, ClassReminderReceiver::class.java).apply {
      putExtra(ClassReminderReceiver.EXTRA_TITLE, title)
      putExtra(ClassReminderReceiver.EXTRA_BODY, body)
      putExtra(ClassReminderReceiver.EXTRA_CHANNEL_ID, ClassReminderReceiver.CHANNEL_CLASS_ALERTS)
      putExtra(ClassReminderReceiver.EXTRA_NOTIFICATION_ID, 9999)
      putExtra(ClassReminderReceiver.EXTRA_IS_TEST, true)
      putExtra(ClassReminderReceiver.EXTRA_ICON_STYLE, iconStyle.storageValue)
    }
    ClassReminderReceiver().onReceive(context, intent)
  }
}
