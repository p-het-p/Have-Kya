package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DayClassOverride
import com.example.data.DayOfWeekKey
import com.example.data.Division
import com.example.data.ElectiveB
import com.example.data.NotificationPrefs
import com.example.data.OnboardingDraft
import com.example.data.ScheduleBlock
import com.example.data.ScheduleOverrides
import com.example.data.SimulatedMoment
import com.example.data.StudentProfile
import com.example.data.AppIconStyle
import com.example.data.ThemeMode
import com.example.ui.AppIconManager
import com.example.data.TimetableCatalog
import com.example.data.TimetableDataSource
import com.example.data.TodaySnapshot
import com.example.data.UserPreferencesRepository
import com.example.data.WeekViewMode
import com.example.domain.ScheduleResolver
import com.example.notifications.ClassReminderScheduler
import com.example.notifications.WidgetBoundaryScheduler
import com.example.widget.NextClassWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab { TODAY, WEEK, BROWSE, PROFILE }

enum class OnboardingStep {
  WELCOME,
  DIVISION,
  DIVISION_BATCH,
  ELECTIVE_A,
  ELECTIVE_A_BATCH,
  ELECTIVE_B,
  DIS_SECTION,
  ELECTIVE_B_BATCH,
  MINOR_TRACK,
  ROBOTICS_BATCH,
  SUMMARY
}

data class TimetableUiState(
  val isLoading: Boolean = true,
  val isBuildingSchedule: Boolean = false,
  val isRerunningSetup: Boolean = false,
  val loadError: String? = null,
  val catalog: TimetableCatalog? = null,
  val profile: StudentProfile = StudentProfile(),
  val overrides: ScheduleOverrides = ScheduleOverrides(),
  val notificationPrefs: NotificationPrefs = NotificationPrefs(),
  val selectedTab: MainTab = MainTab.TODAY,
  val selectedWeekDay: DayOfWeekKey = DayOfWeekKey.MON,
  val todayCollegeDay: DayOfWeekKey? = null,
  val weekViewMode: WeekViewMode = WeekViewMode.AGENDA,
  val simulatedMoment: SimulatedMoment? = null,
  val todaySnapshot: TodaySnapshot? = null,
  val weekBlocks: Map<DayOfWeekKey, List<ScheduleBlock>> = emptyMap(),
  val activeClockTick: Long = 0L,
  val snackMessage: String? = null
)

class TimetableViewModel(application: Application) : AndroidViewModel(application) {

  private val dataSource = TimetableDataSource()
  private val prefsRepo = UserPreferencesRepository(application)

  private val catalogState = MutableStateFlow<TimetableCatalog?>(null)
  private val loadErrorState = MutableStateFlow<String?>(null)
  private val buildingScheduleState = MutableStateFlow(false)
  private val rerunningSetupState = MutableStateFlow(false)
  private val selectedTabState = MutableStateFlow(MainTab.TODAY)
  private val selectedWeekDayState = MutableStateFlow(ScheduleResolver.currentCollegeDayOrMonday())
  private val weekViewModeState = MutableStateFlow(WeekViewMode.AGENDA)
  private val simulatedMomentState = MutableStateFlow<SimulatedMoment?>(null)
  private val clockTickState = MutableStateFlow(0L)
  private val snackMessageState = MutableStateFlow<String?>(null)

  private var cachedWeekKey: WeekCacheKey? = null
  private var cachedWeekBlocks: Map<DayOfWeekKey, List<ScheduleBlock>> = emptyMap()

  init {
    viewModelScope.launch {
      try {
        val loaded = dataSource.loadFromAssets(getApplication())
        catalogState.value = loaded
        prefsRepo.migrateIfNeeded()
        // Prune expired single-date overrides and refresh rolling reminders + widget boundary alarm on launch
        val (_, rawOverrides, _) = prefsRepo.readSnapshot()
        val pruned = ScheduleResolver.pruneExpiredOverrides(rawOverrides)
        if (pruned != rawOverrides) {
          prefsRepo.updateOverrides { ScheduleResolver.pruneExpiredOverrides(it) }
        }
        syncWidgetAndAlarms()
      } catch (e: Exception) {
        loadErrorState.value = "Couldn't load your timetable. Reopen the app to try again."
      }
    }
  }

  /**
   * Called by the Activity only while STARTED (on resume and aligned to minute boundaries)
   * so idle background battery usage stays near zero.
   */
  fun refreshClockNow() {
    clockTickState.value += 1L
  }

  private val dataCombined = combine(
    catalogState,
    prefsRepo.profileFlow,
    prefsRepo.overridesFlow,
    prefsRepo.notificationPrefsFlow,
    loadErrorState
  ) { catalog, profile, overrides, notifPrefs, error ->
    DataBundle(catalog, profile, overrides, notifPrefs, error)
  }

  private val clockCombined = combine(
    simulatedMomentState,
    clockTickState
  ) { sim, tick -> sim to tick }

  private val uiPrefsCombined = combine(
    selectedTabState,
    selectedWeekDayState,
    weekViewModeState,
    snackMessageState
  ) { tab, day, mode, snack ->
    UiBundle(tab, day, mode, snack)
  }

  private val modalStateCombined = combine(
    buildingScheduleState,
    rerunningSetupState
  ) { building, rerunning -> building to rerunning }

  val uiState: StateFlow<TimetableUiState> = combine(
    dataCombined,
    clockCombined,
    uiPrefsCombined,
    modalStateCombined
  ) { data, (simMoment, tick), ui, (isBuilding, isRerunning) ->
    val catalog = data.catalog
    val activeTodayCollegeDay = if (simMoment != null) {
      if (simMoment.isWeekend) null else simMoment.day
    } else {
      ScheduleResolver.currentCollegeDayOrNull()
    }
    if (catalog == null) {
      TimetableUiState(
        isLoading = data.error == null,
        isBuildingSchedule = isBuilding,
        isRerunningSetup = isRerunning,
        loadError = data.error,
        catalog = null,
        profile = data.profile,
        overrides = data.overrides,
        notificationPrefs = data.notifPrefs,
        selectedTab = ui.tab,
        selectedWeekDay = ui.day,
        todayCollegeDay = activeTodayCollegeDay,
        weekViewMode = ui.mode,
        simulatedMoment = simMoment,
        snackMessage = ui.snack
      )
    } else {
      val activeOverrides = ScheduleResolver.pruneExpiredOverrides(data.overrides)
      val todayDateIso = ScheduleResolver.formatIsoDate()
      val cacheKey = WeekCacheKey(catalog, data.profile, activeOverrides, todayDateIso)
      val week = if (cacheKey == cachedWeekKey) {
        cachedWeekBlocks
      } else {
        ScheduleResolver.resolveWeek(catalog, data.profile, activeOverrides).also {
          cachedWeekKey = cacheKey
          cachedWeekBlocks = it
        }
      }
      val today = ScheduleResolver.computeTodaySnapshot(catalog, data.profile, simMoment, activeOverrides)
      TimetableUiState(
        isLoading = false,
        isBuildingSchedule = isBuilding,
        isRerunningSetup = isRerunning,
        loadError = null,
        catalog = catalog,
        profile = data.profile,
        overrides = activeOverrides,
        notificationPrefs = data.notifPrefs,
        selectedTab = ui.tab,
        selectedWeekDay = ui.day,
        todayCollegeDay = activeTodayCollegeDay,
        weekViewMode = ui.mode,
        simulatedMoment = simMoment,
        todaySnapshot = today,
        weekBlocks = week,
        activeClockTick = tick,
        snackMessage = ui.snack
      )
    }
  }.flowOn(Dispatchers.Default)
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = TimetableUiState()
    )

  fun selectTab(tab: MainTab) {
    selectedTabState.value = tab
  }

  fun selectWeekDay(day: DayOfWeekKey) {
    selectedWeekDayState.value = day
  }

  fun jumpWeekToToday() {
    val sim = simulatedMomentState.value
    selectedWeekDayState.value = if (sim != null && !sim.isWeekend) {
      sim.day
    } else {
      ScheduleResolver.currentCollegeDayOrMonday()
    }
  }

  fun setWeekViewMode(mode: WeekViewMode) {
    weekViewModeState.value = mode
  }

  fun setSimulatedMoment(moment: SimulatedMoment?) {
    simulatedMomentState.value = moment
    if (moment != null && !moment.isWeekend) {
      selectedWeekDayState.value = moment.day
    }
  }

  fun clearSnackMessage() {
    snackMessageState.value = null
  }

  fun saveOnboardingProfile(profile: StudentProfile) {
    viewModelScope.launch {
      buildingScheduleState.value = true
      val saved = profile.copy(onboardingCompleted = true)
      prefsRepo.saveProfile(saved)
      rerunningSetupState.value = false
      selectedTabState.value = MainTab.TODAY
      syncWidgetAndAlarms()
      buildingScheduleState.value = false
      snackMessageState.value = "Timetable ready for ${saved.divisionBatchCode}"
    }
  }

  fun updateProfile(transform: (StudentProfile) -> StudentProfile, message: String = "Timetable updated") {
    viewModelScope.launch {
      val next = transform(uiState.value.profile)
      prefsRepo.saveProfile(next)
      snackMessageState.value = message
      syncWidgetAndAlarms()
    }
  }

  fun saveClassNote(overrideKey: String, noteText: String) {
    viewModelScope.launch {
      val cleaned = sanitizeNote(noteText)
      prefsRepo.updateOverrides { cur ->
        val updatedNotes = cur.classNotes.toMutableMap()
        if (cleaned.isEmpty()) updatedNotes.remove(overrideKey) else updatedNotes[overrideKey] = cleaned
        cur.copy(classNotes = updatedNotes)
      }
      snackMessageState.value = if (cleaned.isEmpty()) "Note removed" else "Note saved on this device"
      syncWidgetAndAlarms()
    }
  }

  fun saveCustomMinorRoom(
    block: ScheduleBlock,
    roomText: String,
    applyToAllSubjectSlots: Boolean
  ) {
    viewModelScope.launch {
      val cleaned = sanitizeRoom(roomText)
      val slotKey = "${block.subjectCode}_${block.day.code}_${block.startMinutes}_${block.endMinutes}"
      prefsRepo.updateOverrides { cur ->
        val updated = cur.customMinorRooms.toMutableMap()
        if (cleaned.isEmpty()) {
          updated.remove(slotKey)
          if (applyToAllSubjectSlots) updated.remove(block.subjectCode)
        } else {
          if (applyToAllSubjectSlots) {
            updated[block.subjectCode] = cleaned
          } else {
            updated[slotKey] = cleaned
          }
        }
        cur.copy(customMinorRooms = updated)
      }
      snackMessageState.value = if (cleaned.isEmpty()) "Using listed room" else "Room set to $cleaned"
      syncWidgetAndAlarms()
    }
  }

  fun saveDayOverride(
    overrideKey: String,
    isCanceled: Boolean,
    movedRoom: String,
    appliesToDate: String,
    dateLabel: String = ""
  ) {
    viewModelScope.launch {
      val cleanedRoom = sanitizeRoom(movedRoom)
      val effectiveDate = appliesToDate.ifBlank { ScheduleResolver.formatIsoDate() }
      prefsRepo.updateOverrides { cur ->
        val updated = cur.dayOverrides.toMutableMap()
        if (!isCanceled && cleanedRoom.isEmpty()) {
          updated.remove(overrideKey)
        } else {
          updated[overrideKey] = DayClassOverride(
            isCanceled = isCanceled,
            movedRoom = cleanedRoom,
            appliesToDate = effectiveDate
          )
        }
        ScheduleResolver.pruneExpiredOverrides(cur.copy(dayOverrides = updated))
      }
      val whenLabel = dateLabel.ifBlank { ScheduleResolver.formatShortDateLabel(effectiveDate) }
      snackMessageState.value = when {
        isCanceled -> "Canceled for $whenLabel"
        cleanedRoom.isNotEmpty() -> "Moved to $cleanedRoom for $whenLabel"
        else -> "Class restored"
      }
      syncWidgetAndAlarms()
    }
  }

  private fun sanitizeNote(raw: String): String =
    raw.filter { ch -> ch == '\n' || !ch.isISOControl() }
      .trim()
      .take(MAX_NOTE_LENGTH)

  private fun sanitizeRoom(raw: String): String =
    raw.map { ch -> if (ch.isISOControl()) ' ' else ch }
      .joinToString("")
      .replace(Regex("\\s+"), " ")
      .trim()
      .take(MAX_ROOM_LENGTH)

  companion object {
    const val MAX_NOTE_LENGTH = 500
    const val MAX_ROOM_LENGTH = 40
  }

  fun clearAllLocalEdits() {
    viewModelScope.launch {
      prefsRepo.clearAllOverrides()
      snackMessageState.value = "Notes and room edits reset"
      syncWidgetAndAlarms()
    }
  }

  fun toggleDayOff(dateIso: String, dateLabel: String = "") {
    if (dateIso.isBlank()) return
    viewModelScope.launch {
      var markedOff = false
      prefsRepo.updateOverrides { cur ->
        val next = cur.dayOffDates.toMutableSet()
        markedOff = if (dateIso in next) {
          next.remove(dateIso)
          false
        } else {
          next.add(dateIso)
          true
        }
        ScheduleResolver.pruneExpiredOverrides(cur.copy(dayOffDates = next))
      }
      val label = dateLabel.ifBlank { ScheduleResolver.formatShortDateLabel(dateIso) }
      snackMessageState.value = if (markedOff) {
        "Marked $label as day off"
      } else {
        "Classes restored for $label"
      }
      syncWidgetAndAlarms()
    }
  }

  fun toggleMuteToday(dateIso: String = ScheduleResolver.formatIsoDate()) {
    viewModelScope.launch {
      var muted = false
      prefsRepo.updateOverrides { cur ->
        val next = cur.mutedAlertDates.toMutableSet()
        muted = if (dateIso in next) {
          next.remove(dateIso)
          false
        } else {
          next.add(dateIso)
          true
        }
        ScheduleResolver.pruneExpiredOverrides(cur.copy(mutedAlertDates = next))
      }
      snackMessageState.value = if (muted) {
        "Alerts muted for today"
      } else {
        "Alerts resumed for today"
      }
      syncWidgetAndAlarms()
    }
  }

  fun updateNotificationPrefs(
    classAlerts: Boolean,
    quietSummary: Boolean,
    leadTimeMinutes: Int = uiState.value.notificationPrefs.leadTimeMinutes,
    ongoingRoomAlert: Boolean = uiState.value.notificationPrefs.ongoingRoomAlertEnabled
  ) {
    val normalizedLead = NotificationPrefs.normalizeLeadTime(leadTimeMinutes)
    viewModelScope.launch {
      prefsRepo.setNotificationPrefs(classAlerts, quietSummary, normalizedLead, ongoingRoomAlert)
      syncWidgetAndAlarms()
      snackMessageState.value = when {
        classAlerts && quietSummary -> "$normalizedLead-minute reminders and summaries on"
        classAlerts -> "$normalizedLead-minute class reminders on"
        quietSummary -> "Recess and evening summaries on"
        ongoingRoomAlert -> "Ongoing room notification on"
        else -> "Reminders off"
      }
    }
  }

  fun sendTestReminder() {
    val lead = NotificationPrefs.normalizeLeadTime(uiState.value.notificationPrefs.leadTimeMinutes)
    val snap = uiState.value.todaySnapshot
    val next = when (val hero = snap?.heroStatus) {
      is com.example.data.HeroStatus.Upcoming -> hero.next
      is com.example.data.HeroStatus.InClass -> hero.next ?: hero.current
      is com.example.data.HeroStatus.NextDayPreview -> hero.firstClass
      is com.example.data.HeroStatus.DayOff -> hero.nextFirstClass
      null -> null
    }
    val title = if (next != null) "In $lead min · ${next.title}" else "Have Kya?"
    val body = if (next != null) {
      "${next.startTimeText} · ${next.roomDisplay} · ${next.fullTeacherName}"
    } else {
      "Class reminders are ready on this device."
    }
    ClassReminderScheduler.sendTestAlert(
      getApplication(),
      title,
      body,
      uiState.value.profile.appIconStyle
    )
    snackMessageState.value = "Test reminder sent"
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch {
      prefsRepo.setThemeMode(mode)
    }
  }

  fun setDarkTheme(enabled: Boolean) {
    setThemeMode(if (enabled) ThemeMode.DARK else ThemeMode.LIGHT)
  }

  fun setDynamicColorEnabled(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepo.setDynamicColorEnabled(enabled)
      snackMessageState.value = if (enabled) "Dynamic color on" else "Coral-orange theme active"
    }
  }

  fun setAppIconStyle(style: AppIconStyle) {
    viewModelScope.launch {
      prefsRepo.setAppIconStyle(style)
      AppIconManager.applyIconStyle(getApplication(), style)
      syncWidgetAndAlarms()
      snackMessageState.value = "App icon set to ${style.label}. Home screen may take a moment to update."
    }
  }

  fun rerunOnboarding() {
    // Keep saved profile and scheduled reminders intact until the student taps Save.
    rerunningSetupState.value = true
  }

  fun cancelRerunOnboarding() {
    rerunningSetupState.value = false
  }

  private suspend fun syncWidgetAndAlarms() = withContext(Dispatchers.IO) {
    val ctx = getApplication<Application>()
    NextClassWidgetProvider.requestRefresh(ctx)
    val catalog = catalogState.value ?: return@withContext
    val (profile, overrides, notifPrefs) = prefsRepo.readSnapshot()
    val pruned = ScheduleResolver.pruneExpiredOverrides(overrides)
    if (profile.onboardingCompleted) {
      ClassReminderScheduler.reschedule(ctx, catalog, profile, pruned, notifPrefs)
      WidgetBoundaryScheduler.scheduleNext(ctx, catalog, profile, pruned)
    } else {
      ClassReminderScheduler.cancelAll(ctx)
      WidgetBoundaryScheduler.cancel(ctx)
    }
  }

  fun computeStepsForDraft(draft: OnboardingDraft): List<OnboardingStep> {
    return computeStepsForDraft(draft.toPartialProfile(uiState.value.profile))
  }

  fun computeStepsForDraft(draft: StudentProfile): List<OnboardingStep> {
    val catalog = catalogState.value
    val steps = mutableListOf(
      OnboardingStep.DIVISION,
      OnboardingStep.DIVISION_BATCH,
      OnboardingStep.ELECTIVE_A
    )
    if (catalog == null || ScheduleResolver.requiresElectiveABatch(catalog, draft)) {
      steps += OnboardingStep.ELECTIVE_A_BATCH
    }
    steps += OnboardingStep.ELECTIVE_B
    if (draft.division == Division.D && draft.electiveB == ElectiveB.DIS) {
      steps += OnboardingStep.DIS_SECTION
    }
    if (catalog == null || ScheduleResolver.requiresElectiveBBatch(catalog, draft)) {
      steps += OnboardingStep.ELECTIVE_B_BATCH
    }
    steps += OnboardingStep.MINOR_TRACK
    val track = catalog?.minorTracks?.firstOrNull { it.number == draft.minorTrackNumber }
    if (track?.requiresLabBatch == true) {
      steps += OnboardingStep.ROBOTICS_BATCH
    }
    steps += OnboardingStep.SUMMARY
    return steps
  }

  private data class DataBundle(
    val catalog: TimetableCatalog?,
    val profile: StudentProfile,
    val overrides: ScheduleOverrides,
    val notifPrefs: NotificationPrefs,
    val error: String?
  )

  private data class UiBundle(
    val tab: MainTab,
    val day: DayOfWeekKey,
    val mode: WeekViewMode,
    val snack: String?
  )

  private data class WeekCacheKey(
    val catalog: TimetableCatalog,
    val profile: StudentProfile,
    val overrides: ScheduleOverrides,
    val dateIso: String
  )
}
