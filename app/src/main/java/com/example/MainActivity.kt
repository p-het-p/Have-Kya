package com.example

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.data.HeroStatus
import com.example.data.OnboardingDraft
import com.example.data.ScheduleBlock
import com.example.data.ThemeMode
import com.example.domain.ScheduleResolver
import com.example.ui.components.FloatingPillBottomBar
import com.example.ui.components.IndusBrandMark
import com.example.ui.components.TimetableLoadingSkeleton
import com.example.ui.screens.BrowseScreen
import com.example.ui.screens.ClassDetailSheet
import com.example.ui.screens.DataAuditSheet
import com.example.ui.screens.FEEDBACK_EMAIL_TO
import com.example.ui.screens.FeedbackSheet
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TimeSimulatorSheet
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.WeekScreen
import com.example.ui.theme.IndusTheme
import com.example.ui.theme.IndusTimetableTheme
import com.example.viewmodel.MainTab
import com.example.viewmodel.TimetableViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: TimetableViewModel = viewModel()
      val state by viewModel.uiState.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()
      val resolvedDarkTheme = when (state.profile.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
      }

      LaunchedEffect(resolvedDarkTheme) {
        val barStyle = if (resolvedDarkTheme) {
          SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
          SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          window.isNavigationBarContrastEnforced = false
        }
      }

      IndusTimetableTheme(
        darkTheme = resolvedDarkTheme,
        dynamicColor = state.profile.dynamicColorEnabled
      ) {
        IndusTimetableRoot(viewModel = viewModel)
      }
    }
  }
}

@Composable
private fun IndusTimetableRoot(viewModel: TimetableViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val lifecycleOwner = LocalLifecycleOwner.current

  var selectedDetailBlock by remember { mutableStateOf<ScheduleBlock?>(null) }
  var showSimulatorSheet by remember { mutableStateOf(false) }
  var showDataAuditSheet by remember { mutableStateOf(false) }
  var showFeedbackSheet by remember { mutableStateOf(false) }

  LaunchedEffect(lifecycleOwner, viewModel) {
    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
      while (true) {
        viewModel.refreshClockNow()
        val nowMs = System.currentTimeMillis()
        val delayToNextMinuteMs = (60_000L - (nowMs % 60_000L)) + 150L
        delay(delayToNextMinuteMs)
      }
    }
  }

  LaunchedEffect(state.snackMessage) {
    val msg = state.snackMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
      viewModel.clearSnackMessage()
    }
  }

  val catalog = state.catalog
  if (state.loadError != null) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .padding(horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(top = 48.dp, bottom = 32.dp)
      ) {
        com.example.ui.components.EditorialHeader(
          title = "Couldn't load\ntimetable",
          eyebrow = "Reopen the app to try again",
          eyebrowColor = MaterialTheme.colorScheme.error,
          trailingContent = {
            IndusBrandMark(containerSize = 42.dp, cornerRadius = 11.dp, showGlow = false, enableBreathing = false)
          }
        )
        Text(
          text = state.loadError ?: "Couldn't load your timetable. Reopen the app to try again.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 18.dp)
        )
      }
    }
    return
  }

  if (state.isLoading || catalog == null) {
    TimetableLoadingSkeleton(
      statusTitle = "Have Kya?",
      statusSubtitle = "Preparing your timetable…",
      showBrandMark = true
    )
    return
  }

  if (state.isBuildingSchedule) {
    TimetableLoadingSkeleton(
      statusTitle = "Setting up\nyour timetable",
      statusSubtitle = "Loading ${state.profile.divisionBatchCode} classes and labs…",
      showBrandMark = true
    )
    return
  }

  if (!state.profile.onboardingCompleted) {
    OnboardingScreen(
      catalog = catalog,
      initialDraft = remember { OnboardingDraft() },
      baseProfile = state.profile,
      isRerunning = false,
      computeSteps = viewModel::computeStepsForDraft,
      onComplete = viewModel::saveOnboardingProfile,
      onCancel = null
    )
    return
  }

  if (state.isRerunningSetup) {
    OnboardingScreen(
      catalog = catalog,
      initialDraft = remember(state.profile) { OnboardingDraft.fromProfile(state.profile) },
      baseProfile = state.profile,
      isRerunning = true,
      computeSteps = viewModel::computeStepsForDraft,
      onComplete = viewModel::saveOnboardingProfile,
      onCancel = viewModel::cancelRerunOnboarding
    )
    return
  }

  BackHandler(enabled = state.selectedTab != MainTab.TODAY) {
    viewModel.selectTab(MainTab.TODAY)
  }

  val context = androidx.compose.ui.platform.LocalContext.current
  val hasLiveClass = state.todaySnapshot?.heroStatus is HeroStatus.InClass
  val todayCollegeDayOrNull = state.todayCollegeDay
  val todayIso = remember(state.activeClockTick) { ScheduleResolver.formatIsoDate() }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    AnimatedContent(
      targetState = state.selectedTab,
      transitionSpec = {
        fadeIn(animationSpec = tween(150)).togetherWith(fadeOut(animationSpec = tween(120)))
      },
      label = "main_tab_transition",
      modifier = Modifier.fillMaxSize()
    ) { tab ->
      when (tab) {
        MainTab.TODAY -> {
          state.todaySnapshot?.let { snapshot ->
            TodayScreen(
              profile = state.profile,
              snapshot = snapshot,
              simulatedMoment = state.simulatedMoment,
              isAlertsMutedToday = todayIso in state.overrides.mutedAlertDates,
              onClearSimulator = { viewModel.setSimulatedMoment(null) },
              onToggleDayOff = viewModel::toggleDayOff,
              onShareDay = {
                val text = ScheduleResolver.formatDayScheduleText(
                  profile = state.profile,
                  day = snapshot.shownDay,
                  dateLabel = snapshot.shownDateLabel,
                  blocks = snapshot.blocks,
                  isDayOff = snapshot.isDayOff
                )
                sharePlainText(context, "Have Kya? · ${snapshot.shownDay.fullName}", text)
              },
              onToggleCancelBlock = { block ->
                viewModel.saveDayOverride(
                  overrideKey = block.overrideKey,
                  isCanceled = !block.isCanceled,
                  movedRoom = if (block.isMovedRoom) block.roomDisplay else "",
                  appliesToDate = block.overrideDateIso,
                  dateLabel = block.overrideDateLabel
                )
              },
              onSelectBlock = { selectedDetailBlock = it }
            )
          }
        }
        MainTab.WEEK -> {
          WeekScreen(
            profile = state.profile,
            catalog = catalog,
            weekBlocks = state.weekBlocks,
            selectedDay = state.selectedWeekDay,
            todayCollegeDay = todayCollegeDayOrNull,
            viewMode = state.weekViewMode,
            dayOffDates = state.overrides.dayOffDates,
            onSelectDay = viewModel::selectWeekDay,
            onJumpToToday = viewModel::jumpWeekToToday,
            onChangeViewMode = viewModel::setWeekViewMode,
            onToggleDayOff = viewModel::toggleDayOff,
            onShareWeek = {
              val text = ScheduleResolver.formatWeekScheduleText(
                profile = state.profile,
                weekBlocks = state.weekBlocks,
                dayOffDates = state.overrides.dayOffDates
              )
              sharePlainText(context, "Have Kya? · Weekly schedule", text)
            },
            onToggleCancelBlock = { block ->
              viewModel.saveDayOverride(
                overrideKey = block.overrideKey,
                isCanceled = !block.isCanceled,
                movedRoom = if (block.isMovedRoom) block.roomDisplay else "",
                appliesToDate = block.overrideDateIso,
                dateLabel = block.overrideDateLabel
              )
            },
            onSelectBlock = { selectedDetailBlock = it }
          )
        }
        MainTab.BROWSE -> {
          BrowseScreen(
            catalog = catalog,
            myOverrides = state.overrides,
            onSelectBlock = { selectedDetailBlock = it }
          )
        }
        MainTab.PROFILE -> {
          ProfileScreen(
            catalog = catalog,
            profile = state.profile,
            overrides = state.overrides,
            notificationPrefs = state.notificationPrefs,
            simulatedLabel = state.simulatedMoment?.displayLabel,
            onUpdateProfile = viewModel::updateProfile,
            onUpdateNotificationPrefs = viewModel::updateNotificationPrefs,
            onToggleMuteToday = { viewModel.toggleMuteToday() },
            onSendTestAlert = viewModel::sendTestReminder,
            onClearAllOverrides = viewModel::clearAllLocalEdits,
            onSelectThemeMode = viewModel::setThemeMode,
            onToggleDynamicColor = viewModel::setDynamicColorEnabled,
            onSelectAppIconStyle = viewModel::setAppIconStyle,
            onOpenDataAudit = { showDataAuditSheet = true },
            onOpenSimulator = { showSimulatorSheet = true },
            onOpenFeedback = { showFeedbackSheet = true },
            onRerunOnboarding = viewModel::rerunOnboarding
          )
        }
      }
    }

    FloatingPillBottomBar(
      selectedTab = state.selectedTab,
      hasLiveClass = hasLiveClass,
      onSelectTab = viewModel::selectTab,
      modifier = Modifier.align(Alignment.BottomCenter)
    )

    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(bottom = 86.dp, start = 20.dp, end = 20.dp)
    ) { data ->
      Snackbar(
        shape = RoundedCornerShape(999.dp),
        containerColor = MaterialTheme.colorScheme.onBackground,
        contentColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.border(1.dp, IndusTheme.colors.borderStrong, RoundedCornerShape(999.dp))
      ) {
        Text(
          text = data.visuals.message,
          style = MaterialTheme.typography.labelMedium
        )
      }
    }
  }

  selectedDetailBlock?.let { block ->
    ClassDetailSheet(
      block = block,
      onSaveNote = viewModel::saveClassNote,
      onSaveMinorRoom = viewModel::saveCustomMinorRoom,
      onSaveDayOverride = viewModel::saveDayOverride,
      onDismiss = { selectedDetailBlock = null }
    )
  }

  if (showSimulatorSheet) {
    TimeSimulatorSheet(
      currentSimulated = state.simulatedMoment,
      onApply = viewModel::setSimulatedMoment,
      onDismiss = { showSimulatorSheet = false }
    )
  }

  if (showDataAuditSheet) {
    DataAuditSheet(
      notes = catalog.meta.auditNotes,
      onDismiss = { showDataAuditSheet = false }
    )
  }

  if (showFeedbackSheet) {
    FeedbackSheet(
      profile = state.profile,
      overrides = state.overrides,
      notificationPrefs = state.notificationPrefs,
      onCopyReport = { report ->
        copyPlainText(context, "Have Kya? Feedback", report)
        scope.launch {
          snackbarHostState.showSnackbar(
            message = "Report copied to clipboard",
            duration = SnackbarDuration.Short
          )
        }
      },
      onShareReport = { subject, body ->
        val openedEmail = openFeedbackEmail(
          context = context,
          recipient = FEEDBACK_EMAIL_TO,
          subject = subject,
          body = body
        )
        if (!openedEmail) {
          copyPlainText(context, "Have Kya? Feedback", body)
          sharePlainText(context, subject, body, chooserTitle = "Share feedback")
          scope.launch {
            snackbarHostState.showSnackbar(
              message = "No email app found — report copied & share sheet opened",
              duration = SnackbarDuration.Short
            )
          }
        }
      },
      onDismiss = { showFeedbackSheet = false }
    )
  }
}

private fun openFeedbackEmail(
  context: Context,
  recipient: String,
  subject: String,
  body: String
): Boolean {
  val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
    data = Uri.parse("mailto:")
    putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient))
    putExtra(Intent.EXTRA_SUBJECT, subject)
    putExtra(Intent.EXTRA_TEXT, body)
  }
  return try {
    if (emailIntent.resolveActivity(context.packageManager) != null) {
      context.startActivity(Intent.createChooser(emailIntent, "Send feedback via email"))
      true
    } else {
      false
    }
  } catch (_: ActivityNotFoundException) {
    false
  }
}

private fun copyPlainText(context: Context, label: String, text: String) {
  val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
  clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun sharePlainText(
  context: Context,
  subject: String,
  body: String,
  chooserTitle: String = "Share timetable"
) {
  val sendIntent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_SUBJECT, subject)
    putExtra(Intent.EXTRA_TEXT, body)
  }
  runCatching {
    context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
  }
}
