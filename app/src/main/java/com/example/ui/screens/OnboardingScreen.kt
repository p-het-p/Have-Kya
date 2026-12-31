package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Division
import com.example.data.ElectiveA
import com.example.data.ElectiveB
import com.example.data.OnboardingDraft
import com.example.data.StudentProfile
import com.example.data.TimetableCatalog
import com.example.domain.ScheduleResolver
import com.example.ui.components.AnimatedAsciiBall
import com.example.ui.components.IndusBrandMark
import com.example.ui.components.PillPrimaryButton
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.TactileIconButton
import com.example.ui.components.TactileTokens
import com.example.ui.components.rememberReducedMotion
import com.example.ui.components.tactileClickable
import com.example.ui.components.tactilePressScale
import com.example.ui.components.tactilePrimarySurface
import com.example.ui.components.tactileRaised
import com.example.ui.components.tactileWell
import com.example.ui.theme.IndusTheme
import com.example.ui.theme.MonoCodeStyle
import com.example.viewmodel.OnboardingStep

@Composable
fun OnboardingScreen(
  catalog: TimetableCatalog,
  initialDraft: OnboardingDraft,
  baseProfile: StudentProfile,
  isRerunning: Boolean,
  computeSteps: (OnboardingDraft) -> List<OnboardingStep>,
  onComplete: (StudentProfile) -> Unit,
  onCancel: (() -> Unit)? = null
) {
  var showWelcome by remember { mutableStateOf(!isRerunning) }
  var draft by remember { mutableStateOf(initialDraft) }
  var currentStep by remember { mutableStateOf(OnboardingStep.DIVISION) }

  val reducedMotion = rememberReducedMotion()
  val partialProfile = remember(draft, baseProfile) { draft.toPartialProfile(baseProfile) }
  val steps = remember(draft, catalog) { computeSteps(draft) }
  val stepIndex = steps.indexOf(currentStep).coerceAtLeast(0)
  val totalSteps = steps.size.coerceAtLeast(1)
  val progress by animateFloatAsState(
    targetValue = (stepIndex + 1).toFloat() / totalSteps.toFloat(),
    animationSpec = if (reducedMotion) spring(stiffness = Spring.StiffnessHigh) else spring(),
    label = "onboarding_progress"
  )

  val reqEA = remember(partialProfile, catalog) {
    ScheduleResolver.requiresElectiveABatch(catalog, partialProfile)
  }
  val reqEB = remember(partialProfile, catalog) {
    ScheduleResolver.requiresElectiveBBatch(catalog, partialProfile)
  }
  val selectedMinorTrack = remember(draft.minorTrackNumber, catalog) {
    draft.minorTrackNumber?.let { num -> catalog.minorTracks.firstOrNull { it.number == num } }
  }
  val reqRobotics = selectedMinorTrack?.requiresLabBatch == true

  val canContinue = when (currentStep) {
    OnboardingStep.WELCOME -> true
    OnboardingStep.DIVISION -> draft.division != null
    OnboardingStep.DIVISION_BATCH -> draft.divisionBatch != null
    OnboardingStep.ELECTIVE_A -> draft.electiveA != null
    OnboardingStep.ELECTIVE_A_BATCH -> draft.electiveABatch != null
    OnboardingStep.ELECTIVE_B -> draft.electiveB != null
    OnboardingStep.DIS_SECTION -> draft.disSectionForDivD != null
    OnboardingStep.ELECTIVE_B_BATCH -> draft.electiveBBatch != null
    OnboardingStep.MINOR_TRACK -> draft.minorTrackSelected
    OnboardingStep.ROBOTICS_BATCH -> draft.roboticsLabBatch != null
    OnboardingStep.SUMMARY -> draft.toStudentProfile(
      base = baseProfile,
      requiresElectiveABatch = reqEA,
      requiresElectiveBBatch = reqEB,
      requiresRoboticsBatch = reqRobotics
    ) != null
  }

  fun goNext() {
    if (!canContinue) return
    val updatedSteps = computeSteps(draft)
    val idx = updatedSteps.indexOf(currentStep)
    if (idx in 0 until updatedSteps.lastIndex) {
      currentStep = updatedSteps[idx + 1]
    }
  }

  fun goBack() {
    if (showWelcome) return
    if (stepIndex > 0) {
      currentStep = steps[stepIndex - 1]
    } else if (isRerunning && onCancel != null) {
      onCancel()
    } else {
      showWelcome = true
    }
  }

  BackHandler(enabled = !showWelcome || (isRerunning && onCancel != null)) {
    goBack()
  }

  if (showWelcome) {
    WelcomeContent(
      onStart = {
        showWelcome = false
        currentStep = OnboardingStep.DIVISION
      }
    )
    return
  }

  val ext = IndusTheme.colors
  val divCode = draft.division?.code ?: ""
  val elAKey = draft.electiveA?.key ?: "Elective A"
  val elBKey = draft.electiveB?.key ?: "Elective B"
  val headerTitle = when (currentStep) {
    OnboardingStep.WELCOME -> "Have Kya?"
    OnboardingStep.DIVISION -> "Which division\nare you in?"
    OnboardingStep.DIVISION_BATCH -> "What is your\ndivision batch?"
    OnboardingStep.ELECTIVE_A -> "Choose your\nElective A"
    OnboardingStep.ELECTIVE_A_BATCH -> "$elAKey practical\nbatch"
    OnboardingStep.ELECTIVE_B -> "Choose your\nElective B"
    OnboardingStep.DIS_SECTION -> "Which DIS\nsection?"
    OnboardingStep.ELECTIVE_B_BATCH -> "$elBKey practical\nbatch"
    OnboardingStep.MINOR_TRACK -> "Select your\nminor track"
    OnboardingStep.ROBOTICS_BATCH -> "Robotics\nlab batch"
    OnboardingStep.SUMMARY -> "Review your\nsetup"
  }
  val headerEyebrow = when (currentStep) {
    OnboardingStep.WELCOME -> ""
    OnboardingStep.DIVISION -> "Only your division's classes appear"
    OnboardingStep.DIVISION_BATCH -> "Used for CNS, DS & SEUML labs (${divCode}1 or ${divCode}2)"
    OnboardingStep.ELECTIVE_A -> "Pick the course on your enrollment"
    OnboardingStep.ELECTIVE_A_BATCH -> if (draft.divisionBatch != null) "Matches your division batch (${draft.divisionBatch}) by default" else "Pick your practical batch"
    OnboardingStep.ELECTIVE_B -> "Pick your DE-III course"
    OnboardingStep.DIS_SECTION -> "Division D splits across S1 and S3"
    OnboardingStep.ELECTIVE_B_BATCH -> if (draft.divisionBatch != null) "Matches your division batch (${draft.divisionBatch}) by default" else "Pick your practical batch"
    OnboardingStep.MINOR_TRACK -> "Uses the CE section for both subjects"
    OnboardingStep.ROBOTICS_BATCH -> "ME0635 Sec B · Mon 14:50–16:30 lab"
    OnboardingStep.SUMMARY -> "Saved on this device · Edit anytime in Profile"
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 560.dp)
        .padding(horizontal = 20.dp)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 18.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = headerTitle,
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(16.dp))
        OnboardingWireframeGlobe(
          progress = progress,
          modifier = Modifier.size(40.dp)
        )
      }

      HorizontalDivider(color = ext.hairlineStrong, thickness = TactileTokens.Hairline)

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 12.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Step ${stepIndex + 1} of $totalSteps · $headerEyebrow",
          style = MonoCodeStyle.copy(letterSpacing = 0.2.sp),
          color = ext.inkMuted,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
      }

      if (stepIndex > 0 && currentStep != OnboardingStep.SUMMARY) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(top = 2.dp, bottom = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          steps.take(stepIndex).forEach { prev ->
            val chipText = when (prev) {
              OnboardingStep.DIVISION -> draft.division?.let { "Div ${it.code}" }
              OnboardingStep.DIVISION_BATCH -> if (draft.division != null && draft.divisionBatch != null) "${draft.division!!.code}${draft.divisionBatch}" else null
              OnboardingStep.ELECTIVE_A -> draft.electiveA?.key
              OnboardingStep.ELECTIVE_A_BATCH -> if (draft.electiveA != null && draft.electiveABatch != null) "${draft.electiveA!!.key} B${draft.electiveABatch}" else null
              OnboardingStep.ELECTIVE_B -> draft.electiveB?.key
              OnboardingStep.DIS_SECTION -> draft.disSectionForDivD?.let { "DIS $it" }
              OnboardingStep.ELECTIVE_B_BATCH -> if (draft.electiveB != null && draft.electiveBBatch != null) "${draft.electiveB!!.key} B${draft.electiveBBatch}" else null
              OnboardingStep.MINOR_TRACK -> if (draft.minorTrackSelected) (draft.minorTrackNumber?.let { "Minor #$it" } ?: "No minor") else null
              OnboardingStep.ROBOTICS_BATCH -> draft.roboticsLabBatch?.let { "Lab $it" }
              else -> null
            }
            if (chipText != null) {
              val crumbInteraction = remember { MutableInteractionSource() }
              Box(
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .clip(TactileTokens.Pill)
                  .clickable(
                    interactionSource = crumbInteraction,
                    indication = ripple(bounded = true),
                    onClick = { currentStep = prev }
                  ),
                contentAlignment = Alignment.Center
              ) {
                Box(
                  modifier = Modifier
                    .tactilePressScale(crumbInteraction, TactileTokens.CompactPressScale)
                    .tactileRaised(
                      shape = TactileTokens.Pill,
                      borderColor = ext.hairlineStrong,
                      elevation = 1.5.dp
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                  Text(
                    text = chipText,
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }
        }
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.BottomStart
      ) {
        AnimatedContent(
          targetState = currentStep,
          modifier = Modifier.fillMaxWidth(),
          transitionSpec = {
            if (reducedMotion) {
              fadeIn().togetherWith(fadeOut())
            } else {
              val forward = steps.indexOf(targetState) >= steps.indexOf(initialState)
              (fadeIn() + slideInHorizontally { if (forward) it / 8 else -it / 8 })
                .togetherWith(fadeOut() + slideOutHorizontally { if (forward) -it / 8 else it / 8 })
            }
          },
          label = "onboarding_step_content"
        ) { step ->
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(top = 12.dp, bottom = 14.dp)
          ) {
            val panelShape = RoundedCornerShape(TactileTokens.RadiusCard)
            when (step) {
              OnboardingStep.WELCOME -> Unit
              OnboardingStep.DIVISION -> {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .tactileRaised(shape = panelShape, elevation = 2.5.dp)
                ) {
                  Division.entries.forEachIndexed { idx, div ->
                    EditorialSelectionRow(
                      title = "Division ${div.code}",
                      subtitle = "B.Tech CE · Semester VI",
                      selected = draft.division == div,
                      onClick = { draft = draft.copy(division = div) },
                      testTag = "select_div_${div.code}"
                    )
                    if (idx < Division.entries.lastIndex) {
                      HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                    }
                  }
                }
                Spacer(modifier = Modifier.height(8.dp))
                InfoNoteBanner(
                  text = "Data Science (CE0630) is included automatically for everyone."
                )
              }

              OnboardingStep.DIVISION_BATCH -> {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .tactileRaised(shape = panelShape, elevation = 2.5.dp)
                ) {
                  listOf(1, 2).forEachIndexed { idx, b ->
                    EditorialSelectionRow(
                      title = "Batch $b ($divCode$b)",
                      subtitle = "Pre-fills your elective lab batch · editable next",
                      selected = draft.divisionBatch == b,
                      onClick = {
                        draft = draft.copy(
                          divisionBatch = b,
                          electiveABatch = draft.electiveABatch ?: b,
                          electiveBBatch = draft.electiveBBatch ?: b,
                          roboticsLabBatch = draft.roboticsLabBatch ?: "B$b"
                        )
                      },
                      testTag = "select_batch_$b"
                    )
                    if (idx == 0) {
                      HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                    }
                  }
                }
              }

              OnboardingStep.ELECTIVE_A -> {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .tactileRaised(shape = panelShape, elevation = 2.5.dp)
                ) {
                  ElectiveA.entries.forEachIndexed { idx, elec ->
                    val secNote = if (elec == ElectiveA.MAD && draft.division != null) {
                      "Sec ${partialProfile.derivedMadSection()} for Div $divCode"
                    } else {
                      "All divisions A–D"
                    }
                    EditorialSelectionRow(
                      title = elec.fullName,
                      subtitle = "${elec.code}${if (elec.shortTag.isNotBlank()) " · ${elec.shortTag}" else ""} · $secNote",
                      selected = draft.electiveA == elec,
                      onClick = { draft = draft.copy(electiveA = elec) },
                      testTag = "select_elective_a_${elec.key}"
                    )
                    if (idx < ElectiveA.entries.lastIndex) {
                      HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                    }
                  }
                }
              }

              OnboardingStep.ELECTIVE_A_BATCH -> {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .tactileRaised(shape = panelShape, elevation = 2.5.dp)
                ) {
                  listOf(1, 2).forEachIndexed { idx, b ->
                    EditorialSelectionRow(
                      title = "Batch B$b",
                      subtitle = if (b == draft.divisionBatch) "Matches division batch ${partialProfile.divisionBatchCode}" else "Separate $elAKey lab batch",
                      selected = draft.electiveABatch == b,
                      onClick = { draft = draft.copy(electiveABatch = b) },
                      testTag = "select_ea_batch_$b"
                    )
                    if (idx == 0) {
                      HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                    }
                  }
                }
              }

              OnboardingStep.ELECTIVE_B -> {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .tactileRaised(shape = panelShape, elevation = 2.5.dp)
                ) {
                  ElectiveB.entries.forEachIndexed { idx, elec ->
                    val secNote = when {
                      elec == ElectiveB.DIS && draft.division == Division.D ->
                        "Div D splits S1 / S3 · pick next"
                      elec == ElectiveB.DIS && draft.division != null ->
                        "Sec ${partialProfile.resolvedDisSection()} for Div $divCode"
                      else -> "All divisions A–D"
                    }
                    EditorialSelectionRow(
                      title = elec.fullName,
                      subtitle = "${elec.code} · ${elec.shortTag} · $secNote",
                      selected = draft.electiveB == elec,
                      onClick = {
                        draft = draft.copy(
                          electiveB = elec,
                          disSectionForDivD = if (elec == ElectiveB.DIS && draft.division == Division.D) draft.disSectionForDivD else null
                        )
                      },
                      testTag = "select_elective_b_${elec.key}"
                    )
                    if (idx < ElectiveB.entries.lastIndex) {
                      HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                    }
                  }
                }
              }

              OnboardingStep.DIS_SECTION -> {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .tactileRaised(shape = panelShape, elevation = 2.5.dp)
                ) {
                  EditorialSelectionRow(
                    title = "Section S1",
                    subtitle = "Shared with Division A · Dr. Rakhi Mutha",
                    selected = draft.disSectionForDivD == "S1",
                    onClick = { draft = draft.copy(disSectionForDivD = "S1") },
                    testTag = "select_dis_S1"
                  )
                  HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                  EditorialSelectionRow(
                    title = "Section S3",
                    subtitle = "Shared with Division C · Ms. Shwetal Sathwara",
                    selected = draft.disSectionForDivD == "S3",
                    onClick = { draft = draft.copy(disSectionForDivD = "S3") },
                    testTag = "select_dis_S3"
                  )
                }
              }

              OnboardingStep.ELECTIVE_B_BATCH -> {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .tactileRaised(shape = panelShape, elevation = 2.5.dp)
                ) {
                  listOf(1, 2).forEachIndexed { idx, b ->
                    EditorialSelectionRow(
                      title = "Batch B$b",
                      subtitle = if (b == draft.divisionBatch) "Matches division batch ${partialProfile.divisionBatchCode}" else "Separate $elBKey lab batch",
                      selected = draft.electiveBBatch == b,
                      onClick = { draft = draft.copy(electiveBBatch = b) },
                      testTag = "select_eb_batch_$b"
                    )
                    if (idx == 0) {
                      HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                    }
                  }
                }
              }

              OnboardingStep.MINOR_TRACK -> {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .tactileRaised(shape = panelShape, elevation = 2.5.dp)
                ) {
                  EditorialSelectionRow(
                    title = "None / not decided",
                    subtitle = "Keeps reserved slots labeled Minor slot",
                    selected = draft.minorTrackSelected && draft.minorTrackNumber == null,
                    onClick = { draft = draft.copy(minorTrackSelected = true, minorTrackNumber = null) },
                    testTag = "select_minor_none"
                  )
                  catalog.minorTracks.forEach { track ->
                    HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                    val subjNames = if (track.subjects.isEmpty()) {
                      track.statusNote.ifBlank { "No subjects announced" }
                    } else {
                      track.subjects.joinToString(" · ") { it.name }
                    }
                    EditorialSelectionRow(
                      title = track.name,
                      subtitle = "Track #${track.number} · $subjNames",
                      selected = draft.minorTrackSelected && draft.minorTrackNumber == track.number,
                      onClick = { draft = draft.copy(minorTrackSelected = true, minorTrackNumber = track.number) },
                      testTag = "select_minor_${track.number}"
                    )
                  }
                }
              }

              OnboardingStep.ROBOTICS_BATCH -> {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .tactileRaised(shape = panelShape, elevation = 2.5.dp)
                ) {
                  EditorialSelectionRow(
                    title = "Lab Batch B1",
                    subtitle = "Prof. Hardik Mehta",
                    selected = draft.roboticsLabBatch == "B1",
                    onClick = { draft = draft.copy(roboticsLabBatch = "B1") },
                    testTag = "select_robotics_B1"
                  )
                  HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                  EditorialSelectionRow(
                    title = "Lab Batch B2",
                    subtitle = "Dr. A D Dhass",
                    selected = draft.roboticsLabBatch == "B2",
                    onClick = { draft = draft.copy(roboticsLabBatch = "B2") },
                    testTag = "select_robotics_B2"
                  )
                }
              }

              OnboardingStep.SUMMARY -> {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .tactileRaised(shape = panelShape, elevation = 2.5.dp)
                ) {
                  SummaryRow("Division & batch", "Division ${partialProfile.division.code} · Batch ${partialProfile.divisionBatchCode}") {
                    currentStep = OnboardingStep.DIVISION
                  }
                  HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                  SummaryRow("Mandatory core", "DS, CNS, SEUML, ATCD (auto-included)", showEdit = false) {}
                  HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                  val eaSub = buildString {
                    append(partialProfile.electiveA.fullName)
                    if (partialProfile.electiveA == ElectiveA.MAD) append(" · Sec ${partialProfile.derivedMadSection()}")
                    if (reqEA) append(" · Lab B${partialProfile.electiveABatch}")
                  }
                  SummaryRow("Elective A", eaSub) {
                    currentStep = OnboardingStep.ELECTIVE_A
                  }
                  HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                  val ebSub = buildString {
                    append(partialProfile.electiveB.fullName)
                    if (partialProfile.electiveB == ElectiveB.DIS) append(" · Sec ${partialProfile.resolvedDisSection()}")
                    if (reqEB) append(" · Lab B${partialProfile.electiveBBatch}")
                  }
                  SummaryRow("Elective B", ebSub) {
                    currentStep = OnboardingStep.ELECTIVE_B
                  }
                  HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                  val minorSub = when {
                    selectedMinorTrack == null -> "None / not decided (shows reserved Minor slot)"
                    selectedMinorTrack.requiresLabBatch -> "${selectedMinorTrack.name} · Lab ${partialProfile.roboticsLabBatch} (CE Sec B)"
                    else -> "${selectedMinorTrack.name} (CE section · all subjects)"
                  }
                  SummaryRow("Minor track", minorSub) {
                    currentStep = OnboardingStep.MINOR_TRACK
                  }
                }
                Spacer(modifier = Modifier.height(10.dp))
                InfoNoteBanner(
                  text = "Other divisions, batches, and electives stay hidden in Today and Week."
                )
              }
            }
          }
        }
      }

      HorizontalDivider(color = ext.hairlineStrong, thickness = TactileTokens.Hairline)

      if (!canContinue) {
        Text(
          text = "Select an option to continue",
          style = MonoCodeStyle,
          color = ext.inkMuted,
          modifier = Modifier.padding(top = 8.dp)
        )
      }

      // Recessed well segmented bottom control bar + raised circular close button
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 12.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .tactileWell(
              shape = TactileTokens.Pill,
              fill = ext.well,
              borderColor = ext.hairline
            )
            .padding(4.dp)
        ) {
          Row(
            modifier = Modifier.heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 42.dp)
                .tactileRaised(
                  shape = TactileTokens.Pill,
                  borderColor = ext.hairline,
                  elevation = 1.5.dp
                )
                .tactileClickable(pressedScale = TactileTokens.CompactPressScale) { goBack() }
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .testTag("onboarding_back_button"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "Back",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
              )
            }
            val nextSurface = if (canContinue) {
              Modifier.tactilePrimarySurface(
                shape = TactileTokens.Pill,
                fill = MaterialTheme.colorScheme.primary,
                elevation = 2.5.dp
              )
            } else {
              Modifier.clip(TactileTokens.Pill)
            }
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 42.dp)
                .then(nextSurface)
                .tactileClickable(enabled = canContinue, pressedScale = TactileTokens.CompactPressScale) {
                  if (currentStep == OnboardingStep.SUMMARY) {
                    val saved = draft.toStudentProfile(
                      base = baseProfile,
                      requiresElectiveABatch = reqEA,
                      requiresElectiveBBatch = reqEB,
                      requiresRoboticsBatch = reqRobotics
                    )
                    if (saved != null) onComplete(saved)
                  } else {
                    goNext()
                  }
                }
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .testTag(
                  if (currentStep == OnboardingStep.SUMMARY) "onboarding_save_button"
                  else "onboarding_continue_button"
                ),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = if (currentStep == OnboardingStep.SUMMARY) "Save timetable" else "Continue",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (canContinue) MaterialTheme.colorScheme.onPrimary else ext.inkMuted
              )
            }
          }
        }

        TactileIconButton(
          icon = Icons.Outlined.Close,
          contentDescription = if (isRerunning) "Cancel setup changes" else "Back to welcome",
          onClick = {
            if (isRerunning && onCancel != null) onCancel() else showWelcome = true
          },
          tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@Composable
private fun WelcomeContent(onStart: () -> Unit) {
  val ext = IndusTheme.colors
  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    val ballSize = minOf(maxWidth * 0.64f, maxHeight * 0.30f).coerceIn(168.dp, 248.dp)
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 560.dp)
          .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "Have Kya?",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
          )
          IndusBrandMark(
            containerSize = 40.dp,
            cornerRadius = 11.dp,
            darkBadge = true,
            showGlow = false,
            enableBreathing = false
          )
        }
        HorizontalDivider(color = ext.hairlineStrong, thickness = TactileTokens.Hairline)
        Text(
          text = "B.Tech CE · Semester VI · Timetable",
          style = MonoCodeStyle.copy(letterSpacing = 0.2.sp),
          color = ext.inkMuted,
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
        )

        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center
        ) {
          StaggeredEntrance(index = 0) {
            AnimatedAsciiBall(modifier = Modifier.size(ballSize))
          }
          Spacer(modifier = Modifier.height(22.dp))
          StaggeredEntrance(index = 1) {
            Text(
              text = "Have Kya? Ek tap, pata chal gaya.",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
              textAlign = TextAlign.Center
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          StaggeredEntrance(index = 2) {
            Text(
              text = "Your personal division, batch & minor schedule",
              style = MaterialTheme.typography.bodySmall,
              color = ext.inkMuted,
              textAlign = TextAlign.Center
            )
          }
        }

        HorizontalDivider(color = ext.hairlineStrong, thickness = TactileTokens.Hairline)
        StaggeredEntrance(
          index = 3,
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 18.dp)
        ) {
          PillPrimaryButton(
            text = "Set up timetable",
            useAccent = true,
            onClick = onStart,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("welcome_get_started_button")
          )
        }
      }
    }
  }
}

@Composable
private fun OnboardingWireframeGlobe(
  progress: Float,
  modifier: Modifier = Modifier
) {
  val primary = MaterialTheme.colorScheme.primary
  val ringColor = IndusTheme.colors.inkMuted
  Canvas(modifier = modifier) {
    val strokePx = 0.8.dp.toPx()
    val r = (size.minDimension / 2f) - strokePx * 2f
    val cx = size.width / 2f
    val cy = size.height / 2f
    drawCircle(
      color = ringColor.copy(alpha = 0.45f),
      radius = r,
      center = Offset(cx, cy),
      style = Stroke(width = strokePx)
    )
    drawOval(
      color = ringColor.copy(alpha = 0.34f),
      topLeft = Offset(cx - r * 0.46f, cy - r),
      size = Size(r * 0.92f, r * 2f),
      style = Stroke(width = strokePx)
    )
    drawOval(
      color = ringColor.copy(alpha = 0.30f),
      topLeft = Offset(cx - r, cy - r * 0.42f),
      size = Size(r * 2f, r * 0.84f),
      style = Stroke(width = strokePx)
    )
    drawLine(
      color = ringColor.copy(alpha = 0.30f),
      start = Offset(cx - r, cy),
      end = Offset(cx + r, cy),
      strokeWidth = strokePx
    )
    drawArc(
      color = primary,
      startAngle = -90f,
      sweepAngle = (progress.coerceIn(0.05f, 1f)) * 360f,
      useCenter = false,
      topLeft = Offset(cx - r, cy - r),
      size = Size(r * 2f, r * 2f),
      style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    )
  }
}

@Composable
private fun EditorialSelectionRow(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String
) {
  val ext = IndusTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .background(
        if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (ext.isDark) 0.22f else 0.34f)
        else Color.Transparent
      )
      .selectable(
        selected = selected,
        role = Role.RadioButton,
        onClick = onClick
      )
      .padding(horizontal = 14.dp, vertical = 12.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically
  ) {
    if (selected) {
      Box(
        modifier = Modifier
          .size(20.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Outlined.Check,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.size(12.dp)
        )
      }
    } else {
      Box(
        modifier = Modifier
          .size(20.dp)
          .clip(CircleShape)
          .background(ext.well)
          .border(1.dp, ext.controlBorder, CircleShape)
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MonoCodeStyle,
        color = ext.inkMuted
      )
    }
  }
}

@Composable
private fun SummaryRow(
  label: String,
  value: String,
  showEdit: Boolean = true,
  onEdit: () -> Unit
) {
  val ext = IndusTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .then(
        if (showEdit) Modifier.tactileClickable(pressedScale = TactileTokens.RowPressScale, onClick = onEdit) else Modifier
      )
      .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MonoCodeStyle,
        color = ext.inkMuted
      )
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurface
      )
    }
    if (showEdit) {
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "Edit",
        style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary
      )
      Spacer(modifier = Modifier.width(4.dp))
      Icon(
        imageVector = Icons.Outlined.ChevronRight,
        contentDescription = "Edit $label",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp)
      )
    }
  }
}

@Composable
private fun InfoNoteBanner(text: String) {
  val ext = IndusTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 6.dp, horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Icon(
      imageVector = Icons.Outlined.Info,
      contentDescription = null,
      tint = ext.inkMuted,
      modifier = Modifier.size(14.dp)
    )
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = ext.inkMuted
    )
  }
}
