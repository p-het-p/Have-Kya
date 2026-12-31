package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.HeroStatus
import com.example.data.TimetableDataSource
import com.example.data.TimeFormatters
import com.example.data.UserPreferencesRepository
import com.example.domain.ScheduleResolver
import com.example.notifications.WidgetBoundaryScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NextClassWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray
  ) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        updateWidgetsNow(context, appWidgetManager, appWidgetIds)
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    fun requestRefresh(context: Context) {
      TodayScheduleWidgetProvider.requestRefresh(context)
      val manager = AppWidgetManager.getInstance(context) ?: return
      val component = ComponentName(context, NextClassWidgetProvider::class.java)
      val ids = manager.getAppWidgetIds(component)
      if (ids.isEmpty()) return
      CoroutineScope(Dispatchers.IO).launch {
        updateWidgetsNow(context, manager, ids)
      }
    }

    private suspend fun updateWidgetsNow(
      context: Context,
      manager: AppWidgetManager,
      ids: IntArray
    ) {
      val repo = UserPreferencesRepository(context)
      val (profile, overrides, _) = repo.readSnapshot()
      val catalog = runCatching { TimetableDataSource().loadFromAssets(context) }.getOrNull()

      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
      val pendingOpen = PendingIntent.getActivity(
        context,
        101,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

      val eyebrow: String
      val badge: String
      val title: String
      val subtitle: String

      if (catalog == null || !profile.onboardingCompleted) {
        eyebrow = "Have Kya?"
        badge = "Setup"
        title = "Set up your timetable"
        subtitle = "Tap to pick division and electives"
        WidgetBoundaryScheduler.cancel(context)
      } else {
        val pruned = ScheduleResolver.pruneExpiredOverrides(overrides)
        val snap = ScheduleResolver.computeTodaySnapshot(catalog, profile, null, pruned)
        WidgetBoundaryScheduler.scheduleNext(context, catalog, profile, pruned)
        eyebrow = "${profile.divisionBatchCode} · ${snap.shownDay.shortName}"
        when (val hero = snap.heroStatus) {
          is HeroStatus.InClass -> {
            val c = hero.current
            badge = "Now · ${hero.minutesLeft} min left"
            title = c.title
            subtitle = "${c.timeRangeText} · ${c.roomDisplay}"
          }
          is HeroStatus.Upcoming -> {
            val n = hero.next
            badge = TimeFormatters.formatCountdown(hero.minutesUntil)
            title = n.title
            subtitle = "${n.timeRangeText} · ${n.roomDisplay}"
          }
          is HeroStatus.NextDayPreview -> {
            val f = hero.firstClass
            badge = hero.targetDay.shortName
            title = f?.title ?: "No classes"
            subtitle = if (f != null) "${f.timeRangeText} · ${f.roomDisplay}" else hero.reason
          }
          is HeroStatus.DayOff -> {
            val f = hero.nextFirstClass
            badge = "Day off"
            title = "No classes today"
            subtitle = if (f != null) {
              "Next ${hero.nextCollegeDay.shortName} · ${f.startTimeText} ${f.roomDisplay}"
            } else {
              "Enjoy the break"
            }
          }
        }
      }

      ids.forEach { appWidgetId ->
        val views = RemoteViews(context.packageName, R.layout.widget_next_class).apply {
          setTextViewText(R.id.widget_eyebrow, eyebrow)
          setTextViewText(R.id.widget_badge, badge)
          setTextViewText(R.id.widget_title, title)
          setTextViewText(R.id.widget_subtitle, subtitle)
          setOnClickPendingIntent(R.id.widget_root, pendingOpen)
        }
        manager.updateAppWidget(appWidgetId, views)
      }
    }
  }
}
