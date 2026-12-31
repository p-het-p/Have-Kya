package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.ScheduleOverrides
import com.example.data.StudentProfile
import com.example.data.TimetableCatalog
import com.example.data.TimetableDataSource
import com.example.data.UserPreferencesRepository
import com.example.domain.ScheduleResolver
import com.example.widget.NextClassWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Reschedules class reminders and home-screen widget boundary refreshes on
 * device reboot, clock/timezone changes, or widget boundary alarm fires.
 */
class TimetableSystemReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val isSupported = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == ACTION_WIDGET_BOUNDARY_REFRESH
    if (!isSupported) return

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repo = UserPreferencesRepository(context)
        repo.migrateIfNeeded()
        val (profile, overrides, prefs) = repo.readSnapshot()
        val catalog = runCatching { TimetableDataSource().loadFromAssets(context) }.getOrNull()
        val pruned = ScheduleResolver.pruneExpiredOverrides(overrides)
        if (pruned != overrides) {
          repo.updateOverrides { ScheduleResolver.pruneExpiredOverrides(it) }
        }
        NextClassWidgetProvider.requestRefresh(context)
        if (catalog != null && profile.onboardingCompleted) {
          if (action != ACTION_WIDGET_BOUNDARY_REFRESH) {
            ClassReminderScheduler.reschedule(context, catalog, profile, pruned, prefs)
          } else {
            ClassReminderScheduler.updateOngoingRoomNotification(context, catalog, profile, pruned, prefs)
          }
          WidgetBoundaryScheduler.scheduleNext(context, catalog, profile, pruned)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val ACTION_WIDGET_BOUNDARY_REFRESH = "com.example.action.WIDGET_BOUNDARY_REFRESH"
  }
}

object WidgetBoundaryScheduler {
  private const val REQUEST_CODE = 8841

  fun scheduleNext(
    context: Context,
    catalog: TimetableCatalog,
    profile: StudentProfile,
    overrides: ScheduleOverrides
  ) {
    val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
    val intent = Intent(context, TimetableSystemReceiver::class.java).apply {
      action = TimetableSystemReceiver.ACTION_WIDGET_BOUNDARY_REFRESH
    }
    val pending = PendingIntent.getBroadcast(
      context,
      REQUEST_CODE,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarmManager.cancel(pending)

    val nextMillis = ScheduleResolver.nextWidgetBoundaryMillis(catalog, profile, overrides) ?: return
    if (ClassReminderScheduler.canUseExactAlarms(context)) {
      try {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMillis, pending)
        return
      } catch (_: SecurityException) {
        // Fall through to inexact alarm if exact alarm permission was revoked.
      }
    }
    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMillis, pending)
  }

  fun cancel(context: Context) {
    val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
    val intent = Intent(context, TimetableSystemReceiver::class.java).apply {
      action = TimetableSystemReceiver.ACTION_WIDGET_BOUNDARY_REFRESH
    }
    val pending = PendingIntent.getBroadcast(
      context,
      REQUEST_CODE,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    ) ?: return
    alarmManager.cancel(pending)
    pending.cancel()
  }
}
