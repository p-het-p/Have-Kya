package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.AppIconStyle
import com.example.data.Division
import com.example.data.ElectiveA
import com.example.data.ElectiveB
import com.example.data.NotificationPrefs
import com.example.data.ScheduleOverrides
import com.example.data.StudentProfile
import com.example.data.ThemeMode
import com.example.data.TimetableCatalog
import com.example.domain.ScheduleResolver
import com.example.notifications.ClassReminderScheduler
import com.example.ui.components.EditorialHeader
import com.example.ui.components.IndusBrandMark
import com.example.ui.components.PillSecondaryButton
import com.example.ui.components.TactileSwitch
import com.example.ui.components.TactileTokens
import com.example.ui.components.tactileClickable
import com.example.ui.components.tactilePressScale
import com.example.ui.components.tactileRaised
import com.example.ui.components.tactileWell
import com.example.ui.theme.IndusTheme
import com.example.ui.theme.MonoCodeStyle

private enum class ProfilePickerType {
  DIVISION,
  DIVISION_BATCH,
  ELECTIVE_A,
  ELECTIVE_A_BATCH,
  ELECTIVE_B,
  DIS_SECTION,
  ELECTIVE_B_BATCH,
  MINOR_TRACK,
  ROBOTICS_BATCH
}

@Composable
fun ProfileScreen(
  catalog: TimetableCatalog,
  profile: StudentProfile,
  overrides: ScheduleOverrides,
  notificationPrefs: NotificationPrefs,
  simulatedLabel: String? = null,
  onUpdateProfile: ((StudentProfile) -> StudentProfile, String) -> Unit,
  onUpdateNotificationPrefs: (classAlerts: Boolean, quietSummary: Boolean, leadTimeMinutes: Int, ongoingRoomAlert: Boolean) -> Unit,
  onToggleMuteToday: () -> Unit = {},
  onSendTestAlert: () -> Unit,
  onClearAllOverrides: () -> Unit,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onToggleDynamicColor: (Boolean) -> Unit,
  onSelectAppIconStyle: (AppIconStyle) -> Unit = {},
  onOpenDataAudit: () -> Unit,
  onOpenSimulator: () -> Unit = {},
  onOpenFeedback: () -> Unit = {},
  onRerunOnboarding: () -> Unit
) {
  val ext = IndusTheme.colors
  val context = LocalContext.current
  var activePicker by remember { mutableStateOf<ProfilePickerType?>(null) }
  var pendingNotifAction by remember { mutableStateOf<(() -> Unit)?>(null) }
  var showResetDialog by remember { mutableStateOf(false) }
  val todayIso = remember { ScheduleResolver.formatIsoDate() }
  val isMutedToday = todayIso in overrides.mutedAlertDates
  val exactAlarmsAllowed = remember(notificationPrefs.classAlertsEnabled, notificationPrefs.quietSummaryEnabled) {
    ClassReminderScheduler.canUseExactAlarms(context)
  }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      pendingNotifAction?.invoke()
    }
    pendingNotifAction = null
  }

  fun runWithNotifPermission(action: () -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
      if (granted) {
        action()
      } else {
        pendingNotifAction = action
        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    } else {
      action()
    }
  }

  val reqEA = ScheduleResolver.requiresElectiveABatch(catalog, profile)
  val reqEB = ScheduleResolver.requiresElectiveBBatch(catalog, profile)
  val minorTrack = ScheduleResolver.selectedMinorTrack(catalog, profile)
  val groupShape = RoundedCornerShape(TactileTokens.RadiusCard)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 108.dp)
    ) {
      item(key = "header") {
        EditorialHeader(
          title = "Your\nProfile",
          eyebrow = "${catalog.meta.program} · ${catalog.meta.semester} · ${catalog.meta.term}",
          trailingContent = {
            IndusBrandMark(
              containerSize = 40.dp,
              cornerRadius = 11.dp,
              showGlow = false,
              enableBreathing = false,
              iconStyle = profile.appIconStyle
            )
          }
        )
      }

      // Academic selections
      item(key = "selections") {
        Spacer(modifier = Modifier.height(20.dp))
        SectionLabel("Your classes")
        Spacer(modifier = Modifier.height(8.dp))
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .tactileRaised(shape = groupShape, elevation = 2.5.dp)
        ) {
          ProfileValueRow("Division", "Division ${profile.division.code}", tag = "profile_edit_division") {
            activePicker = ProfilePickerType.DIVISION
          }
          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          ProfileValueRow(
            "Division batch",
            "Batch ${profile.divisionBatch} (${profile.divisionBatchCode})",
            hint = "Used for CNS, DS & SEUML labs",
            tag = "profile_edit_batch"
          ) { activePicker = ProfilePickerType.DIVISION_BATCH }
          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          ProfileValueRow(
            "Core subjects",
            "Data Science, CNS, SEUML, ATCD",
            hint = "Included for everyone",
            showChevron = false,
            onClick = null
          )
          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          ProfileValueRow(
            "Elective A",
            profile.electiveA.fullName,
            hint = if (profile.electiveA == ElectiveA.MAD) "Auto section ${profile.derivedMadSection()}" else "All divisions",
            tag = "profile_edit_elective_a"
          ) { activePicker = ProfilePickerType.ELECTIVE_A }
          if (reqEA) {
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
            ProfileValueRow("${profile.electiveA.key} practical batch", "Batch B${profile.electiveABatch}", tag = "profile_edit_ea_batch") {
              activePicker = ProfilePickerType.ELECTIVE_A_BATCH
            }
          }
          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          ProfileValueRow(
            "Elective B",
            profile.electiveB.fullName,
            hint = if (profile.electiveB == ElectiveB.DIS) "Section ${profile.resolvedDisSection()}" else "All divisions",
            tag = "profile_edit_elective_b"
          ) { activePicker = ProfilePickerType.ELECTIVE_B }
          if (profile.division == Division.D && profile.electiveB == ElectiveB.DIS) {
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
            ProfileValueRow("DIS section (Div D)", "Section ${profile.resolvedDisSection()}", tag = "profile_edit_dis_section") {
              activePicker = ProfilePickerType.DIS_SECTION
            }
          }
          if (reqEB) {
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
            ProfileValueRow("${profile.electiveB.key} practical batch", "Batch B${profile.electiveBBatch}", tag = "profile_edit_eb_batch") {
              activePicker = ProfilePickerType.ELECTIVE_B_BATCH
            }
          }
        }
      }

      // Minor track
      item(key = "minor") {
        Spacer(modifier = Modifier.height(22.dp))
        SectionLabel("Minor track")
        Spacer(modifier = Modifier.height(8.dp))
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .tactileRaised(shape = groupShape, elevation = 2.5.dp)
        ) {
          val minorHint = when {
            minorTrack == null -> "Shows reserved \"Minor slot\" rooms"
            minorTrack.subjects.isEmpty() -> minorTrack.statusNote
            else -> minorTrack.subjects.joinToString(" · ") { it.name }
          }
          ProfileValueRow("Track", minorTrack?.name ?: "None / not decided", hint = minorHint, tag = "profile_edit_minor") {
            activePicker = ProfilePickerType.MINOR_TRACK
          }
          if (minorTrack?.requiresLabBatch == true) {
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
            ProfileValueRow(
              "Robotics lab batch",
              "Lab ${profile.roboticsLabBatch}",
              hint = if (profile.roboticsLabBatch == "B1") "Prof. Hardik Mehta" else "Dr. A D Dhass",
              tag = "profile_edit_robotics_batch"
            ) { activePicker = ProfilePickerType.ROBOTICS_BATCH }
          }
        }
      }

      // Offline reminders & Home Screen Widget
      item(key = "reminders") {
        Spacer(modifier = Modifier.height(22.dp))
        SectionLabel("Reminders & widget")
        Spacer(modifier = Modifier.height(8.dp))
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .tactileRaised(shape = groupShape, elevation = 2.5.dp)
        ) {
          val leadMin = NotificationPrefs.normalizeLeadTime(notificationPrefs.leadTimeMinutes)
          SwitchRow(
            icon = Icons.Outlined.NotificationsActive,
            title = "Next-class reminder",
            subtitle = if (exactAlarmsAllowed) {
              "$leadMin minutes before class · Room & faculty"
            } else {
              "About $leadMin minutes before class · Exact timing off"
            },
            checked = notificationPrefs.classAlertsEnabled,
            tag = "toggle_class_alerts",
            onCheckedChange = { enabled ->
              if (enabled) {
                runWithNotifPermission {
                  onUpdateNotificationPrefs(
                    true,
                    notificationPrefs.quietSummaryEnabled,
                    leadMin,
                    notificationPrefs.ongoingRoomAlertEnabled
                  )
                }
              } else {
                onUpdateNotificationPrefs(
                  false,
                  notificationPrefs.quietSummaryEnabled,
                  leadMin,
                  notificationPrefs.ongoingRoomAlertEnabled
                )
              }
            }
          )
          if (notificationPrefs.classAlertsEnabled) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(start = 45.dp, end = 14.dp, bottom = 10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Lead",
                style = MonoCodeStyle,
                color = ext.inkMuted
              )
              NotificationPrefs.ALLOWED_LEAD_TIMES.forEach { mins ->
                BrowseFilterPill(
                  label = "$mins min",
                  selected = leadMin == mins,
                  onClick = {
                    onUpdateNotificationPrefs(
                      true,
                      notificationPrefs.quietSummaryEnabled,
                      mins,
                      notificationPrefs.ongoingRoomAlertEnabled
                    )
                  }
                )
              }
            }
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
            Box(modifier = Modifier.padding(start = 14.dp)) {
              SwitchRow(
                icon = Icons.Outlined.NotificationsNone,
                title = "Recess & evening summary",
                subtitle = "Quiet update on what's next",
                checked = notificationPrefs.quietSummaryEnabled,
                tag = "toggle_quiet_summary",
                onCheckedChange = { enabled ->
                  if (enabled) {
                    runWithNotifPermission {
                      onUpdateNotificationPrefs(
                        notificationPrefs.classAlertsEnabled,
                        true,
                        leadMin,
                        notificationPrefs.ongoingRoomAlertEnabled
                      )
                    }
                  } else {
                    onUpdateNotificationPrefs(
                      notificationPrefs.classAlertsEnabled,
                      false,
                      leadMin,
                      notificationPrefs.ongoingRoomAlertEnabled
                    )
                  }
                }
              )
            }
          }
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !exactAlarmsAllowed &&
            (notificationPrefs.classAlertsEnabled || notificationPrefs.quietSummaryEnabled)
          ) {
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .tactileClickable(pressedScale = TactileTokens.RowPressScale) {
                  ClassReminderScheduler.openExactAlarmSettings(context)
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Allow exact alarm timing",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
              )
              Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = "Open alarm settings",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
              )
            }
          }
          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          SwitchRow(
            icon = Icons.Outlined.NotificationsNone,
            title = "Ongoing room notification",
            subtitle = "Quiet status showing current or next room",
            checked = notificationPrefs.ongoingRoomAlertEnabled,
            tag = "toggle_ongoing_room_alert",
            onCheckedChange = { enabled ->
              if (enabled) {
                runWithNotifPermission {
                  onUpdateNotificationPrefs(
                    notificationPrefs.classAlertsEnabled,
                    notificationPrefs.quietSummaryEnabled,
                    leadMin,
                    true
                  )
                }
              } else {
                onUpdateNotificationPrefs(
                  notificationPrefs.classAlertsEnabled,
                  notificationPrefs.quietSummaryEnabled,
                  leadMin,
                  false
                )
              }
            }
          )
          if (notificationPrefs.classAlertsEnabled || notificationPrefs.quietSummaryEnabled || notificationPrefs.ongoingRoomAlertEnabled) {
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .tactileClickable(pressedScale = TactileTokens.RowPressScale, onClick = onToggleMuteToday)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("profile_toggle_mute_today"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
              ) {
                Icon(
                  imageVector = Icons.Outlined.NotificationsOff,
                  contentDescription = null,
                  tint = if (isMutedToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(19.dp)
                )
                Column {
                  Text(
                    text = if (isMutedToday) "Alerts muted for today" else "Mute alerts today",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isMutedToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                  )
                  Text(
                    text = if (isMutedToday) "Tap to resume reminders today" else "Silence today without changing settings",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.inkMuted
                  )
                }
              }
              Text(
                text = if (isMutedToday) "Resume" else "Mute",
                style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
              )
            }
          }
          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .tactileClickable(pressedScale = TactileTokens.RowPressScale) { runWithNotifPermission { onSendTestAlert() } }
              .padding(horizontal = 14.dp, vertical = 14.dp)
              .testTag("profile_send_test_alert"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Send test reminder",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.primary
            )
            Icon(
              imageVector = Icons.Outlined.ChevronRight,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(17.dp)
            )
          }
          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.Widgets,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = 2.dp).size(18.dp)
            )
            Column {
              Text(
                text = "Home screen widget",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "Touch and hold the home screen, then add Have Kya? Next Class or Have Kya? Today.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      // Preferences & Transparency
      item(key = "preferences") {
        Spacer(modifier = Modifier.height(22.dp))
        SectionLabel("Appearance & data")
        Spacer(modifier = Modifier.height(8.dp))
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .tactileRaised(shape = groupShape, elevation = 2.5.dp)
        ) {
          ThemeSegmentedRow(
            selected = profile.themeMode,
            onSelect = onSelectThemeMode
          )
          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          AppIconPickerRow(
            selected = profile.appIconStyle,
            onSelect = onSelectAppIconStyle
          )
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
            SwitchRow(
              icon = Icons.Outlined.Palette,
              title = "Dynamic color",
              subtitle = if (profile.dynamicColorEnabled) "Matches your wallpaper" else "Using coral-orange theme",
              checked = profile.dynamicColorEnabled,
              tag = "profile_dynamic_color_toggle",
              onCheckedChange = onToggleDynamicColor
            )
          }
          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .tactileClickable(pressedScale = TactileTokens.RowPressScale, onClick = onOpenSimulator)
              .padding(horizontal = 14.dp, vertical = 14.dp)
              .testTag("open_time_simulator_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.weight(1f)
            ) {
              Icon(
                imageVector = Icons.Outlined.AccessTime,
                contentDescription = null,
                tint = if (simulatedLabel != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
              )
              Column {
                Text(
                  text = "Preview a time",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                  text = if (simulatedLabel != null) "Previewing $simulatedLabel" else "Test how your timetable looks at another time",
                  style = MaterialTheme.typography.bodySmall,
                  color = if (simulatedLabel != null) MaterialTheme.colorScheme.primary else ext.inkMuted
                )
              }
            }
            Icon(
              imageVector = Icons.Outlined.ChevronRight,
              contentDescription = null,
              tint = ext.inkMuted,
              modifier = Modifier.size(17.dp)
            )
          }
          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .tactileClickable(pressedScale = TactileTokens.RowPressScale, onClick = onOpenDataAudit)
              .padding(horizontal = 14.dp, vertical = 14.dp)
              .testTag("profile_data_audit_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.weight(1f)
            ) {
              Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
              )
              Column {
                Text(
                  text = "Source notes",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                  text = "${catalog.meta.auditNotes.size} notes from campus timetables",
                  style = MaterialTheme.typography.bodySmall,
                  color = ext.inkMuted
                )
              }
            }
            Icon(
              imageVector = Icons.Outlined.ChevronRight,
              contentDescription = null,
              tint = ext.inkMuted,
              modifier = Modifier.size(17.dp)
            )
          }
          if (overrides.hasAnyOverrides()) {
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .tactileClickable(pressedScale = TactileTokens.RowPressScale) { showResetDialog = true }
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .testTag("profile_clear_overrides"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
                tint = ext.clash,
                modifier = Modifier.size(19.dp)
              )
              Column {
                Text(
                  text = "Reset all notes and rooms",
                  style = MaterialTheme.typography.titleSmall,
                  color = ext.clash
                )
                Text(
                  text = "Restore every class to its listed room",
                  style = MaterialTheme.typography.bodySmall,
                  color = ext.inkMuted
                )
              }
            }
          }
        }
      }

      // Feedback & diagnostics
      item(key = "feedback") {
        Spacer(modifier = Modifier.height(22.dp))
        SectionLabel("Feedback")
        Spacer(modifier = Modifier.height(8.dp))
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .tactileRaised(shape = groupShape, elevation = 2.5.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .tactileClickable(pressedScale = TactileTokens.RowPressScale, onClick = onOpenFeedback)
              .padding(horizontal = 14.dp, vertical = 14.dp)
              .testTag("profile_open_feedback_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.weight(1f)
            ) {
              Icon(
                imageVector = Icons.Outlined.BugReport,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
              )
              Column {
                Text(
                  text = "Send feedback",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                  text = "Report a bug, wrong room, or idea · Beta ${BuildConfig.VERSION_NAME}",
                  style = MaterialTheme.typography.bodySmall,
                  color = ext.inkMuted
                )
              }
            }
            Icon(
              imageVector = Icons.Outlined.ChevronRight,
              contentDescription = "Open feedback",
              tint = ext.inkMuted,
              modifier = Modifier.size(17.dp)
            )
          }
        }
      }

      item(key = "reset") {
        Spacer(modifier = Modifier.height(22.dp))
        PillSecondaryButton(
          text = "Start setup again",
          onClick = onRerunOnboarding,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_rerun_onboarding")
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Outlined.RestartAlt,
            contentDescription = null,
            tint = ext.inkMuted,
            modifier = Modifier.size(13.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Saved on this device · updates widget and reminders",
            style = MonoCodeStyle,
            color = ext.inkMuted
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Aksh Studios · Beta ${BuildConfig.VERSION_NAME}",
          style = MonoCodeStyle,
          color = ext.inkMuted.copy(alpha = 0.8f),
          textAlign = androidx.compose.ui.text.style.TextAlign.Center,
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
  }

  when (activePicker) {
    ProfilePickerType.DIVISION -> OptionPickerSheet(
      title = "Select division",
      options = Division.entries.map { PickerOption(it.code, "Division ${it.code}", "B.Tech CE · Sem VI") },
      selectedId = profile.division.code,
      onSelect = { id ->
        val div = Division.fromCode(id)
        onUpdateProfile({ it.copy(division = div) }, "Switched to Division ${div.code}")
        activePicker = null
      },
      onDismiss = { activePicker = null }
    )
    ProfilePickerType.DIVISION_BATCH -> OptionPickerSheet(
      title = "Division batch",
      options = listOf(
        PickerOption("1", "Batch 1 (${profile.division.code}1)", "CNS, DS, SEUML practicals"),
        PickerOption("2", "Batch 2 (${profile.division.code}2)", "CNS, DS, SEUML practicals")
      ),
      selectedId = profile.divisionBatch.toString(),
      onSelect = { id ->
        val b = id.toIntOrNull() ?: 1
        onUpdateProfile({ it.copy(divisionBatch = b) }, "Batch updated to ${profile.division.code}$b")
        activePicker = null
      },
      onDismiss = { activePicker = null }
    )
    ProfilePickerType.ELECTIVE_A -> OptionPickerSheet(
      title = "Choose Elective A",
      options = ElectiveA.entries.map {
        PickerOption(it.key, it.fullName, "${it.code}${if (it.shortTag.isNotBlank()) " · ${it.shortTag}" else ""}")
      },
      selectedId = profile.electiveA.key,
      onSelect = { id ->
        val e = ElectiveA.fromKey(id)
        onUpdateProfile({ it.copy(electiveA = e) }, "Elective A set to ${e.key}")
        activePicker = null
      },
      onDismiss = { activePicker = null }
    )
    ProfilePickerType.ELECTIVE_A_BATCH -> OptionPickerSheet(
      title = "${profile.electiveA.key} practical batch",
      options = listOf(PickerOption("1", "Batch B1", ""), PickerOption("2", "Batch B2", "")),
      selectedId = profile.electiveABatch.toString(),
      onSelect = { id ->
        val b = id.toIntOrNull() ?: 1
        onUpdateProfile({ it.copy(electiveABatch = b) }, "${profile.electiveA.key} batch set to B$b")
        activePicker = null
      },
      onDismiss = { activePicker = null }
    )
    ProfilePickerType.ELECTIVE_B -> OptionPickerSheet(
      title = "Choose Elective B",
      options = ElectiveB.entries.map { PickerOption(it.key, it.fullName, "${it.code} · ${it.shortTag}") },
      selectedId = profile.electiveB.key,
      onSelect = { id ->
        val e = ElectiveB.fromKey(id)
        onUpdateProfile({ it.copy(electiveB = e) }, "Elective B set to ${e.key}")
        activePicker = null
      },
      onDismiss = { activePicker = null }
    )
    ProfilePickerType.DIS_SECTION -> OptionPickerSheet(
      title = "DIS section for Division D",
      options = listOf(
        PickerOption("S1", "Section S1", "Shared with Division A · Dr. Rakhi Mutha"),
        PickerOption("S3", "Section S3", "Shared with Division C · Ms. Shwetal Sathwara")
      ),
      selectedId = profile.disSectionForDivD,
      onSelect = { sec ->
        onUpdateProfile({ it.copy(disSectionForDivD = sec) }, "DIS section set to $sec")
        activePicker = null
      },
      onDismiss = { activePicker = null }
    )
    ProfilePickerType.ELECTIVE_B_BATCH -> OptionPickerSheet(
      title = "${profile.electiveB.key} practical batch",
      options = listOf(PickerOption("1", "Batch B1", ""), PickerOption("2", "Batch B2", "")),
      selectedId = profile.electiveBBatch.toString(),
      onSelect = { id ->
        val b = id.toIntOrNull() ?: 1
        onUpdateProfile({ it.copy(electiveBBatch = b) }, "${profile.electiveB.key} batch set to B$b")
        activePicker = null
      },
      onDismiss = { activePicker = null }
    )
    ProfilePickerType.MINOR_TRACK -> OptionPickerSheet(
      title = "Select minor track",
      options = listOf(PickerOption("NONE", "None / not decided", "Keeps reserved lectures labeled \"Minor slot\"")) +
        catalog.minorTracks.map {
          val desc = if (it.subjects.isEmpty()) it.statusNote else it.subjects.joinToString(" · ") { s -> s.name }
          PickerOption(it.number.toString(), it.name, "Track #${it.number} · $desc")
        },
      selectedId = profile.minorTrackNumber?.toString() ?: "NONE",
      onSelect = { id ->
        val num = if (id == "NONE") null else id.toIntOrNull()
        val label = catalog.minorTracks.firstOrNull { it.number == num }?.name ?: "None"
        onUpdateProfile({ it.copy(minorTrackNumber = num) }, "Minor set to $label")
        activePicker = null
      },
      onDismiss = { activePicker = null }
    )
    ProfilePickerType.ROBOTICS_BATCH -> OptionPickerSheet(
      title = "Robotics lab batch",
      options = listOf(
        PickerOption("B1", "Lab Batch B1", "Prof. Hardik Mehta"),
        PickerOption("B2", "Lab Batch B2", "Dr. A D Dhass")
      ),
      selectedId = profile.roboticsLabBatch,
      onSelect = { batch ->
        onUpdateProfile({ it.copy(roboticsLabBatch = batch) }, "Robotics lab set to $batch")
        activePicker = null
      },
      onDismiss = { activePicker = null }
    )
    null -> Unit
  }

  if (showResetDialog) {
    val summaryParts = buildList {
      if (overrides.noteCount > 0) add("${overrides.noteCount} ${if (overrides.noteCount == 1) "note" else "notes"}")
      if (overrides.customRoomCount > 0) add("${overrides.customRoomCount} custom minor ${if (overrides.customRoomCount == 1) "room" else "rooms"}")
      if (overrides.dayOverrideCount > 0) add("${overrides.dayOverrideCount} dated class ${if (overrides.dayOverrideCount == 1) "change" else "changes"}")
      if (overrides.dayOffCount > 0) add("${overrides.dayOffCount} ${if (overrides.dayOffCount == 1) "day off" else "days off"}")
      if (overrides.mutedAlertDates.isNotEmpty()) add("muted alert dates")
    }
    AlertDialog(
      onDismissRequest = { showResetDialog = false },
      containerColor = ext.overlay,
      title = { Text("Reset notes and rooms?") },
      text = {
        Text(
          text = "This removes ${summaryParts.joinToString(", ")} saved on this device and restores every class to its listed room.",
          style = MaterialTheme.typography.bodyMedium
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showResetDialog = false
            onClearAllOverrides()
          }
        ) {
          Text("Reset", color = ext.clash)
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetDialog = false }) {
          Text("Cancel")
        }
      }
    )
  }
}

@Composable
private fun SwitchRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  tag: String,
  onCheckedChange: (Boolean) -> Unit
) {
  val ext = IndusTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .tactileClickable(pressedScale = TactileTokens.RowPressScale) { onCheckedChange(!checked) }
      .padding(horizontal = 14.dp, vertical = 10.dp)
      .testTag(tag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.weight(1f)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(19.dp)
      )
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onBackground
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = ext.inkMuted
        )
      }
    }
    Spacer(modifier = Modifier.width(8.dp))
    TactileSwitch(
      checked = checked,
      onCheckedChange = onCheckedChange
    )
  }
}

@Composable
private fun SectionLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    color = IndusTheme.colors.inkMuted,
    modifier = Modifier.padding(horizontal = 4.dp)
  )
}

@Composable
private fun ProfileValueRow(
  label: String,
  value: String,
  hint: String = "",
  showChevron: Boolean = true,
  tag: String = "",
  onClick: (() -> Unit)?
) {
  val ext = IndusTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .then(if (onClick != null) Modifier.tactileClickable(pressedScale = TactileTokens.RowPressScale, onClick = onClick) else Modifier)
      .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
      .padding(horizontal = 14.dp, vertical = 13.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MonoCodeStyle,
        color = ext.inkMuted
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onBackground
      )
      if (hint.isNotBlank()) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = hint,
          style = MaterialTheme.typography.bodySmall,
          color = ext.inkMuted
        )
      }
    }
    if (showChevron) {
      Icon(
        imageVector = Icons.Outlined.ChevronRight,
        contentDescription = "Edit $label",
        tint = ext.inkMuted,
        modifier = Modifier.size(17.dp)
      )
    }
  }
}

@Composable
private fun ThemeSegmentedRow(
  selected: ThemeMode,
  onSelect: (ThemeMode) -> Unit
) {
  val ext = IndusTheme.colors
  val haptic = LocalHapticFeedback.current
  val modes = remember {
    listOf(
      Triple(ThemeMode.LIGHT, Icons.Outlined.LightMode, "profile_theme_light"),
      Triple(ThemeMode.SYSTEM, Icons.Outlined.Contrast, "profile_theme_system"),
      Triple(ThemeMode.DARK, Icons.Outlined.DarkMode, "profile_theme_dark")
    )
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Text(
      text = "Appearance",
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onBackground
    )
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .tactileWell(
          shape = TactileTokens.Pill,
          fill = ext.well,
          borderColor = ext.hairline
        )
        .padding(4.dp)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        modes.forEach { (mode, icon, tag) ->
          val isSelected = selected == mode
          val weight by animateFloatAsState(
            targetValue = if (isSelected) 1.55f else 1f,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
            label = "theme_seg_weight_${mode.storageValue}"
          )
          val interactionSource = remember { MutableInteractionSource() }
          val thumbModifier = if (isSelected) {
            Modifier.tactileRaised(
              shape = TactileTokens.Pill,
              fill = ext.raised,
              borderColor = ext.hairlineStrong,
              elevation = 2.5.dp
            )
          } else {
            Modifier.clip(TactileTokens.Pill)
          }

          Row(
            modifier = Modifier
              .weight(weight)
              .minimumInteractiveComponentSize()
              .heightIn(min = 44.dp)
              .tactilePressScale(interactionSource = interactionSource, pressedScale = TactileTokens.CompactPressScale)
              .then(thumbModifier)
              .selectable(
                selected = isSelected,
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.RadioButton,
                onClick = {
                  if (!isSelected) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(mode)
                  }
                }
              )
              .padding(horizontal = if (isSelected) 14.dp else 8.dp)
              .testTag(tag),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = icon,
              contentDescription = mode.label,
              tint = if (isSelected) MaterialTheme.colorScheme.onBackground else ext.inkMuted,
              modifier = Modifier.size(if (isSelected) 17.dp else 19.dp)
            )
            AnimatedVisibility(
              visible = isSelected,
              enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)),
              exit = fadeOut(spring(stiffness = Spring.StiffnessHigh))
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = mode.label,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.onBackground,
                  maxLines = 1
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AppIconPickerRow(
  selected: AppIconStyle,
  onSelect: (AppIconStyle) -> Unit
) {
  val ext = IndusTheme.colors
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Text(
      text = "App icon",
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onBackground
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.Top
    ) {
      AppIconSquircleOption(
        label = "Dark",
        iconRes = R.drawable.app_icon_dark,
        backdropColor = Color.Black,
        selected = selected == AppIconStyle.DARK,
        onClick = { onSelect(AppIconStyle.DARK) },
        tag = "profile_app_icon_dark"
      )
      AppIconSquircleOption(
        label = "Light",
        iconRes = R.drawable.app_icon_light,
        backdropColor = Color.White,
        selected = selected == AppIconStyle.LIGHT,
        onClick = { onSelect(AppIconStyle.LIGHT) },
        tag = "profile_app_icon_light"
      )
    }
  }
}

@Composable
private fun AppIconSquircleOption(
  label: String,
  iconRes: Int,
  backdropColor: Color,
  selected: Boolean,
  onClick: () -> Unit,
  tag: String
) {
  val ext = IndusTheme.colors
  val haptic = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val outerShape = RoundedCornerShape(19.dp)
  val innerShape = RoundedCornerShape(15.dp)

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .tactilePressScale(interactionSource = interactionSource, pressedScale = TactileTokens.CompactPressScale)
      .selectable(
        selected = selected,
        interactionSource = interactionSource,
        indication = ripple(bounded = false, radius = 44.dp),
        role = Role.RadioButton,
        onClick = {
          if (!selected) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
          }
        }
      )
      .testTag(tag)
  ) {
    Box(
      modifier = Modifier.size(78.dp),
      contentAlignment = Alignment.Center
    ) {
      Box(
        modifier = Modifier
          .size(68.dp)
          .clip(outerShape)
          .border(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.onBackground else ext.hairlineStrong,
            shape = outerShape
          )
          .padding(3.5.dp),
        contentAlignment = Alignment.Center
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .clip(innerShape)
            .background(backdropColor)
            .border(TactileTokens.Hairline, ext.hairline, innerShape)
        ) {
          Image(
            painter = painterResource(id = iconRes),
            contentDescription = "$label app icon",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
        }
      }

      if (selected) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .size(24.dp)
            .clip(CircleShape)
            .background(ext.raised)
            .padding(2.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onBackground),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = "Selected",
            tint = ext.raised,
            modifier = Modifier.size(13.dp)
          )
        }
      }
    }

    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
      ),
      color = if (selected) MaterialTheme.colorScheme.onBackground else ext.inkMuted
    )
  }
}


