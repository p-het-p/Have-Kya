package com.example.domain

import com.example.data.BlockCategory
import com.example.data.ClassType
import com.example.data.CoreRowJson
import com.example.data.DayOfWeekKey
import com.example.data.Division
import com.example.data.HeroStatus
import com.example.data.MinorTrackJson
import com.example.data.ScheduleBlock
import com.example.data.ScheduleOverrides
import com.example.data.SimulatedMoment
import com.example.data.StudentProfile
import com.example.data.SubjectDirectoryEntry
import com.example.data.TeacherDirectoryEntry
import com.example.data.TimeFormatters
import com.example.data.TimetableCatalog
import com.example.data.TodaySnapshot
import com.example.data.UnannouncedMinorItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object ScheduleResolver {

  private fun isoFormatter(): SimpleDateFormat =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

  private fun shortDateFormatter(): SimpleDateFormat =
    SimpleDateFormat("EEE, d MMM", Locale.ENGLISH)

  fun formatIsoDate(cal: Calendar = Calendar.getInstance()): String =
    isoFormatter().format(cal.time)

  fun formatShortDateLabel(isoDate: String): String {
    if (isoDate.isBlank()) return ""
    return runCatching {
      val parsed = isoFormatter().parse(isoDate) ?: return ""
      shortDateFormatter().format(parsed)
    }.getOrDefault("")
  }

  fun dayOfWeekKeyFromCalendar(cal: Calendar): DayOfWeekKey? = when (cal.get(Calendar.DAY_OF_WEEK)) {
    Calendar.MONDAY -> DayOfWeekKey.MON
    Calendar.TUESDAY -> DayOfWeekKey.TUE
    Calendar.WEDNESDAY -> DayOfWeekKey.WED
    Calendar.THURSDAY -> DayOfWeekKey.THU
    Calendar.FRIDAY -> DayOfWeekKey.FRI
    else -> null
  }

  fun nextDateIsoForDay(day: DayOfWeekKey, fromCal: Calendar = Calendar.getInstance()): String {
    val targetDow = when (day) {
      DayOfWeekKey.MON -> Calendar.MONDAY
      DayOfWeekKey.TUE -> Calendar.TUESDAY
      DayOfWeekKey.WED -> Calendar.WEDNESDAY
      DayOfWeekKey.THU -> Calendar.THURSDAY
      DayOfWeekKey.FRI -> Calendar.FRIDAY
    }
    val cursor = fromCal.clone() as Calendar
    cursor.set(Calendar.HOUR_OF_DAY, 12)
    cursor.set(Calendar.MINUTE, 0)
    cursor.set(Calendar.SECOND, 0)
    cursor.set(Calendar.MILLISECOND, 0)
    val diff = (targetDow - cursor.get(Calendar.DAY_OF_WEEK) + 7) % 7
    cursor.add(Calendar.DAY_OF_YEAR, diff)
    return formatIsoDate(cursor)
  }

  fun pruneExpiredOverrides(
    overrides: ScheduleOverrides,
    todayIso: String = formatIsoDate(Calendar.getInstance())
  ): ScheduleOverrides {
    val keptDayOverrides = if (overrides.dayOverrides.isEmpty()) {
      overrides.dayOverrides
    } else {
      overrides.dayOverrides.filterValues { ov ->
        ov.appliesToDate.isNotBlank() && ov.appliesToDate >= todayIso
      }
    }
    val keptDayOffs = overrides.dayOffDates.filter { it.isNotBlank() && it >= todayIso }.toSet()
    val keptMuted = overrides.mutedAlertDates.filter { it.isNotBlank() && it >= todayIso }.toSet()
    return if (
      keptDayOverrides.size == overrides.dayOverrides.size &&
      keptDayOffs.size == overrides.dayOffDates.size &&
      keptMuted.size == overrides.mutedAlertDates.size
    ) {
      overrides
    } else {
      overrides.copy(
        dayOverrides = keptDayOverrides,
        dayOffDates = keptDayOffs,
        mutedAlertDates = keptMuted
      )
    }
  }

  fun nextActiveCollegeDate(
    fromCal: Calendar,
    dayOffDates: Set<String> = emptySet(),
    startOffsetDays: Int = 1
  ): Pair<DayOfWeekKey, String> {
    val cursor = fromCal.clone() as Calendar
    cursor.set(Calendar.HOUR_OF_DAY, 12)
    cursor.set(Calendar.MINUTE, 0)
    cursor.set(Calendar.SECOND, 0)
    cursor.set(Calendar.MILLISECOND, 0)
    cursor.add(Calendar.DAY_OF_YEAR, startOffsetDays)
    for (i in 0..14) {
      val dow = dayOfWeekKeyFromCalendar(cursor)
      val iso = formatIsoDate(cursor)
      if (dow != null && iso !in dayOffDates) {
        return dow to iso
      }
      cursor.add(Calendar.DAY_OF_YEAR, 1)
    }
    val fallbackIso = formatIsoDate(cursor)
    return (dayOfWeekKeyFromCalendar(cursor) ?: DayOfWeekKey.MON) to fallbackIso
  }

  private val CORE_MANDATORY_KEYS = setOf("DS", "CNS", "SEUML", "ATCD")
  private val ELECTIVE_KEYS = setOf("MAD", "AJT", "ADF", "IOT", "DIS")
  private val MINOR_PLACEHOLDER_KEYS = setOf("MINOR1", "MINOR2")
  private val ALWAYS_KEYS = setOf("RECESS", "LIBRARY")

  fun requiresElectiveABatch(catalog: TimetableCatalog, profile: StudentProfile): Boolean {
    val targetSection = profile.electiveASectionOrDash()
    return catalog.coreRows.any { row ->
      profile.division.code in row.divs &&
              row.subject == profile.electiveA.key &&
              (row.sec == "-" || row.sec == targetSection) &&
              (row.batch == "1" || row.batch == "2")
    }
  }

  fun requiresElectiveBBatch(catalog: TimetableCatalog, profile: StudentProfile): Boolean {
    val targetSection = profile.electiveBSectionOrDash()
    return catalog.coreRows.any { row ->
      profile.division.code in row.divs &&
              row.subject == profile.electiveB.key &&
              (row.sec == "-" || row.sec == targetSection) &&
              (row.batch == "1" || row.batch == "2")
    }
  }

  fun selectedMinorTrack(catalog: TimetableCatalog, profile: StudentProfile): MinorTrackJson? =
    profile.minorTrackNumber?.let { num ->
      catalog.minorTracks.firstOrNull { it.number == num }
    }

  fun getUnannouncedMinors(catalog: TimetableCatalog, profile: StudentProfile): List<UnannouncedMinorItem> {
    val track = selectedMinorTrack(catalog, profile) ?: return emptyList()
    if (track.subjects.isEmpty()) {
      return listOf(
        UnannouncedMinorItem(
          code = "Track ${track.number}",
          name = track.name,
          coordinator = "Not announced",
          note = track.statusNote.ifBlank { "No subjects or schedule announced." }
        )
      )
    }
    return track.subjects.mapNotNull { subj ->
      val ceSections = subj.sections.filter { it.isCe }
      val hasAnySlots = ceSections.any { it.slots.isNotEmpty() }
      if (!hasAnySlots) {
        val coord = subj.coordinator.ifBlank { "Not listed" }
        UnannouncedMinorItem(
          code = subj.code,
          name = subj.name,
          coordinator = coord,
          note = subj.note.ifBlank { "Schedule not announced." }
        )
      } else {
        null
      }
    }
  }

  fun resolveWeek(
    catalog: TimetableCatalog,
    profile: StudentProfile,
    overrides: ScheduleOverrides = ScheduleOverrides(),
    fromCalendar: Calendar = Calendar.getInstance()
  ): Map<DayOfWeekKey, List<ScheduleBlock>> =
    DayOfWeekKey.entries.associateWith { day ->
      resolveDay(catalog, profile, day, overrides, nextDateIsoForDay(day, fromCalendar))
    }

  fun resolveDay(
    catalog: TimetableCatalog,
    profile: StudentProfile,
    day: DayOfWeekKey,
    overrides: ScheduleOverrides = ScheduleOverrides(),
    targetDateIso: String? = null
  ): List<ScheduleBlock> {
    val effectiveDateIso = targetDateIso ?: nextDateIsoForDay(day)
    val rawDayRows = catalog.coreRows.filter {
      DayOfWeekKey.fromCode(it.day) == day && profile.division.code in it.divs
    }

    val chosenMinor = selectedMinorTrack(catalog, profile)
    val blocks = mutableListOf<ScheduleBlock>()
    val reservedMinorWindows = mutableListOf<Pair<Int, Int>>()

    for (row in rawDayRows) {
      val period = catalog.periodByNumber[row.period] ?: continue
      when {
        row.subject in ALWAYS_KEYS -> {
          blocks += buildCoreBlock(catalog, profile, day, row, period.startMinutes, period.endMinutes)
        }
        row.subject in MINOR_PLACEHOLDER_KEYS -> {
          if (chosenMinor == null) {
            blocks += buildMinorPlaceholderBlock(day, row, period.startMinutes, period.endMinutes)
          } else {
            reservedMinorWindows += period.startMinutes to period.endMinutes
          }
        }
        row.subject in CORE_MANDATORY_KEYS -> {
          if (row.batch == "-" || row.batch == profile.divisionBatch.toString()) {
            blocks += buildCoreBlock(catalog, profile, day, row, period.startMinutes, period.endMinutes)
          }
        }
        row.subject in ELECTIVE_KEYS -> {
          if (matchesElective(row, profile)) {
            blocks += buildCoreBlock(catalog, profile, day, row, period.startMinutes, period.endMinutes)
          }
        }
      }
    }

    val minorBlocks = mutableListOf<ScheduleBlock>()
    if (chosenMinor != null) {
      minorBlocks += buildMinorBlocksForDay(catalog, profile, chosenMinor, day, overrides)
      blocks += minorBlocks
    }

    // Add Free period blocks for uncovered minutes inside reserved MINOR1/MINOR2 windows
    if (chosenMinor != null && reservedMinorWindows.isNotEmpty()) {
      for ((wStart, wEnd) in reservedMinorWindows) {
        val covered = minorBlocks
          .filter { it.startMinutes < wEnd && it.endMinutes > wStart }
          .map { it.startMinutes.coerceAtLeast(wStart) to it.endMinutes.coerceAtMost(wEnd) }
          .sortedBy { it.first }

        val uncovered = subtractIntervals(wStart, wEnd, covered)
        for ((fStart, fEnd) in uncovered) {
          val overlappingPeriods = catalog.periods
            .filter { it.startMinutes < fEnd && it.endMinutes > fStart }
            .map { it.number }
          blocks += ScheduleBlock(
            id = "${day.code}_free_minor_${fStart}_${fEnd}",
            day = day,
            subjectKey = "FREE",
            title = "Free period",
            subjectCode = "-",
            classType = ClassType.FREE,
            category = BlockCategory.FREE,
            startMinutes = fStart,
            endMinutes = fEnd,
            periodNumbers = overlappingPeriods,
            fullTeacherName = "-",
            roomRaw = "-",
            roomDisplay = "No class scheduled",
            isSplitRoom = false,
            batchLabel = "",
            sectionLabel = "",
            notes = listOf("Unused portion of the reserved minor slot for your selected track."),
            sourceOrigin = "Reserved minor block",
            overrideKey = "${day.code}_FREE_${fStart}_${fEnd}"
          )
        }
      }
    }

    // Add Free period blocks for empty standard periods (1..9) not touched by any block
    for (p in catalog.periods) {
      val hasSomething = blocks.any { it.startMinutes < p.endMinutes && it.endMinutes > p.startMinutes }
      if (!hasSomething) {
        blocks += ScheduleBlock(
          id = "${day.code}_free_p${p.number}",
          day = day,
          subjectKey = "FREE",
          title = "Free period",
          subjectCode = "-",
          classType = ClassType.FREE,
          category = BlockCategory.FREE,
          startMinutes = p.startMinutes,
          endMinutes = p.endMinutes,
          periodNumbers = listOf(p.number),
          fullTeacherName = "-",
          roomRaw = "-",
          roomDisplay = "No class scheduled",
          isSplitRoom = false,
          batchLabel = "",
          sectionLabel = "",
          notes = listOf("No class is scheduled in this period for your selection."),
          sourceOrigin = "Empty period",
          overrideKey = "${day.code}_FREE_${p.startMinutes}_${p.endMinutes}"
        )
      }
    }

    // Sort and merge back-to-back identical classes (and adjacent free blocks)
    val merged = mergeAdjacentBlocks(
      blocks.sortedWith(compareBy({ it.startMinutes }, { it.endMinutes }, { it.subjectCode }))
    )

    // Apply local notes & single-date canceled/moved overrides
    val withOverrides = applyUserOverrides(merged, overrides, effectiveDateIso)

    // Detect overlaps/clashes among non-FREE, non-canceled blocks (never drop either!)
    return markClashes(withOverrides)
  }

  private fun applyUserOverrides(
    blocks: List<ScheduleBlock>,
    overrides: ScheduleOverrides,
    targetDateIso: String
  ): List<ScheduleBlock> {
    val dateLabel = formatShortDateLabel(targetDateIso)
    return blocks.map { block ->
      val stableKey = "${block.day.code}_${block.subjectKey}_${block.startMinutes}_${block.endMinutes}"
      if (!overrides.hasAnyOverrides()) {
        return@map block.copy(
          overrideKey = stableKey,
          overrideDateIso = targetDateIso,
          overrideDateLabel = dateLabel
        )
      }
      val personalNote = overrides.classNotes[stableKey].orEmpty()
      val rawDayOv = overrides.dayOverrides[stableKey]
      val dayOv = if (rawDayOv != null && rawDayOv.appliesToDate.isNotBlank() && rawDayOv.appliesToDate == targetDateIso) {
        rawDayOv
      } else {
        null
      }

      var updated = block.copy(
        overrideKey = stableKey,
        personalNote = personalNote,
        isCanceled = dayOv?.isCanceled == true,
        overrideDateIso = targetDateIso,
        overrideDateLabel = dateLabel
      )

      if (block.category == BlockCategory.MINOR && !block.hasCustomMinorRoom) {
        val mergedRoomKey = "${block.subjectCode}_${block.day.code}_${block.startMinutes}_${block.endMinutes}"
        val customMergedRoom = overrides.customMinorRooms[mergedRoomKey]?.trim()?.takeIf { it.isNotEmpty() }
        if (customMergedRoom != null) {
          updated = updated.copy(
            roomDisplay = customMergedRoom,
            isSplitRoom = customMergedRoom.contains("/"),
            hasCustomMinorRoom = true,
            notes = (updated.notes + "Saved locally as your room (listed room: ${block.originalRoomDisplay}).").distinct()
          )
        }
      }

      val movedRoom = dayOv?.movedRoom?.trim().orEmpty()
      if (movedRoom.isNotEmpty()) {
        val whenText = if (dateLabel.isNotBlank()) dateLabel else block.day.fullName
        updated = updated.copy(
          roomDisplay = movedRoom,
          isMovedRoom = true,
          isSplitRoom = movedRoom.contains("/"),
          notes = (updated.notes + "Moved for $whenText (original: ${block.originalRoomDisplay}).").distinct()
        )
      }
      updated
    }
  }

  private fun matchesElective(row: CoreRowJson, profile: StudentProfile): Boolean {
    return when (row.subject) {
      profile.electiveA.key -> {
        val secOk = row.sec == "-" || row.sec == profile.electiveASectionOrDash()
        val batchOk = row.batch == "-" || row.batch == profile.electiveABatch.toString()
        secOk && batchOk
      }
      profile.electiveB.key -> {
        val secOk = row.sec == "-" || row.sec == profile.electiveBSectionOrDash()
        val batchOk = row.batch == "-" || row.batch == profile.electiveBBatch.toString()
        secOk && batchOk
      }
      else -> false
    }
  }

  private fun buildCoreBlock(
    catalog: TimetableCatalog,
    profile: StudentProfile,
    day: DayOfWeekKey,
    row: CoreRowJson,
    startMin: Int,
    endMin: Int
  ): ScheduleBlock {
    val subject = catalog.subjectsByKey[row.subject]
    val teacher = catalog.teachersByCode[row.teacher]
    val notes = mutableListOf<String>()

    val classType = when {
      row.subject == "RECESS" -> ClassType.RECESS
      row.subject == "LIBRARY" -> ClassType.LIBRARY
      row.subject == "ATCD" && row.teacher == "SD" -> {
        notes += "Tutorial session with Ms. Shreya Dubey. Confirm any changes with faculty."
        ClassType.TUTORIAL
      }
      row.batch != "-" -> ClassType.PRACTICAL
      else -> ClassType.LECTURE
    }

    val category = when {
      row.subject == "RECESS" -> BlockCategory.RECESS
      row.subject == "LIBRARY" -> BlockCategory.LIBRARY
      row.subject in ELECTIVE_KEYS -> BlockCategory.ELECTIVE
      else -> BlockCategory.CORE
    }

    val isSplit = row.room.contains("/")
    val roomDisplay = formatRoom(row.room)
    if (isSplit) {
      notes += "Split across both listed rooms (${row.room.replace("/", " and ")})."
    }
    if (row.subject == "RECESS" && profile.division == Division.C && day == DayOfWeekKey.MON) {
      notes += "Division C takes recess in Period 3 on Monday."
    }

    val fullTitle = when (row.subject) {
      "RECESS" -> "Recess"
      "LIBRARY" -> "Library"
      else -> subject?.name ?: row.subject
    }

    val batchLabel = when {
      row.batch == "-" -> ""
      row.subject in CORE_MANDATORY_KEYS -> "${profile.division.code}${row.batch}"
      else -> "Batch ${row.batch}"
    }

    val teacherName = when {
      row.teacher == "-" -> "-"
      teacher != null -> teacher.name
      else -> row.teacher
    }

    return ScheduleBlock(
      id = "${day.code}_${row.period}_${row.subject}_${row.sec}_${row.batch}_${row.room}",
      day = day,
      subjectKey = row.subject,
      title = fullTitle,
      subjectCode = subject?.code?.takeIf { it != "-" } ?: "-",
      classType = classType,
      category = category,
      startMinutes = startMin,
      endMinutes = endMin,
      periodNumbers = listOf(row.period),
      fullTeacherName = teacherName,
      roomRaw = row.room,
      roomDisplay = roomDisplay,
      isSplitRoom = isSplit,
      batchLabel = batchLabel,
      sectionLabel = if (row.sec == "-") "" else row.sec,
      notes = notes,
      sourceOrigin = "Core timetable",
      overrideKey = "${day.code}_${row.subject}_${startMin}_${endMin}",
      originalRoomDisplay = roomDisplay
    )
  }

  private fun buildMinorPlaceholderBlock(
    day: DayOfWeekKey,
    row: CoreRowJson,
    startMin: Int,
    endMin: Int
  ): ScheduleBlock {
    val isSplit = row.room.contains("/")
    val roomDisplay = formatRoom(row.room)
    val notes = mutableListOf("No minor track selected yet. Pick a track in Profile to fill this slot automatically.")
    if (isSplit) {
      notes += "Reserved slot lists both rooms (${row.room.replace("/", " and ")})."
    }
    return ScheduleBlock(
      id = "${day.code}_${row.period}_${row.subject}_placeholder",
      day = day,
      subjectKey = row.subject,
      title = "Minor slot",
      subjectCode = "-",
      classType = ClassType.MINOR,
      category = BlockCategory.MINOR_PLACEHOLDER,
      startMinutes = startMin,
      endMinutes = endMin,
      periodNumbers = listOf(row.period),
      fullTeacherName = "Not assigned",
      roomRaw = row.room,
      roomDisplay = roomDisplay,
      isSplitRoom = isSplit,
      batchLabel = "",
      sectionLabel = "",
      notes = notes,
      sourceOrigin = "Core reserved slot",
      overrideKey = "${day.code}_${row.subject}_${startMin}_${endMin}",
      originalRoomDisplay = roomDisplay
    )
  }

  private fun buildMinorBlocksForDay(
    catalog: TimetableCatalog,
    profile: StudentProfile,
    track: MinorTrackJson,
    day: DayOfWeekKey,
    overrides: ScheduleOverrides
  ): List<ScheduleBlock> {
    val result = mutableListOf<ScheduleBlock>()
    for (subject in track.subjects) {
      val ceSections = subject.sections.filter { it.isCe }
      for (section in ceSections) {
        for (slot in section.slots) {
          if (DayOfWeekKey.fromCode(slot.day) != day) continue
          val startMin = TimeFormatters.parseMinutes(slot.start)
          val endMin = TimeFormatters.parseMinutes(slot.end)
          val matchingPeriods = catalog.periods
            .filter { it.startMinutes < endMin && it.endMinutes > startMin }
            .map { it.number }

          val isRoboticsLab = track.requiresLabBatch && slot.kind == "PRACTICAL_LAB"
          val teacher = when {
            isRoboticsLab && profile.roboticsLabBatch == "B1" -> section.labB1Faculty.ifBlank { section.faculty }
            isRoboticsLab && profile.roboticsLabBatch == "B2" -> section.labB2Faculty.ifBlank { section.faculty }
            else -> section.faculty
          }

          val classType = when (slot.kind) {
            "PRACTICAL", "PRACTICAL_LAB" -> ClassType.PRACTICAL
            "LECTURE" -> ClassType.LECTURE
            else -> ClassType.MINOR
          }

          val originalRoom = formatRoom(slot.room)
          val slotRoomKey = "${subject.code}_${day.code}_${startMin}_${endMin}"
          val customRoom = overrides.customMinorRooms[slotRoomKey]?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: overrides.customMinorRooms[subject.code]?.trim()?.takeIf { it.isNotEmpty() }

          val notes = mutableListOf<String>()
          if (subject.note.isNotBlank()) notes += subject.note
          if (subject.coordinator.isNotBlank()) notes += "Coordinator: ${subject.coordinator}"
          if (isRoboticsLab) {
            notes += "Robotics & Automation lab batch ${profile.roboticsLabBatch} (14:50–16:30). Confirm room and lab schedule with faculty."
          }
          if (customRoom != null) {
            notes += "Saved locally as your room (listed room: $originalRoom)."
          }

          val displayRoom = customRoom ?: originalRoom
          val batchLabel = if (isRoboticsLab) profile.roboticsLabBatch else ""
          val secLabel = if (section.label.isNotBlank()) "Sec ${section.label}" else "CE"

          result += ScheduleBlock(
            id = "${day.code}_minor_${subject.code}_${section.label}_${startMin}_${endMin}",
            day = day,
            subjectKey = subject.code,
            title = subject.name,
            subjectCode = subject.code,
            classType = classType,
            category = BlockCategory.MINOR,
            startMinutes = startMin,
            endMinutes = endMin,
            periodNumbers = matchingPeriods,
            fullTeacherName = teacher.ifBlank { "Not listed" },
            roomRaw = slot.room,
            roomDisplay = displayRoom,
            isSplitRoom = displayRoom.contains("/"),
            batchLabel = batchLabel,
            sectionLabel = secLabel,
            notes = notes,
            sourceOrigin = "Minor Track ${track.number}: ${track.name}",
            overrideKey = "${day.code}_${subject.code}_${startMin}_${endMin}",
            hasCustomMinorRoom = customRoom != null,
            originalRoomDisplay = originalRoom
          )
        }
      }
    }
    return result
  }

  private fun mergeAdjacentBlocks(sorted: List<ScheduleBlock>): List<ScheduleBlock> {
    if (sorted.isEmpty()) return emptyList()
    val merged = mutableListOf<ScheduleBlock>()
    for (block in sorted) {
      val prev = merged.lastOrNull()
      val canMerge = prev != null &&
              prev.endMinutes == block.startMinutes &&
              prev.subjectKey == block.subjectKey &&
              prev.batchLabel == block.batchLabel &&
              prev.fullTeacherName == block.fullTeacherName &&
              prev.roomDisplay == block.roomDisplay &&
              prev.classType == block.classType &&
              prev.sectionLabel == block.sectionLabel &&
              prev.category == block.category

      if (canMerge && prev != null) {
        merged[merged.lastIndex] = prev.copy(
          id = "${prev.id}_${block.endMinutes}",
          endMinutes = block.endMinutes,
          periodNumbers = (prev.periodNumbers + block.periodNumbers).distinct().sorted(),
          notes = (prev.notes + block.notes).distinct(),
          overrideKey = "${prev.day.code}_${prev.subjectKey}_${prev.startMinutes}_${block.endMinutes}"
        )
      } else {
        merged += block
      }
    }
    return merged
  }

  private fun markClashes(blocks: List<ScheduleBlock>): List<ScheduleBlock> {
    val clashes = Array(blocks.size) { mutableSetOf<String>() }
    for (i in blocks.indices) {
      val a = blocks[i]
      if (a.category == BlockCategory.FREE || a.isCanceled) continue
      for (j in i + 1 until blocks.size) {
        val b = blocks[j]
        if (b.category == BlockCategory.FREE || b.isCanceled) continue
        if (a.startMinutes < b.endMinutes && b.startMinutes < a.endMinutes) {
          clashes[i] += b.title
          clashes[j] += a.title
        }
      }
    }
    return blocks.mapIndexed { idx, block ->
      if (clashes[idx].isNotEmpty()) {
        block.copy(hasClash = true, clashWith = clashes[idx].toList())
      } else {
        block
      }
    }
  }

  private fun subtractIntervals(
    start: Int,
    end: Int,
    covered: List<Pair<Int, Int>>
  ): List<Pair<Int, Int>> {
    val gaps = mutableListOf<Pair<Int, Int>>()
    var cursor = start
    for ((cStart, cEnd) in covered) {
      if (cStart > cursor) {
        gaps += cursor to cStart
      }
      cursor = maxOf(cursor, cEnd)
    }
    if (cursor < end) {
      gaps += cursor to end
    }
    return gaps
  }

  fun formatRoom(roomRaw: String): String {
    val trimmed = roomRaw.trim()
    return if (trimmed.isEmpty() || trimmed == "-") "Room not listed" else trimmed
  }

  fun computeTodaySnapshot(
    catalog: TimetableCatalog,
    profile: StudentProfile,
    simulatedMoment: SimulatedMoment?,
    overrides: ScheduleOverrides = ScheduleOverrides(),
    baseCalendar: Calendar? = null
  ): TodaySnapshot {
    val refCal = baseCalendar ?: Calendar.getInstance()
    val isWeekend: Boolean
    val weekendLabel: String
    val currentDay: DayOfWeekKey
    val currentMinutes: Int

    if (simulatedMoment != null) {
      isWeekend = simulatedMoment.isWeekend
      weekendLabel = simulatedMoment.weekendLabel
      currentDay = simulatedMoment.day
      currentMinutes = simulatedMoment.minutesOfDay
    } else {
      val dow = refCal.get(Calendar.DAY_OF_WEEK)
      currentMinutes = refCal.get(Calendar.HOUR_OF_DAY) * 60 + refCal.get(Calendar.MINUTE)
      when (dow) {
        Calendar.SATURDAY -> {
          isWeekend = true
          weekendLabel = "Saturday"
          currentDay = DayOfWeekKey.FRI
        }
        Calendar.SUNDAY -> {
          isWeekend = true
          weekendLabel = "Sunday"
          currentDay = DayOfWeekKey.FRI
        }
        Calendar.MONDAY -> { isWeekend = false; weekendLabel = ""; currentDay = DayOfWeekKey.MON }
        Calendar.TUESDAY -> { isWeekend = false; weekendLabel = ""; currentDay = DayOfWeekKey.TUE }
        Calendar.WEDNESDAY -> { isWeekend = false; weekendLabel = ""; currentDay = DayOfWeekKey.WED }
        Calendar.THURSDAY -> { isWeekend = false; weekendLabel = ""; currentDay = DayOfWeekKey.THU }
        else -> { isWeekend = false; weekendLabel = ""; currentDay = DayOfWeekKey.FRI }
      }
    }

    val unannounced = getUnannouncedMinors(catalog, profile)

    if (isWeekend) {
      val daysToNextMonday = ((Calendar.MONDAY - refCal.get(Calendar.DAY_OF_WEEK) + 7) % 7).let {
        if (it == 0) 7 else it
      }
      val (nextDay, nextDateIso) = nextActiveCollegeDate(
        fromCal = refCal,
        dayOffDates = overrides.dayOffDates,
        startOffsetDays = daysToNextMonday
      )
      val nextDateLabel = formatShortDateLabel(nextDateIso)
      val nextBlocks = resolveDay(catalog, profile, nextDay, overrides, nextDateIso)
      val firstClass = nextBlocks.firstOrNull {
        it.category != BlockCategory.FREE && it.category != BlockCategory.RECESS && !it.isCanceled
      }
      return TodaySnapshot(
        shownDay = nextDay,
        isShowingNextDay = true,
        rolloverLabel = "$weekendLabel · Showing $nextDateLabel",
        currentMinutes = currentMinutes,
        heroStatus = HeroStatus.NextDayPreview(
          targetDay = nextDay,
          reason = "No classes on $weekendLabel",
          firstClass = firstClass
        ),
        blocks = nextBlocks,
        clashCount = nextBlocks.count { it.hasClash },
        unannouncedMinors = unannounced,
        shownDateIso = nextDateIso,
        shownDateLabel = nextDateLabel
      )
    }

    val activeDayCal = if (simulatedMoment != null) {
      (refCal.clone() as Calendar).apply {
        val targetDow = when (currentDay) {
          DayOfWeekKey.MON -> Calendar.MONDAY
          DayOfWeekKey.TUE -> Calendar.TUESDAY
          DayOfWeekKey.WED -> Calendar.WEDNESDAY
          DayOfWeekKey.THU -> Calendar.THURSDAY
          DayOfWeekKey.FRI -> Calendar.FRIDAY
        }
        val diff = (targetDow - get(Calendar.DAY_OF_WEEK) + 7) % 7
        add(Calendar.DAY_OF_YEAR, diff)
      }
    } else {
      refCal
    }

    val todayDateIso = formatIsoDate(activeDayCal)
    val todayDateLabel = formatShortDateLabel(todayDateIso)
    if (todayDateIso in overrides.dayOffDates) {
      val (nextDay, nextDateIso) = nextActiveCollegeDate(activeDayCal, overrides.dayOffDates, startOffsetDays = 1)
      val nextFirst = resolveDay(catalog, profile, nextDay, overrides, nextDateIso).firstOrNull {
        it.category != BlockCategory.FREE && it.category != BlockCategory.RECESS && !it.isCanceled
      }
      return TodaySnapshot(
        shownDay = currentDay,
        isShowingNextDay = false,
        rolloverLabel = "Marked as day off · $todayDateLabel",
        currentMinutes = currentMinutes,
        heroStatus = HeroStatus.DayOff(
          dateIso = todayDateIso,
          dateLabel = todayDateLabel,
          nextCollegeDay = nextDay,
          nextFirstClass = nextFirst
        ),
        blocks = emptyList(),
        clashCount = 0,
        unannouncedMinors = unannounced,
        shownDateIso = todayDateIso,
        shownDateLabel = todayDateLabel,
        isDayOff = true
      )
    }

    val todayBlocks = resolveDay(catalog, profile, currentDay, overrides, todayDateIso)
    val lastNonFreeEnd = todayBlocks
      .filter { it.category != BlockCategory.FREE && !it.isCanceled }
      .maxOfOrNull { it.endMinutes } ?: 0

    if (currentMinutes >= lastNonFreeEnd) {
      val (nextDay, nextDateIso) = nextActiveCollegeDate(activeDayCal, overrides.dayOffDates, startOffsetDays = 1)
      val nextDateLabel = formatShortDateLabel(nextDateIso)
      val nextBlocks = resolveDay(catalog, profile, nextDay, overrides, nextDateIso)
      val firstClass = nextBlocks.firstOrNull {
        it.category != BlockCategory.FREE && it.category != BlockCategory.RECESS && !it.isCanceled
      }
      return TodaySnapshot(
        shownDay = nextDay,
        isShowingNextDay = true,
        rolloverLabel = "Done for ${currentDay.fullName} · Showing $nextDateLabel",
        currentMinutes = currentMinutes,
        heroStatus = HeroStatus.NextDayPreview(
          targetDay = nextDay,
          reason = "Classes finished for ${currentDay.shortName}",
          firstClass = firstClass
        ),
        blocks = nextBlocks,
        clashCount = nextBlocks.count { it.hasClash },
        unannouncedMinors = unannounced,
        shownDateIso = nextDateIso,
        shownDateLabel = nextDateLabel
      )
    }

    val activeClass = todayBlocks.firstOrNull {
      it.category != BlockCategory.FREE && !it.isCanceled &&
              currentMinutes >= it.startMinutes &&
              currentMinutes < it.endMinutes
    }

    val nextClass = todayBlocks.firstOrNull {
      it.category != BlockCategory.FREE &&
              it.category != BlockCategory.RECESS &&
              !it.isCanceled &&
              it.startMinutes >= (activeClass?.endMinutes ?: currentMinutes)
    } ?: todayBlocks.firstOrNull {
      it.category != BlockCategory.FREE && !it.isCanceled &&
              it.startMinutes > currentMinutes
    }

    val hero = if (activeClass != null) {
      val total = activeClass.durationMinutes.coerceAtLeast(1)
      val elapsed = (currentMinutes - activeClass.startMinutes).coerceIn(0, total)
      HeroStatus.InClass(
        current = activeClass,
        minutesLeft = (activeClass.endMinutes - currentMinutes).coerceAtLeast(0),
        progress = elapsed.toFloat() / total.toFloat(),
        next = nextClass
      )
    } else {
      val upcoming = todayBlocks.firstOrNull {
        it.category != BlockCategory.FREE && !it.isCanceled && it.startMinutes > currentMinutes
      }
      val freeNow = todayBlocks.firstOrNull {
        (it.category == BlockCategory.FREE || it.isCanceled) &&
                currentMinutes >= it.startMinutes &&
                currentMinutes < it.endMinutes
      }
      if (upcoming != null) {
        HeroStatus.Upcoming(
          next = upcoming,
          minutesUntil = (upcoming.startMinutes - currentMinutes).coerceAtLeast(0),
          currentFreeBlock = freeNow
        )
      } else {
        val nextDay = currentDay.nextCollegeDay()
        val nextDateIso = nextDateIsoForDay(nextDay, refCal)
        val nextBlocks = resolveDay(catalog, profile, nextDay, overrides, nextDateIso)
        val firstClass = nextBlocks.firstOrNull {
          it.category != BlockCategory.FREE && it.category != BlockCategory.RECESS && !it.isCanceled
        }
        HeroStatus.NextDayPreview(
          targetDay = nextDay,
          reason = "No more classes today",
          firstClass = firstClass
        )
      }
    }

    return TodaySnapshot(
      shownDay = currentDay,
      isShowingNextDay = false,
      rolloverLabel = null,
      currentMinutes = currentMinutes,
      heroStatus = hero,
      blocks = todayBlocks,
      clashCount = todayBlocks.count { it.hasClash },
      unannouncedMinors = unannounced,
      shownDateIso = todayDateIso,
      shownDateLabel = todayDateLabel
    )
  }

  // --- Directory Helpers ---

  fun buildTeacherDirectory(catalog: TimetableCatalog): List<TeacherDirectoryEntry> {
    val minorByName = mutableMapOf<String, MutableList<String>>()
    catalog.minorTracks.forEach { t ->
      t.subjects.forEach { s ->
        s.sections.forEach { sec ->
          val clean = sec.faculty.trim()
          if (clean.isNotEmpty()) {
            minorByName.getOrPut(clean) { mutableListOf() } += "${s.code} ${s.name} (Sec ${sec.label})"
          }
        }
      }
    }

    val entries = catalog.meta.teachers.map { t ->
      val rows = catalog.coreRows.filter { it.teacher == t.code }
      TeacherDirectoryEntry(
        code = t.code,
        name = t.name,
        roleHint = t.roleHint,
        coreSessions = rows,
        minorNotes = minorByName[t.name].orEmpty().distinct()
      )
    }
    return entries.sortedBy { it.name }
  }

  fun buildSubjectDirectory(catalog: TimetableCatalog): List<SubjectDirectoryEntry> {
    val coreEntries = catalog.meta.subjects
      .filter { it.category == "CORE" || it.category == "ELECTIVE_A" || it.category == "ELECTIVE_B" }
      .map { s ->
        val rows = catalog.coreRows.filter { it.subject == s.key }
        val faculty = rows
          .mapNotNull { catalog.teachersByCode[it.teacher]?.name }
          .distinct()
          .joinToString(" · ")
        SubjectDirectoryEntry(
          code = s.code,
          key = s.key,
          name = s.name,
          tag = s.tag,
          isMinor = false,
          facultySummary = faculty.ifBlank { "Not listed" },
          sessionCount = rows.size,
          coreSessions = rows
        )
      }

    val minorEntries = catalog.minorTracks.flatMap { t ->
      t.subjects.map { s ->
        val faculty = s.sections.map { it.faculty }.filter { it.isNotBlank() }.distinct().joinToString(" · ")
        val slotCount = s.sections.sumOf { it.slots.size }
        SubjectDirectoryEntry(
          code = s.code,
          key = s.code,
          name = s.name,
          tag = "Minor #${t.number}",
          isMinor = true,
          facultySummary = faculty.ifBlank { s.coordinator },
          sessionCount = slotCount,
          coreSessions = emptyList()
        )
      }
    }

    return coreEntries + minorEntries
  }

  fun currentCollegeDayOrNull(cal: Calendar = Calendar.getInstance()): DayOfWeekKey? =
    dayOfWeekKeyFromCalendar(cal)

  fun currentCollegeDayOrMonday(cal: Calendar = Calendar.getInstance()): DayOfWeekKey =
    currentCollegeDayOrNull(cal) ?: DayOfWeekKey.MON

  /**
   * Returns the next epoch millis when a home-screen widget should refresh
   * (either a class/recess start or end boundary, or the start of the next day).
   */
  fun nextWidgetBoundaryMillis(
    catalog: TimetableCatalog,
    profile: StudentProfile,
    overrides: ScheduleOverrides = ScheduleOverrides(),
    nowMillis: Long = System.currentTimeMillis()
  ): Long? {
    val base = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val candidates = mutableListOf<Long>()
    for (dayOffset in 0..7) {
      val dayCal = (base.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, dayOffset)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
      val dayKey = dayOfWeekKeyFromCalendar(dayCal) ?: continue
      val dateIso = formatIsoDate(dayCal)
      if (dateIso in overrides.dayOffDates) continue
      val blocks = resolveDay(catalog, profile, dayKey, overrides, dateIso)
      blocks
        .filter { it.category != BlockCategory.FREE && !it.isCanceled }
        .forEach { block ->
          val startCal = (dayCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, block.startMinutes / 60)
            set(Calendar.MINUTE, block.startMinutes % 60)
          }
          val endCal = (dayCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, block.endMinutes / 60)
            set(Calendar.MINUTE, block.endMinutes % 60)
          }
          if (startCal.timeInMillis > nowMillis + 1_000L) candidates += startCal.timeInMillis
          if (endCal.timeInMillis > nowMillis + 1_000L) candidates += endCal.timeInMillis
        }
      if (candidates.isNotEmpty()) break
    }
    return candidates.minOrNull()
  }

  fun formatDayScheduleText(
    profile: StudentProfile,
    day: DayOfWeekKey,
    dateLabel: String,
    blocks: List<ScheduleBlock>,
    isDayOff: Boolean = false
  ): String = buildString {
    val heading = if (dateLabel.isNotBlank()) dateLabel else day.fullName
    append("Have Kya? · $heading (Div ${profile.divisionBatchCode})")
    if (isDayOff) {
      append("\nNo classes today (marked as day off).")
      return@buildString
    }
    val items = blocks.filter { it.category != BlockCategory.FREE }
    if (items.isEmpty()) {
      append("\nNo classes scheduled.")
      return@buildString
    }
    items.forEach { b ->
      append("\n")
      if (b.isCanceled) {
        append("${b.timeRangeText} · ${b.title} (Canceled)")
      } else if (b.category == BlockCategory.RECESS) {
        append("${b.timeRangeText} · Recess")
      } else {
        val roomTag = buildString {
          append(b.roomDisplay)
          if (b.isMovedRoom) append(" (Moved)")
          else if (b.hasCustomMinorRoom) append(" (Your room)")
        }
        append("${b.timeRangeText} · ${b.title} · $roomTag")
      }
    }
  }

  fun formatWeekScheduleText(
    profile: StudentProfile,
    weekBlocks: Map<DayOfWeekKey, List<ScheduleBlock>>,
    dayOffDates: Set<String> = emptySet(),
    fromCal: Calendar = Calendar.getInstance()
  ): String = buildString {
    append("Have Kya? · Weekly schedule (Div ${profile.divisionBatchCode} · ${profile.electiveA.key} / ${profile.electiveB.key})")
    DayOfWeekKey.entries.forEach { day ->
      val iso = nextDateIsoForDay(day, fromCal)
      append("\n\n${day.fullName}")
      if (iso in dayOffDates) {
        append("\nDay off — no classes")
      } else {
        val items = weekBlocks[day].orEmpty().filter {
          it.category != BlockCategory.FREE && it.category != BlockCategory.RECESS
        }
        if (items.isEmpty()) {
          append("\nNo classes")
        } else {
          items.forEach { b ->
            val status = if (b.isCanceled) " (Canceled)" else ""
            append("\n${b.timeRangeText} · ${b.title} · ${b.roomDisplay}$status")
          }
        }
      }
    }
  }
}
