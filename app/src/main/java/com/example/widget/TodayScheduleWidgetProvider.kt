package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.BlockCategory
import com.example.data.HeroStatus
import com.example.data.ScheduleBlock
import com.example.data.TimetableDataSource
import com.example.data.UserPreferencesRepository
import com.example.domain.ScheduleResolver
import com.example.notifications.WidgetBoundaryScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TodayScheduleWidgetProvider : AppWidgetProvider() {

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
    private data class RowIds(
      val container: Int,
      val time: Int,
      val title: Int,
      val room: Int
    )

    private val ROWS = listOf(
      RowIds(R.id.widget_row_1, R.id.widget_row_1_time, R.id.widget_row_1_title, R.id.widget_row_1_room),
      RowIds(R.id.widget_row_2, R.id.widget_row_2_time, R.id.widget_row_2_title, R.id.widget_row_2_room),
      RowIds(R.id.widget_row_3, R.id.widget_row_3_time, R.id.widget_row_3_title, R.id.widget_row_3_room),
      RowIds(R.id.widget_row_4, R.id.widget_row_4_time, R.id.widget_row_4_title, R.id.widget_row_4_room)
    )

    fun requestRefresh(context: Context) {
      val manager = AppWidgetManager.getInstance(context) ?: return
      val component = ComponentName(context, TodayScheduleWidgetProvider::class.java)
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
        102,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

      val header: String
      val badge: String
      val itemsToShow: List<ScheduleBlock>
      val activeId: String?
      val emptyText: String

      if (catalog == null || !profile.onboardingCompleted) {
        header = "Have Kya?"
        badge = "Setup"
        itemsToShow = emptyList()
        activeId = null
        emptyText = "Set up your timetable to see today's classes."
        WidgetBoundaryScheduler.cancel(context)
      } else {
        val pruned = ScheduleResolver.pruneExpiredOverrides(overrides)
        val snap = ScheduleResolver.computeTodaySnapshot(catalog, profile, null, pruned)
        WidgetBoundaryScheduler.scheduleNext(context, catalog, profile, pruned)
        val dayLabel = snap.shownDay.fullName
        header = "${profile.divisionBatchCode} · $dayLabel"

        val liveOrUpcoming = if (snap.isShowingNextDay) {
          snap.blocks.filter {
            it.category != BlockCategory.FREE &&
              it.category != BlockCategory.RECESS &&
              !it.isCanceled
          }
        } else {
          snap.blocks.filter { block ->
            !block.isCanceled &&
              block.category != BlockCategory.FREE &&
              (block.category != BlockCategory.RECESS ||
                (snap.currentMinutes >= block.startMinutes && snap.currentMinutes < block.endMinutes)) &&
              block.endMinutes > snap.currentMinutes
          }
        }

        itemsToShow = liveOrUpcoming.take(ROWS.size)
        activeId = when (val hero = snap.heroStatus) {
          is HeroStatus.InClass -> hero.current.id
          is HeroStatus.Upcoming -> hero.next.id
          is HeroStatus.NextDayPreview -> hero.firstClass?.id
          is HeroStatus.DayOff -> null
        }
        badge = when {
          snap.isDayOff -> "Day off"
          itemsToShow.isEmpty() -> "Free"
          snap.isShowingNextDay -> snap.shownDay.shortName
          else -> "${liveOrUpcoming.size} left"
        }
        emptyText = if (snap.isDayOff) {
          "Marked as day off. No classes today."
        } else {
          "No classes on ${snap.shownDay.fullName}."
        }
      }

      val activeTimeColor = ContextCompat.getColor(context, R.color.widget_pill_text)
      val normalTimeColor = ContextCompat.getColor(context, R.color.widget_eyebrow)

      ids.forEach { appWidgetId ->
        val views = RemoteViews(context.packageName, R.layout.widget_today_schedule).apply {
          setTextViewText(R.id.widget_today_header, header)
          setTextViewText(R.id.widget_today_badge, badge)
          setOnClickPendingIntent(R.id.widget_today_root, pendingOpen)

          if (itemsToShow.isEmpty()) {
            setViewVisibility(R.id.widget_today_empty, View.VISIBLE)
            setTextViewText(R.id.widget_today_empty, emptyText)
            ROWS.forEach { row -> setViewVisibility(row.container, View.GONE) }
          } else {
            setViewVisibility(R.id.widget_today_empty, View.GONE)
            ROWS.forEachIndexed { idx, row ->
              val block = itemsToShow.getOrNull(idx)
              if (block == null) {
                setViewVisibility(row.container, View.GONE)
              } else {
                val isHighlighted = block.id == activeId
                setViewVisibility(row.container, View.VISIBLE)
                setTextViewText(row.time, block.startTimeText)
                setTextViewText(row.title, block.title)
                setTextViewText(
                  row.room,
                  if (block.category == BlockCategory.RECESS) "Break" else block.roomDisplay
                )
                setTextColor(row.time, if (isHighlighted) activeTimeColor else normalTimeColor)
                setInt(
                  row.container,
                  "setBackgroundResource",
                  if (isHighlighted) R.drawable.widget_row_active_bg else 0
                )
              }
            }
          }
        }
        manager.updateAppWidget(appWidgetId, views)
      }
    }
  }
}
