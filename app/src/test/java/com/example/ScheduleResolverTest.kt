package com.example

import com.example.data.BlockCategory
import com.example.data.ClassType
import com.example.data.DayClassOverride
import com.example.data.DayOfWeekKey
import com.example.data.Division
import com.example.data.ElectiveA
import com.example.data.ElectiveB
import com.example.data.HeroStatus
import com.example.data.NotificationPrefs
import com.example.data.OnboardingDraft
import com.example.data.ScheduleOverrides
import com.example.data.SimulatedMoment
import com.example.data.StudentProfile
import com.example.data.ThemeMode
import com.example.data.TimeFormatters
import com.example.data.TimetableCatalog
import com.example.data.TimetableDataSource
import com.example.domain.ScheduleResolver
import com.example.notifications.ClassReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.Calendar

class ScheduleResolverTest {

  private lateinit var catalog: TimetableCatalog

  @Before
  fun setup() {
    val base = File("src/main/assets/timetable")
    val metaFile = if (base.exists()) File(base, "timetable_meta.json") else File("app/src/main/assets/timetable/timetable_meta.json")
    val coreFile = if (base.exists()) File(base, "core_timetable.json") else File("app/src/main/assets/timetable/core_timetable.json")
    val minorFile = if (base.exists()) File(base, "minor_tracks.json") else File("app/src/main/assets/timetable/minor_tracks.json")

    catalog = TimetableDataSource().loadFromStreams(
      metaFile.inputStream(),
      coreFile.inputStream(),
      minorFile.inputStream()
    )
  }

  @Test
  fun catalogContainsAllSourceEntries() {
    assertEquals(174, catalog.coreRows.size)
    assertEquals(9, catalog.minorTracks.size)
    assertEquals(9, catalog.periods.size)
    assertEquals(12, catalog.teachersByCode.size)
  }

  @Test
  fun divABatch1AjtIotShowsNoForeignDivisionsOrBatch2OrOtherElectives() {
    val profile = StudentProfile(
      onboardingCompleted = true,
      division = Division.A,
      divisionBatch = 1,
      electiveA = ElectiveA.AJT,
      electiveB = ElectiveB.IOT,
      electiveABatch = 1,
      electiveBBatch = 1,
      minorTrackNumber = null
    )
    val week = ScheduleResolver.resolveWeek(catalog, profile)
    val allBlocks = week.values.flatten()

    // No MAD, ADF, DIS anywhere
    val forbiddenKeys = setOf("MAD", "ADF", "DIS")
    assertTrue(allBlocks.none { it.subjectKey in forbiddenKeys })

    // No Batch 2 practicals anywhere
    assertTrue(allBlocks.none { it.batchLabel.endsWith("2") })

    // Back-to-back IOT on Mon P6-7 merges into one 100-min block
    val monIot = week[DayOfWeekKey.MON]!!.first { it.subjectKey == "IOT" }
    assertEquals(listOf(6, 7), monIot.periodNumbers)
    assertEquals(100, monIot.durationMinutes)
    assertEquals(ClassType.PRACTICAL, monIot.classType)
    assertEquals("Mr. Abhishek Vaghela", monIot.fullTeacherName)
    assertEquals("BB-403-A", monIot.roomDisplay)

    // With no minor selected, MINOR1/MINOR2 remain as "Minor slot"
    assertTrue(week[DayOfWeekKey.MON]!!.any { it.title == "Minor slot" && it.roomDisplay == "LH-29" })

    // ATCD with SD on Wed P6 is inferred as Tutorial
    val wedAtcd = week[DayOfWeekKey.WED]!!.first { it.subjectKey == "ATCD" }
    assertEquals(ClassType.TUTORIAL, wedAtcd.classType)
    assertEquals("Ms. Shreya Dubey", wedAtcd.fullTeacherName)

    // Fri P9 is Free period for Div A
    assertTrue(week[DayOfWeekKey.FRI]!!.any { it.category == BlockCategory.FREE && 9 in it.periodNumbers })

    // Zero clashes for Div A Batch 1 AJT IOT
    assertFalse(allBlocks.any { it.hasClash })
  }

  @Test
  fun iotMinorTrackSubstitutesBothSubjectsAndMarksUnusedBlockAsFree() {
    val profile = StudentProfile(
      onboardingCompleted = true,
      division = Division.A,
      divisionBatch = 1,
      electiveA = ElectiveA.AJT,
      electiveB = ElectiveB.IOT,
      minorTrackNumber = 1 // IoT minor
    )
    val week = ScheduleResolver.resolveWeek(catalog, profile)
    val allBlocks = week.values.flatten()

    // No raw MINOR1/MINOR2 placeholders left
    assertTrue(allBlocks.none { it.category == BlockCategory.MINOR_PLACEHOLDER })

    // Both CE minor subjects present
    assertTrue(allBlocks.any { it.subjectCode == "EC0625" })
    assertTrue(allBlocks.any { it.subjectCode == "EC0627" })

    // Missing rooms shown verbatim as "Room not listed"
    val ec0625Wed = week[DayOfWeekKey.WED]!!.first { it.subjectCode == "EC0625" }
    assertEquals("Room not listed", ec0625Wed.roomDisplay)

    // Wed reserved MINOR1 is 10:40-12:20; EC0625 fills 10:40-11:30, leaving 11:30-12:20 Free
    val wedFreeAfterMinor = week[DayOfWeekKey.WED]!!.firstOrNull {
      it.category == BlockCategory.FREE && it.startTimeText == "11:30" && it.endTimeText == "12:20"
    }
    assertTrue(wedFreeAfterMinor != null)
  }

  @Test
  fun roboticsLabBatchSwitchesFacultyAndSurfacesMiniProject() {
    val profileB2 = StudentProfile(
      onboardingCompleted = true,
      division = Division.B,
      divisionBatch = 2,
      electiveA = ElectiveA.MAD,
      electiveB = ElectiveB.DIS,
      minorTrackNumber = 2,
      roboticsLabBatch = "B2"
    )
    val monBlocks = ScheduleResolver.resolveDay(catalog, profileB2, DayOfWeekKey.MON)
    val lab = monBlocks.first { it.subjectCode == "ME0635" && it.startTimeText == "14:50" }
    assertEquals(ClassType.PRACTICAL, lab.classType)
    assertEquals("Dr. A D Dhass", lab.fullTeacherName)

    val unannounced = ScheduleResolver.getUnannouncedMinors(catalog, profileB2)
    assertTrue(unannounced.any { it.code == "ME0636" })
  }

  @Test
  fun divisionDDisFollowsChosenSectionAndWeekendRollsToMonday() {
    val divDS3 = StudentProfile(
      onboardingCompleted = true,
      division = Division.D,
      electiveB = ElectiveB.DIS,
      disSectionForDivD = "S3"
    )
    val monDis = ScheduleResolver.resolveDay(catalog, divDS3, DayOfWeekKey.MON).first { it.subjectKey == "DIS" }
    assertEquals("S3", monDis.sectionLabel)
    assertEquals("Ms. Shwetal Sathwara", monDis.fullTeacherName)

    val weekendSnap = ScheduleResolver.computeTodaySnapshot(
      catalog = catalog,
      profile = divDS3,
      simulatedMoment = SimulatedMoment(isWeekend = true, weekendLabel = "Sunday", minutesOfDay = 18 * 60)
    )
    assertEquals(DayOfWeekKey.MON, weekendSnap.shownDay)
    assertTrue(weekendSnap.isShowingNextDay)
    assertTrue(weekendSnap.heroStatus is HeroStatus.NextDayPreview)
  }

  @Test
  fun customMinorRoomsPreserveOriginalSourceRoom() {
    val profileIot = StudentProfile(
      onboardingCompleted = true,
      division = Division.A,
      minorTrackNumber = 1
    )
    val wedStart = TimeFormatters.parseMinutes("10:40")
    val wedEnd = TimeFormatters.parseMinutes("11:30")
    val overrides = ScheduleOverrides(
      customMinorRooms = mapOf(
        "EC0625_WED_${wedStart}_${wedEnd}" to "LH-31",
        "EC0627" to "BB-402-B"
      )
    )

    val wedEc0625 = ScheduleResolver.resolveDay(catalog, profileIot, DayOfWeekKey.WED, overrides)
      .first { it.subjectCode == "EC0625" }
    assertEquals("LH-31", wedEc0625.roomDisplay)
    assertEquals("Room not listed", wedEc0625.originalRoomDisplay)
    assertTrue(wedEc0625.hasCustomMinorRoom)

    // Slot-specific override should not leak to Monday EC0625
    val monEc0625 = ScheduleResolver.resolveDay(catalog, profileIot, DayOfWeekKey.MON, overrides)
      .first { it.subjectCode == "EC0625" && it.startTimeText == "12:20" }
    assertEquals("Room not listed", monEc0625.roomDisplay)
    assertFalse(monEc0625.hasCustomMinorRoom)

    // Subject-wide override applies to EC0627 across all slots
    val tueEc0627 = ScheduleResolver.resolveDay(catalog, profileIot, DayOfWeekKey.TUE, overrides)
      .first { it.subjectCode == "EC0627" }
    assertEquals("BB-402-B", tueEc0627.roomDisplay)
    assertEquals("Room not listed", tueEc0627.originalRoomDisplay)
    assertTrue(tueEc0627.hasCustomMinorRoom)
  }

  @Test
  fun notesAndCanceledOrMovedOverridesUpdateScheduleAndHero() {
    val profile = StudentProfile(
      onboardingCompleted = true,
      division = Division.A,
      divisionBatch = 1,
      electiveA = ElectiveA.AJT,
      electiveB = ElectiveB.IOT
    )
    val targetDateIso = "2026-01-05" // Monday
    val baseMon = ScheduleResolver.resolveDay(catalog, profile, DayOfWeekKey.MON, targetDateIso = targetDateIso)
    val p1 = baseMon.first { 1 in it.periodNumbers }
    val p2 = baseMon.first { 2 in it.periodNumbers }

    val overrides = ScheduleOverrides(
      classNotes = mapOf(p2.overrideKey to "Submit assignment"),
      dayOverrides = mapOf(
        p1.overrideKey to DayClassOverride(isCanceled = true, appliesToDate = targetDateIso),
        p2.overrideKey to DayClassOverride(isCanceled = false, movedRoom = "LH-35", appliesToDate = targetDateIso)
      )
    )

    val monWithOv = ScheduleResolver.resolveDay(catalog, profile, DayOfWeekKey.MON, overrides, targetDateIso)
    val p1After = monWithOv.first { it.overrideKey == p1.overrideKey }
    val p2After = monWithOv.first { it.overrideKey == p2.overrideKey }

    assertTrue(p1After.isCanceled)
    assertFalse(p1After.hasClash)
    assertEquals("Submit assignment", p2After.personalNote)
    assertEquals("LH-35", p2After.roomDisplay)
    assertEquals(p2.roomDisplay, p2After.originalRoomDisplay)
    assertTrue(p2After.isMovedRoom)

    // During canceled P1 on that same date, Today hero treats it as free and previews P2
    val snap = ScheduleResolver.computeTodaySnapshot(
      catalog = catalog,
      profile = profile,
      simulatedMoment = SimulatedMoment(isWeekend = false, day = DayOfWeekKey.MON, minutesOfDay = p1.startMinutes + 10),
      overrides = overrides.copy(
        dayOverrides = mapOf(
          p1.overrideKey to DayClassOverride(isCanceled = true, appliesToDate = ScheduleResolver.nextDateIsoForDay(DayOfWeekKey.MON)),
          p2.overrideKey to DayClassOverride(isCanceled = false, movedRoom = "LH-35", appliesToDate = ScheduleResolver.nextDateIsoForDay(DayOfWeekKey.MON))
        )
      )
    )
    val hero = snap.heroStatus
    assertTrue(hero is HeroStatus.Upcoming)
    assertEquals(p2.overrideKey, (hero as HeroStatus.Upcoming).next.overrideKey)
  }

  @Test
  fun mergedAdjacentMinorSlotAcceptsSlotSpecificCustomRoom() {
    val profileTrack4 = StudentProfile(
      onboardingCompleted = true,
      division = Division.A,
      minorTrackNumber = 4
    )
    val baseThu = ScheduleResolver.resolveDay(catalog, profileTrack4, DayOfWeekKey.THU)
    val mergedMMe = baseThu.first { it.subjectCode == "MME0613" && it.startTimeText == "14:50" }
    assertEquals("16:30", mergedMMe.endTimeText)

    val slotKey = "${mergedMMe.subjectCode}_${mergedMMe.day.code}_${mergedMMe.startMinutes}_${mergedMMe.endMinutes}"
    val overrides = ScheduleOverrides(customMinorRooms = mapOf(slotKey to "B402-A"))
    val after = ScheduleResolver.resolveDay(catalog, profileTrack4, DayOfWeekKey.THU, overrides)
      .first { it.subjectCode == "MME0613" && it.startTimeText == "14:50" }
    assertEquals("B402-A", after.roomDisplay)
    assertTrue(after.hasCustomMinorRoom)
  }

  @Test
  fun directoriesReturnAccurateData() {
    val teachers = ScheduleResolver.buildTeacherDirectory(catalog)
    assertEquals(12, teachers.size)
    assertEquals(teachers.map { it.name }.sorted(), teachers.map { it.name })

    val subjects = ScheduleResolver.buildSubjectDirectory(catalog)
    assertTrue(subjects.any { !it.isMinor && it.key == "DS" })
    assertTrue(subjects.any { it.isMinor && it.code == "EC0625" })
  }

  @Test
  fun datedOverrideAppliesOnlyToMatchingDateAndPrunesExpiredEntries() {
    val profile = StudentProfile(
      onboardingCompleted = true,
      division = Division.A,
      divisionBatch = 1,
      electiveA = ElectiveA.AJT,
      electiveB = ElectiveB.IOT
    )
    val thisMonday = "2026-01-05"
    val nextMonday = "2026-01-12"
    val lastMonday = "2025-12-29"

    val baseMon = ScheduleResolver.resolveDay(catalog, profile, DayOfWeekKey.MON, targetDateIso = thisMonday)
    val p1 = baseMon.first { 1 in it.periodNumbers }
    val p2 = baseMon.first { 2 in it.periodNumbers }

    val overrides = ScheduleOverrides(
      dayOverrides = mapOf(
        p1.overrideKey to DayClassOverride(isCanceled = true, appliesToDate = thisMonday),
        p2.overrideKey to DayClassOverride(isCanceled = false, movedRoom = "LH-99", appliesToDate = lastMonday),
        "stale_blank" to DayClassOverride(isCanceled = true, appliesToDate = "")
      )
    )

    // Matching Monday applies cancel
    val resolvedThisMon = ScheduleResolver.resolveDay(catalog, profile, DayOfWeekKey.MON, overrides, thisMonday)
    assertTrue(resolvedThisMon.first { it.overrideKey == p1.overrideKey }.isCanceled)

    // Following Monday does NOT inherit last week's cancel
    val resolvedNextMon = ScheduleResolver.resolveDay(catalog, profile, DayOfWeekKey.MON, overrides, nextMonday)
    assertFalse(resolvedNextMon.first { it.overrideKey == p1.overrideKey }.isCanceled)

    // Pruning drops expired and blank-date entries while keeping today/future
    val pruned = ScheduleResolver.pruneExpiredOverrides(overrides, todayIso = thisMonday)
    assertEquals(1, pruned.dayOverrides.size)
    assertTrue(p1.overrideKey in pruned.dayOverrides)
  }

  @Test
  fun onboardingDraftStartsEmptyAndRequiresSelectionsBeforeProfile() {
    val empty = OnboardingDraft()
    assertNull(empty.division)
    assertNull(empty.divisionBatch)
    assertNull(empty.electiveA)
    assertNull(empty.electiveB)
    assertFalse(empty.minorTrackSelected)
    assertNull(empty.toStudentProfile())

    // Still incomplete without minorTrackSelected
    val missingMinor = empty.copy(
      division = Division.B,
      divisionBatch = 2,
      electiveA = ElectiveA.MAD,
      electiveABatch = 2,
      electiveB = ElectiveB.DIS,
      electiveBBatch = 2
    )
    assertNull(missingMinor.toStudentProfile())

    // Complete once minor is explicitly picked (even "No minor")
    val complete = missingMinor.copy(minorTrackSelected = true, minorTrackNumber = null)
    val profile = complete.toStudentProfile()
    assertNotNull(profile)
    assertTrue(profile!!.onboardingCompleted)
    assertEquals(Division.B, profile.division)
    assertEquals(2, profile.divisionBatch)
    assertNull(profile.minorTrackNumber)
  }

  @Test
  fun currentCollegeDayOrNullReturnsNullOnWeekends() {
    val sat = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 3, 12, 0, 0) } // Sat
    val sun = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 4, 12, 0, 0) } // Sun
    val mon = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 5, 12, 0, 0) } // Mon
    val fri = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 9, 12, 0, 0) } // Fri

    assertNull(ScheduleResolver.currentCollegeDayOrNull(sat))
    assertNull(ScheduleResolver.currentCollegeDayOrNull(sun))
    assertEquals(DayOfWeekKey.MON, ScheduleResolver.currentCollegeDayOrNull(mon))
    assertEquals(DayOfWeekKey.FRI, ScheduleResolver.currentCollegeDayOrNull(fri))
  }

  @Test
  fun endOfDaySummaryUsesWeekdayNameInsteadOfTomorrow() {
    val profile = StudentProfile(
      onboardingCompleted = true,
      division = Division.A,
      divisionBatch = 1,
      electiveA = ElectiveA.AJT,
      electiveB = ElectiveB.IOT
    )
    val monFirst = ScheduleResolver.resolveDay(catalog, profile, DayOfWeekKey.MON)
      .first { it.category != BlockCategory.FREE && it.category != BlockCategory.RECESS }

    val summary = ClassReminderScheduler.formatEndOfDaySummary(DayOfWeekKey.MON, monFirst)
    assertTrue(summary.startsWith("Monday"))
    assertFalse(summary.contains("Tomorrow", ignoreCase = true))

    val emptySummary = ClassReminderScheduler.formatEndOfDaySummary(DayOfWeekKey.MON, null)
    assertTrue(emptySummary.contains("Monday"))
    assertFalse(emptySummary.contains("Tomorrow", ignoreCase = true))
  }

  @Test
  fun themeModeFromStorageDefaultsToSystemAndMigratesLegacyDarkFlag() {
    assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(null, legacyDarkTheme = false))
    assertEquals(ThemeMode.DARK, ThemeMode.fromStorage(null, legacyDarkTheme = true))
    assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorage("LIGHT", legacyDarkTheme = true))
    assertEquals(ThemeMode.DARK, ThemeMode.fromStorage("DARK", legacyDarkTheme = false))
    assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("UNKNOWN", legacyDarkTheme = false))
  }

  @Test
  fun nextWidgetBoundaryMillisFindsNextClassStartOrEnd() {
    val profile = StudentProfile(
      onboardingCompleted = true,
      division = Division.A,
      divisionBatch = 1,
      electiveA = ElectiveA.AJT,
      electiveB = ElectiveB.IOT
    )
    val mondayMorning = Calendar.getInstance().apply {
      set(2026, Calendar.JANUARY, 5, 8, 30, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val monFirst = ScheduleResolver.resolveDay(catalog, profile, DayOfWeekKey.MON, targetDateIso = "2026-01-05")
      .first { it.category != BlockCategory.FREE && !it.isCanceled }

    val expectedStart = (mondayMorning.clone() as Calendar).apply {
      set(Calendar.HOUR_OF_DAY, monFirst.startMinutes / 60)
      set(Calendar.MINUTE, monFirst.startMinutes % 60)
    }.timeInMillis

    val actual = ScheduleResolver.nextWidgetBoundaryMillis(
      catalog = catalog,
      profile = profile,
      nowMillis = mondayMorning.timeInMillis
    )
    assertEquals(expectedStart, actual)
  }

  @Test
  fun notificationLeadTimeNormalizesUnsupportedValues() {
    assertEquals(5, NotificationPrefs.normalizeLeadTime(5))
    assertEquals(10, NotificationPrefs.normalizeLeadTime(10))
    assertEquals(15, NotificationPrefs.normalizeLeadTime(15))
    assertEquals(10, NotificationPrefs.normalizeLeadTime(0))
    assertEquals(10, NotificationPrefs.normalizeLeadTime(30))
  }

  @Test
  fun pruneExpiredOverridesRemovesPastDayOffAndMutedDates() {
    val overrides = ScheduleOverrides(
      dayOffDates = setOf("2026-01-04", "2026-01-05", "2026-01-08", ""),
      mutedAlertDates = setOf("2026-01-03", "2026-01-05", "2026-01-06")
    )
    val pruned = ScheduleResolver.pruneExpiredOverrides(overrides, todayIso = "2026-01-05")
    assertEquals(setOf("2026-01-05", "2026-01-08"), pruned.dayOffDates)
    assertEquals(setOf("2026-01-05", "2026-01-06"), pruned.mutedAlertDates)
  }

  @Test
  fun dayOffSnapshotEmitsDayOffHeroAndSkipsHolidaysInRollover() {
    val profile = StudentProfile(
      onboardingCompleted = true,
      division = Division.A,
      divisionBatch = 1,
      electiveA = ElectiveA.AJT,
      electiveB = ElectiveB.IOT
    )
    val mondayCal = Calendar.getInstance().apply {
      set(2026, Calendar.JANUARY, 5, 9, 30, 0) // Mon
      set(Calendar.MILLISECOND, 0)
    }
    val overrides = ScheduleOverrides(
      dayOffDates = setOf("2026-01-05", "2026-01-06") // Mon and Tue off
    )

    val (nextDay, nextIso) = ScheduleResolver.nextActiveCollegeDate(
      fromCal = mondayCal,
      dayOffDates = overrides.dayOffDates,
      startOffsetDays = 1
    )
    assertEquals(DayOfWeekKey.WED, nextDay)
    assertEquals("2026-01-07", nextIso)

    val snap = ScheduleResolver.computeTodaySnapshot(
      catalog = catalog,
      profile = profile,
      simulatedMoment = SimulatedMoment(isWeekend = false, day = DayOfWeekKey.MON, minutesOfDay = 9 * 60 + 30),
      overrides = overrides,
      baseCalendar = mondayCal
    )
    assertTrue(snap.isDayOff)
    assertTrue(snap.blocks.isEmpty())
    val hero = snap.heroStatus
    assertTrue(hero is HeroStatus.DayOff)
    assertEquals(DayOfWeekKey.WED, (hero as HeroStatus.DayOff).nextCollegeDay)
    assertEquals("2026-01-05", hero.dateIso)
  }

  @Test
  fun nextWidgetBoundaryMillisSkipsDayOffDates() {
    val profile = StudentProfile(
      onboardingCompleted = true,
      division = Division.A,
      divisionBatch = 1,
      electiveA = ElectiveA.AJT,
      electiveB = ElectiveB.IOT
    )
    val mondayMorning = Calendar.getInstance().apply {
      set(2026, Calendar.JANUARY, 5, 8, 30, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val overrides = ScheduleOverrides(dayOffDates = setOf("2026-01-05"))
    val tueFirst = ScheduleResolver.resolveDay(catalog, profile, DayOfWeekKey.TUE, overrides, "2026-01-06")
      .first { it.category != BlockCategory.FREE && !it.isCanceled }

    val expectedStart = (mondayMorning.clone() as Calendar).apply {
      add(Calendar.DAY_OF_YEAR, 1) // Tuesday
      set(Calendar.HOUR_OF_DAY, tueFirst.startMinutes / 60)
      set(Calendar.MINUTE, tueFirst.startMinutes % 60)
    }.timeInMillis

    val actual = ScheduleResolver.nextWidgetBoundaryMillis(
      catalog = catalog,
      profile = profile,
      overrides = overrides,
      nowMillis = mondayMorning.timeInMillis
    )
    assertEquals(expectedStart, actual)
  }

  @Test
  fun scheduleTextFormattersIncludeStatusAndOmitFreePeriods() {
    val profile = StudentProfile(
      onboardingCompleted = true,
      division = Division.A,
      divisionBatch = 1,
      electiveA = ElectiveA.AJT,
      electiveB = ElectiveB.IOT
    )
    val monDateIso = "2026-01-05"
    val baseMon = ScheduleResolver.resolveDay(catalog, profile, DayOfWeekKey.MON, targetDateIso = monDateIso)
    val firstClass = baseMon.first { it.category != BlockCategory.FREE && it.category != BlockCategory.RECESS }
    val overrides = ScheduleOverrides(
      dayOverrides = mapOf(
        firstClass.overrideKey to DayClassOverride(isCanceled = false, movedRoom = "LH-40", appliesToDate = monDateIso)
      ),
      dayOffDates = setOf("2026-01-06") // Tuesday
    )
    val monBlocks = ScheduleResolver.resolveDay(catalog, profile, DayOfWeekKey.MON, overrides, monDateIso)

    val dayText = ScheduleResolver.formatDayScheduleText(
      profile = profile,
      day = DayOfWeekKey.MON,
      dateLabel = "Mon, 5 Jan",
      blocks = monBlocks,
      isDayOff = false
    )
    assertTrue(dayText.contains("Have Kya? · Mon, 5 Jan (Div A1)"))
    assertTrue(dayText.contains("LH-40 (Moved)"))
    assertFalse(dayText.contains("Free period"))

    val dayOffText = ScheduleResolver.formatDayScheduleText(
      profile = profile,
      day = DayOfWeekKey.TUE,
      dateLabel = "Tue, 6 Jan",
      blocks = emptyList(),
      isDayOff = true
    )
    assertTrue(dayOffText.contains("marked as day off"))

    val mondayCal = Calendar.getInstance().apply {
      set(2026, Calendar.JANUARY, 5, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val weekBlocks = ScheduleResolver.resolveWeek(catalog, profile, overrides, mondayCal)
    val weekText = ScheduleResolver.formatWeekScheduleText(
      profile = profile,
      weekBlocks = weekBlocks,
      dayOffDates = overrides.dayOffDates,
      fromCal = mondayCal
    )
    assertTrue(weekText.contains("Monday"))
    assertTrue(weekText.contains("Tuesday\nDay off — no classes"))
    assertFalse(weekText.contains("Free period"))
  }
}
