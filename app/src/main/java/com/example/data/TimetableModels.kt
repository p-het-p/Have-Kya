package com.example.data

import com.squareup.moshi.JsonClass

enum class DayOfWeekKey(val code: String, val shortName: String, val fullName: String, val order: Int) {
  MON("MON", "Mon", "Monday", 1),
  TUE("TUE", "Tue", "Tuesday", 2),
  WED("WED", "Wed", "Wednesday", 3),
  THU("THU", "Thu", "Thursday", 4),
  FRI("FRI", "Fri", "Friday", 5);

  fun nextCollegeDay(): DayOfWeekKey = when (this) {
    MON -> TUE
    TUE -> WED
    WED -> THU
    THU -> FRI
    FRI -> MON
  }

  companion object {
    fun fromCode(code: String): DayOfWeekKey =
      entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) } ?: MON
  }
}

enum class Division(val code: String) {
  A("A"), B("B"), C("C"), D("D");

  companion object {
    fun fromCode(code: String): Division =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: A
  }
}

enum class ElectiveA(val key: String, val code: String, val fullName: String, val shortTag: String) {
  MAD("MAD", "CE0628", "Mobile Application Development", "DE-II"),
  AJT("AJT", "CE0618", "Advanced Java Technology", ""),
  ADF("ADF", "CE0619", "Advance .Net Framework", "");

  companion object {
    fun fromKey(key: String): ElectiveA =
      entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: AJT
  }
}

enum class ElectiveB(val key: String, val code: String, val fullName: String, val shortTag: String) {
  IOT("IOT", "CE0622", "Internet of Things", "DE-III"),
  DIS("DIS", "CE0633", "Distributed Systems", "DE-III");

  companion object {
    fun fromKey(key: String): ElectiveB =
      entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: IOT
  }
}

enum class ClassType(val label: String) {
  LECTURE("Lecture"),
  PRACTICAL("Practical"),
  TUTORIAL("Tutorial"),
  MINOR("Minor"),
  RECESS("Recess"),
  LIBRARY("Library"),
  FREE("Free")
}

enum class BlockCategory {
  CORE, ELECTIVE, MINOR, MINOR_PLACEHOLDER, RECESS, LIBRARY, FREE
}

enum class WeekViewMode { AGENDA, GRID }

enum class ThemeMode(val storageValue: String, val label: String) {
  SYSTEM("SYSTEM", "System"),
  LIGHT("LIGHT", "Light"),
  DARK("DARK", "Dark");

  companion object {
    fun fromStorage(raw: String?, legacyDarkTheme: Boolean? = null): ThemeMode {
      val matched = entries.firstOrNull { it.storageValue.equals(raw, ignoreCase = true) }
      if (matched != null) return matched
      if (legacyDarkTheme == true) return DARK
      return SYSTEM
    }
  }
}

enum class AppIconStyle(val storageValue: String, val label: String) {
  DARK("DARK", "Dark"),
  LIGHT("LIGHT", "Light");

  companion object {
    fun fromStorage(raw: String?): AppIconStyle =
      entries.firstOrNull { it.storageValue.equals(raw, ignoreCase = true) } ?: DARK
  }
}

@JsonClass(generateAdapter = true)
data class TimetableMetaJson(
  val institution: String,
  val university: String,
  val program: String,
  val semester: String,
  val term: String,
  val periods: List<PeriodSlotJson>,
  val subjects: List<SubjectJson>,
  val teachers: List<TeacherJson>,
  val auditNotes: List<AuditNoteJson>
)

@JsonClass(generateAdapter = true)
data class PeriodSlotJson(
  val number: Int,
  val start: String,
  val end: String
)

@JsonClass(generateAdapter = true)
data class SubjectJson(
  val key: String,
  val code: String,
  val name: String,
  val tag: String,
  val category: String
)

@JsonClass(generateAdapter = true)
data class TeacherJson(
  val code: String,
  val name: String,
  val roleHint: String
)

@JsonClass(generateAdapter = true)
data class AuditNoteJson(
  val title: String,
  val detail: String
)

@JsonClass(generateAdapter = true)
data class CoreTimetableJson(
  val rows: List<CoreRowJson>
)

@JsonClass(generateAdapter = true)
data class CoreRowJson(
  val day: String,
  val period: Int,
  val divs: String,
  val subject: String,
  val sec: String,
  val batch: String,
  val teacher: String,
  val room: String
)

@JsonClass(generateAdapter = true)
data class MinorTracksJson(
  val tracks: List<MinorTrackJson>
)

@JsonClass(generateAdapter = true)
data class MinorTrackJson(
  val number: Int,
  val name: String,
  val statusNote: String,
  val requiresLabBatch: Boolean,
  val subjects: List<MinorSubjectJson>
)

@JsonClass(generateAdapter = true)
data class MinorSubjectJson(
  val code: String,
  val name: String,
  val coordinator: String,
  val note: String,
  val sections: List<MinorSectionJson>
)

@JsonClass(generateAdapter = true)
data class MinorSectionJson(
  val label: String,
  val branches: String,
  val isCe: Boolean,
  val faculty: String,
  val labB1Faculty: String,
  val labB2Faculty: String,
  val slots: List<MinorSlotJson>
)

@JsonClass(generateAdapter = true)
data class MinorSlotJson(
  val day: String,
  val start: String,
  val end: String,
  val room: String,
  val kind: String
)

data class PeriodSlot(
  val number: Int,
  val start: String,
  val end: String,
  val startMinutes: Int,
  val endMinutes: Int
)

data class TimetableCatalog(
  val meta: TimetableMetaJson,
  val periods: List<PeriodSlot>,
  val periodByNumber: Map<Int, PeriodSlot>,
  val subjectsByKey: Map<String, SubjectJson>,
  val teachersByCode: Map<String, TeacherJson>,
  val coreRows: List<CoreRowJson>,
  val minorTracks: List<MinorTrackJson>
)

data class StudentProfile(
  val onboardingCompleted: Boolean = false,
  val division: Division = Division.A,
  val divisionBatch: Int = 1,
  val electiveA: ElectiveA = ElectiveA.AJT,
  val electiveB: ElectiveB = ElectiveB.IOT,
  val electiveABatch: Int = 1,
  val electiveBBatch: Int = 1,
  val disSectionForDivD: String = "S1",
  val minorTrackNumber: Int? = null,
  val roboticsLabBatch: String = "B1",
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val darkTheme: Boolean = false,
  val dynamicColorEnabled: Boolean = false,
  val appIconStyle: AppIconStyle = AppIconStyle.DARK
) {
  val divisionBatchCode: String get() = "${division.code}$divisionBatch"

  fun derivedMadSection(): String = when (division) {
    Division.A, Division.D -> "S1"
    Division.B, Division.C -> "S2"
  }

  fun resolvedDisSection(): String = when (division) {
    Division.A -> "S1"
    Division.B -> "S2"
    Division.C -> "S3"
    Division.D -> if (disSectionForDivD == "S3") "S3" else "S1"
  }

  fun electiveASectionOrDash(): String =
    if (electiveA == ElectiveA.MAD) derivedMadSection() else "-"

  fun electiveBSectionOrDash(): String =
    if (electiveB == ElectiveB.DIS) resolvedDisSection() else "-"
}

data class OnboardingDraft(
  val division: Division? = null,
  val divisionBatch: Int? = null,
  val electiveA: ElectiveA? = null,
  val electiveABatch: Int? = null,
  val electiveB: ElectiveB? = null,
  val disSectionForDivD: String? = null,
  val electiveBBatch: Int? = null,
  val minorTrackSelected: Boolean = false,
  val minorTrackNumber: Int? = null,
  val roboticsLabBatch: String? = null
) {
  fun toPartialProfile(base: StudentProfile = StudentProfile()): StudentProfile = base.copy(
    division = division ?: base.division,
    divisionBatch = divisionBatch ?: base.divisionBatch,
    electiveA = electiveA ?: base.electiveA,
    electiveABatch = electiveABatch ?: base.electiveABatch,
    electiveB = electiveB ?: base.electiveB,
    disSectionForDivD = disSectionForDivD ?: base.disSectionForDivD,
    electiveBBatch = electiveBBatch ?: base.electiveBBatch,
    minorTrackNumber = if (minorTrackSelected) minorTrackNumber else null,
    roboticsLabBatch = roboticsLabBatch ?: base.roboticsLabBatch
  )

  fun toStudentProfile(
    base: StudentProfile = StudentProfile(),
    requiresElectiveABatch: Boolean = true,
    requiresElectiveBBatch: Boolean = true,
    requiresRoboticsBatch: Boolean = false
  ): StudentProfile? {
    val div = division ?: return null
    val divBatch = divisionBatch ?: return null
    val elA = electiveA ?: return null
    val elB = electiveB ?: return null
    if (requiresElectiveABatch && electiveABatch == null) return null
    if (div == Division.D && elB == ElectiveB.DIS && disSectionForDivD == null) return null
    if (requiresElectiveBBatch && electiveBBatch == null) return null
    if (!minorTrackSelected) return null
    if (requiresRoboticsBatch && roboticsLabBatch == null) return null

    return base.copy(
      onboardingCompleted = true,
      division = div,
      divisionBatch = divBatch.coerceIn(1, 2),
      electiveA = elA,
      electiveABatch = (electiveABatch ?: 1).coerceIn(1, 2),
      electiveB = elB,
      disSectionForDivD = disSectionForDivD ?: "S1",
      electiveBBatch = (electiveBBatch ?: 1).coerceIn(1, 2),
      minorTrackNumber = minorTrackNumber,
      roboticsLabBatch = roboticsLabBatch ?: "B1"
    )
  }

  companion object {
    fun fromProfile(profile: StudentProfile): OnboardingDraft = OnboardingDraft(
      division = profile.division,
      divisionBatch = profile.divisionBatch,
      electiveA = profile.electiveA,
      electiveABatch = profile.electiveABatch,
      electiveB = profile.electiveB,
      disSectionForDivD = if (profile.division == Division.D && profile.electiveB == ElectiveB.DIS) {
        profile.disSectionForDivD
      } else null,
      electiveBBatch = profile.electiveBBatch,
      minorTrackSelected = true,
      minorTrackNumber = profile.minorTrackNumber,
      roboticsLabBatch = profile.roboticsLabBatch
    )
  }
}

data class ScheduleBlock(
  val id: String,
  val day: DayOfWeekKey,
  val subjectKey: String,
  val title: String,
  val subjectCode: String,
  val classType: ClassType,
  val category: BlockCategory,
  val startMinutes: Int,
  val endMinutes: Int,
  val periodNumbers: List<Int>,
  val fullTeacherName: String,
  val roomRaw: String,
  val roomDisplay: String,
  val isSplitRoom: Boolean,
  val batchLabel: String,
  val sectionLabel: String,
  val notes: List<String> = emptyList(),
  val hasClash: Boolean = false,
  val clashWith: List<String> = emptyList(),
  val sourceOrigin: String = "",
  val overrideKey: String = id,
  val personalNote: String = "",
  val isCanceled: Boolean = false,
  val isMovedRoom: Boolean = false,
  val hasCustomMinorRoom: Boolean = false,
  val originalRoomDisplay: String = roomDisplay,
  val overrideDateIso: String = "",
  val overrideDateLabel: String = ""
) {
  val durationMinutes: Int get() = (endMinutes - startMinutes).coerceAtLeast(0)
  val startTimeText: String get() = TimeFormatters.formatMinutes(startMinutes)
  val endTimeText: String get() = TimeFormatters.formatMinutes(endMinutes)
  val timeRangeText: String get() = "$startTimeText–$endTimeText"
  val periodSpanText: String get() = when {
    periodNumbers.isEmpty() -> ""
    periodNumbers.size == 1 -> "Period ${periodNumbers.first()}"
    else -> "Periods ${periodNumbers.first()}–${periodNumbers.last()}"
  }
}

data class UnannouncedMinorItem(
  val code: String,
  val name: String,
  val coordinator: String,
  val note: String
)

data class SimulatedMoment(
  val isWeekend: Boolean = false,
  val weekendLabel: String = "Saturday",
  val day: DayOfWeekKey = DayOfWeekKey.MON,
  val minutesOfDay: Int = 9 * 60 + 20
) {
  val displayLabel: String get() {
    val dayText = if (isWeekend) weekendLabel else day.shortName
    return "$dayText ${TimeFormatters.formatMinutes(minutesOfDay)}"
  }
}

sealed class HeroStatus {
  data class InClass(
    val current: ScheduleBlock,
    val minutesLeft: Int,
    val progress: Float,
    val next: ScheduleBlock?
  ) : HeroStatus()

  data class Upcoming(
    val next: ScheduleBlock,
    val minutesUntil: Int,
    val currentFreeBlock: ScheduleBlock?
  ) : HeroStatus()

  data class NextDayPreview(
    val targetDay: DayOfWeekKey,
    val reason: String,
    val firstClass: ScheduleBlock?
  ) : HeroStatus()

  data class DayOff(
    val dateIso: String,
    val dateLabel: String,
    val nextCollegeDay: DayOfWeekKey,
    val nextFirstClass: ScheduleBlock?
  ) : HeroStatus()
}

data class TodaySnapshot(
  val shownDay: DayOfWeekKey,
  val isShowingNextDay: Boolean,
  val rolloverLabel: String?,
  val currentMinutes: Int,
  val heroStatus: HeroStatus,
  val blocks: List<ScheduleBlock>,
  val clashCount: Int,
  val unannouncedMinors: List<UnannouncedMinorItem>,
  val shownDateIso: String = "",
  val shownDateLabel: String = "",
  val isDayOff: Boolean = false
)

object TimeFormatters {
  fun parseMinutes(hhMm: String): Int {
    val parts = hhMm.trim().split(":")
    if (parts.size != 2) return 0
    val h = parts[0].toIntOrNull() ?: 0
    val m = parts[1].toIntOrNull() ?: 0
    return h * 60 + m
  }

  fun formatMinutes(totalMinutes: Int): String {
    val clamped = totalMinutes.coerceIn(0, 24 * 60 - 1)
    val h = clamped / 60
    val m = clamped % 60
    return "%02d:%02d".format(h, m)
  }

  fun formatDuration(minutes: Int): String {
    if (minutes < 60) return "$minutes min"
    val h = minutes / 60
    val m = minutes % 60
    return if (m == 0) "${h} hr" else "${h} hr ${m} min"
  }

  fun formatCountdown(minutes: Int): String = when {
    minutes <= 0 -> "Starting now"
    minutes < 60 -> "In $minutes min"
    minutes % 60 == 0 -> "In ${minutes / 60} hr"
    else -> "In ${minutes / 60} hr ${minutes % 60} min"
  }
}
