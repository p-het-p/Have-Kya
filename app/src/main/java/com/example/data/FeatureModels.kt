package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DayClassOverride(
  val isCanceled: Boolean = false,
  val movedRoom: String = "",
  val appliesToDate: String = ""
)

@JsonClass(generateAdapter = true)
data class ScheduleOverrides(
  val customMinorRooms: Map<String, String> = emptyMap(),
  val classNotes: Map<String, String> = emptyMap(),
  val dayOverrides: Map<String, DayClassOverride> = emptyMap(),
  val dayOffDates: Set<String> = emptySet(),
  val mutedAlertDates: Set<String> = emptySet()
) {
  fun hasAnyOverrides(): Boolean =
    customMinorRooms.isNotEmpty() ||
      classNotes.isNotEmpty() ||
      dayOverrides.isNotEmpty() ||
      dayOffDates.isNotEmpty() ||
      mutedAlertDates.isNotEmpty()

  val noteCount: Int get() = classNotes.size
  val customRoomCount: Int get() = customMinorRooms.size
  val dayOverrideCount: Int get() = dayOverrides.size
  val dayOffCount: Int get() = dayOffDates.size
  val totalEditCount: Int get() = noteCount + customRoomCount + dayOverrideCount + dayOffCount
}

@JsonClass(generateAdapter = true)
data class NotificationPrefs(
  val classAlertsEnabled: Boolean = false,
  val quietSummaryEnabled: Boolean = false,
  val leadTimeMinutes: Int = 10,
  val ongoingRoomAlertEnabled: Boolean = false
) {
  companion object {
    val ALLOWED_LEAD_TIMES = listOf(5, 10, 15)
    fun normalizeLeadTime(minutes: Int): Int =
      if (minutes in ALLOWED_LEAD_TIMES) minutes else 10
  }
}

data class TeacherDirectoryEntry(
  val code: String,
  val name: String,
  val roleHint: String,
  val coreSessions: List<CoreRowJson>,
  val minorNotes: List<String>
)

data class SubjectDirectoryEntry(
  val code: String,
  val key: String,
  val name: String,
  val tag: String,
  val isMinor: Boolean,
  val facultySummary: String,
  val sessionCount: Int,
  val coreSessions: List<CoreRowJson>
)
