package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.timetableDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "indus_timetable_prefs"
)

class UserPreferencesRepository(private val context: Context) {

  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val overridesAdapter = moshi.adapter(ScheduleOverrides::class.java)

  private object Keys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val DIVISION = stringPreferencesKey("division")
    val DIVISION_BATCH = intPreferencesKey("division_batch")
    val ELECTIVE_A = stringPreferencesKey("elective_a")
    val ELECTIVE_B = stringPreferencesKey("elective_b")
    val ELECTIVE_A_BATCH = intPreferencesKey("elective_a_batch")
    val ELECTIVE_B_BATCH = intPreferencesKey("elective_b_batch")
    val DIS_SECTION_DIV_D = stringPreferencesKey("dis_section_div_d")
    val MINOR_TRACK_NUMBER = intPreferencesKey("minor_track_number")
    val ROBOTICS_LAB_BATCH = stringPreferencesKey("robotics_lab_batch")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DARK_THEME = booleanPreferencesKey("dark_theme")
    val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
    val APP_ICON_STYLE = stringPreferencesKey("app_icon_style")
    val OVERRIDES_JSON = stringPreferencesKey("schedule_overrides_json")
    val CLASS_ALERTS_ENABLED = booleanPreferencesKey("class_alerts_enabled")
    val QUIET_SUMMARY_ENABLED = booleanPreferencesKey("quiet_summary_enabled")
    val LEAD_TIME_MINUTES = intPreferencesKey("lead_time_minutes")
    val ONGOING_ROOM_ALERT_ENABLED = booleanPreferencesKey("ongoing_room_alert_enabled")
    val TIMETABLE_DATA_VERSION = intPreferencesKey("timetable_data_version")
  }

  companion object {
    const val CURRENT_TIMETABLE_DATA_VERSION = 2

    fun migrateMinorTrackNumber(raw: Int, dataVersion: Int): Int {
      if (dataVersion >= CURRENT_TIMETABLE_DATA_VERSION || raw <= 0) return raw
      return when (raw) {
        8 -> 7
        9 -> 8
        11 -> 9
        else -> raw
      }
    }
  }

  val profileFlow: Flow<StudentProfile> = context.timetableDataStore.data.map { prefs ->
    mapProfile(prefs)
  }

  val overridesFlow: Flow<ScheduleOverrides> = context.timetableDataStore.data.map { prefs ->
    mapOverrides(prefs)
  }

  val notificationPrefsFlow: Flow<NotificationPrefs> = context.timetableDataStore.data.map { prefs ->
    mapNotificationPrefs(prefs)
  }

  suspend fun readSnapshot(): Triple<StudentProfile, ScheduleOverrides, NotificationPrefs> {
    val prefs = context.timetableDataStore.data.first()
    return Triple(
      mapProfile(prefs),
      mapOverrides(prefs),
      mapNotificationPrefs(prefs)
    )
  }

  private fun mapNotificationPrefs(prefs: Preferences): NotificationPrefs = NotificationPrefs(
    classAlertsEnabled = prefs[Keys.CLASS_ALERTS_ENABLED] ?: false,
    quietSummaryEnabled = prefs[Keys.QUIET_SUMMARY_ENABLED] ?: false,
    leadTimeMinutes = NotificationPrefs.normalizeLeadTime(prefs[Keys.LEAD_TIME_MINUTES] ?: 10),
    ongoingRoomAlertEnabled = prefs[Keys.ONGOING_ROOM_ALERT_ENABLED] ?: false
  )

  private fun mapProfile(prefs: Preferences): StudentProfile {
    val dataVersion = prefs[Keys.TIMETABLE_DATA_VERSION] ?: 0
    val minorRaw = migrateMinorTrackNumber(prefs[Keys.MINOR_TRACK_NUMBER] ?: -1, dataVersion)
    val legacyDark = prefs[Keys.DARK_THEME]
    val themeMode = ThemeMode.fromStorage(prefs[Keys.THEME_MODE], legacyDark)
    return StudentProfile(
      onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
      division = Division.fromCode(prefs[Keys.DIVISION] ?: Division.A.code),
      divisionBatch = (prefs[Keys.DIVISION_BATCH] ?: 1).coerceIn(1, 2),
      electiveA = ElectiveA.fromKey(prefs[Keys.ELECTIVE_A] ?: ElectiveA.AJT.key),
      electiveB = ElectiveB.fromKey(prefs[Keys.ELECTIVE_B] ?: ElectiveB.IOT.key),
      electiveABatch = (prefs[Keys.ELECTIVE_A_BATCH] ?: 1).coerceIn(1, 2),
      electiveBBatch = (prefs[Keys.ELECTIVE_B_BATCH] ?: 1).coerceIn(1, 2),
      disSectionForDivD = prefs[Keys.DIS_SECTION_DIV_D] ?: "S1",
      minorTrackNumber = if (minorRaw > 0) minorRaw else null,
      roboticsLabBatch = prefs[Keys.ROBOTICS_LAB_BATCH] ?: "B1",
      themeMode = themeMode,
      darkTheme = themeMode == ThemeMode.DARK,
      dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
      appIconStyle = AppIconStyle.fromStorage(prefs[Keys.APP_ICON_STYLE])
    )
  }

  suspend fun migrateIfNeeded() {
    context.timetableDataStore.edit { prefs ->
      val currentVer = prefs[Keys.TIMETABLE_DATA_VERSION] ?: 0
      if (currentVer < CURRENT_TIMETABLE_DATA_VERSION) {
        val rawMinor = prefs[Keys.MINOR_TRACK_NUMBER] ?: -1
        if (rawMinor > 0) {
          prefs[Keys.MINOR_TRACK_NUMBER] = migrateMinorTrackNumber(rawMinor, currentVer)
        }
        prefs[Keys.TIMETABLE_DATA_VERSION] = CURRENT_TIMETABLE_DATA_VERSION
      }
    }
  }

  private fun mapOverrides(prefs: Preferences): ScheduleOverrides {
    val raw = prefs[Keys.OVERRIDES_JSON].orEmpty()
    if (raw.isBlank()) return ScheduleOverrides()
    return runCatching { overridesAdapter.fromJson(raw) }.getOrNull() ?: ScheduleOverrides()
  }

  suspend fun saveProfile(profile: StudentProfile) {
    context.timetableDataStore.edit { prefs ->
      prefs[Keys.ONBOARDING_COMPLETED] = profile.onboardingCompleted
      prefs[Keys.DIVISION] = profile.division.code
      prefs[Keys.DIVISION_BATCH] = profile.divisionBatch.coerceIn(1, 2)
      prefs[Keys.ELECTIVE_A] = profile.electiveA.key
      prefs[Keys.ELECTIVE_B] = profile.electiveB.key
      prefs[Keys.ELECTIVE_A_BATCH] = profile.electiveABatch.coerceIn(1, 2)
      prefs[Keys.ELECTIVE_B_BATCH] = profile.electiveBBatch.coerceIn(1, 2)
      prefs[Keys.DIS_SECTION_DIV_D] = profile.disSectionForDivD
      prefs[Keys.MINOR_TRACK_NUMBER] = profile.minorTrackNumber ?: -1
      prefs[Keys.ROBOTICS_LAB_BATCH] = profile.roboticsLabBatch
      prefs[Keys.THEME_MODE] = profile.themeMode.storageValue
      prefs[Keys.DARK_THEME] = profile.themeMode == ThemeMode.DARK
      prefs[Keys.DYNAMIC_COLOR_ENABLED] = profile.dynamicColorEnabled
      prefs[Keys.APP_ICON_STYLE] = profile.appIconStyle.storageValue
      prefs[Keys.TIMETABLE_DATA_VERSION] = CURRENT_TIMETABLE_DATA_VERSION
    }
  }

  suspend fun updateOverrides(transform: (ScheduleOverrides) -> ScheduleOverrides) {
    context.timetableDataStore.edit { prefs ->
      val current = mapOverrides(prefs)
      val next = transform(current)
      prefs[Keys.OVERRIDES_JSON] = overridesAdapter.toJson(next)
    }
  }

  suspend fun clearAllOverrides() {
    context.timetableDataStore.edit { prefs ->
      prefs.remove(Keys.OVERRIDES_JSON)
    }
  }

  suspend fun setNotificationPrefs(
    classAlerts: Boolean,
    quietSummary: Boolean,
    leadTimeMinutes: Int = 10,
    ongoingRoomAlert: Boolean = false
  ) {
    context.timetableDataStore.edit { prefs ->
      prefs[Keys.CLASS_ALERTS_ENABLED] = classAlerts
      prefs[Keys.QUIET_SUMMARY_ENABLED] = quietSummary
      prefs[Keys.LEAD_TIME_MINUTES] = NotificationPrefs.normalizeLeadTime(leadTimeMinutes)
      prefs[Keys.ONGOING_ROOM_ALERT_ENABLED] = ongoingRoomAlert
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.timetableDataStore.edit { prefs ->
      prefs[Keys.THEME_MODE] = mode.storageValue
      prefs[Keys.DARK_THEME] = mode == ThemeMode.DARK
    }
  }

  suspend fun setDarkTheme(enabled: Boolean) {
    setThemeMode(if (enabled) ThemeMode.DARK else ThemeMode.LIGHT)
  }

  suspend fun setDynamicColorEnabled(enabled: Boolean) {
    context.timetableDataStore.edit { prefs ->
      prefs[Keys.DYNAMIC_COLOR_ENABLED] = enabled
    }
  }

  suspend fun setAppIconStyle(style: AppIconStyle) {
    context.timetableDataStore.edit { prefs ->
      prefs[Keys.APP_ICON_STYLE] = style.storageValue
    }
  }

  suspend fun resetOnboarding() {
    context.timetableDataStore.edit { prefs ->
      prefs[Keys.ONBOARDING_COMPLETED] = false
    }
  }
}
