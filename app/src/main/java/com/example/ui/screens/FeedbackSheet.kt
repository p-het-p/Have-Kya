package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.NotificationPrefs
import com.example.data.ScheduleOverrides
import com.example.data.StudentProfile
import com.example.notifications.ClassReminderScheduler
import com.example.ui.components.PillPrimaryButton
import com.example.ui.components.PillSecondaryButton
import com.example.ui.components.TactileIconButton
import com.example.ui.components.TactileSwitch
import com.example.ui.components.TactileTokens
import com.example.ui.components.tactileClickable
import com.example.ui.components.tactilePressScale
import com.example.ui.components.tactileRaised
import com.example.ui.components.tactileWell
import com.example.ui.theme.IndusTheme
import com.example.ui.theme.MonoCodeStyle
import kotlinx.coroutines.launch

enum class FeedbackCategory(val label: String, val hint: String) {
  BUG("Bug report", "What went wrong or behaved unexpectedly?"),
  TIMETABLE("Timetable fix", "Which class, day, room, or faculty is wrong?"),
  IDEA("Feature idea", "What would make Have Kya? more helpful?"),
  PERFORMANCE("Speed & battery", "Notice lag, crashes, late alerts, or drain?")
}

const val FEEDBACK_EMAIL_TO = "always.akshh@gmail.com"
private const val MAX_DESCRIPTION_CHARS = 1200
private const val MAX_STEPS_CHARS = 600

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackSheet(
  profile: StudentProfile,
  overrides: ScheduleOverrides,
  notificationPrefs: NotificationPrefs,
  onCopyReport: (String) -> Unit,
  onShareReport: (subject: String, body: String) -> Unit,
  onDismiss: () -> Unit
) {
  val ext = IndusTheme.colors
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
  val isExpanded = sheetState.targetValue == SheetValue.Expanded

  var category by remember { mutableStateOf(FeedbackCategory.BUG) }
  var description by remember { mutableStateOf("") }
  var steps by remember { mutableStateOf(TextFieldValue("")) }
  var includeDiagnostics by remember { mutableStateOf(true) }

  val diagnosticsText = remember(profile, overrides, notificationPrefs, context) {
    buildFeedbackDiagnostics(
      context = context,
      profile = profile,
      overrides = overrides,
      notificationPrefs = notificationPrefs
    )
  }

  val cleanedDescription = sanitizeFeedbackText(description, MAX_DESCRIPTION_CHARS)
  val cleanedSteps = cleanNumberedSteps(steps.text, MAX_STEPS_CHARS)
  val canSend = cleanedDescription.isNotEmpty() || includeDiagnostics

  val emailSubject = "[Have Kya? Beta ${BuildConfig.VERSION_NAME}] ${category.label}"

  val buildReport: () -> String = {
    buildString {
      appendLine("Hi Aksh Studios,")
      appendLine()
      appendLine("I'm sharing feedback for Have Kya? (Beta ${BuildConfig.VERSION_NAME}).")
      appendLine()
      appendLine("--- Summary ---")
      appendLine("Category: ${category.label}")
      appendLine()
      appendLine("Details:")
      appendLine(cleanedDescription.ifEmpty { "(Please describe your feedback here)" })
      if (category == FeedbackCategory.BUG) {
        appendLine()
        appendLine("Steps to reproduce:")
        appendLine(cleanedSteps.ifEmpty { "1. \n2. \n3. " })
      }
      if (includeDiagnostics) {
        appendLine()
        appendLine("--- Device & App Info (non-personal) ---")
        appendLine(diagnosticsText)
      }
      appendLine()
      appendLine("---")
      append("Sent from Have Kya? Beta ${BuildConfig.VERSION_NAME} · Aksh Studios")
    }
  }

  val dismissSmoothly: () -> Unit = {
    scope.launch {
      runCatching { sheetState.hide() }
      onDismiss()
    }
  }

  val inputShape = RoundedCornerShape(14.dp)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = ext.overlay,
    scrimColor = Color.Black.copy(alpha = if (ext.isDark) 0.56f else 0.28f),
    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    dragHandle = null
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 10.dp, bottom = 2.dp),
        contentAlignment = Alignment.Center
      ) {
        Box(
          modifier = Modifier
            .width(36.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(ext.hairlineStrong.copy(alpha = 0.75f))
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        TactileIconButton(
          icon = Icons.Outlined.Close,
          contentDescription = "Close feedback",
          onClick = dismissSmoothly,
          visualSize = 40.dp,
          iconSize = 18.dp,
          modifier = Modifier.testTag("feedback_close_button")
        )
        Text(
          text = "Feedback",
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp
          ),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
          modifier = Modifier
            .weight(1f)
            .padding(horizontal = 8.dp)
        )
        TactileIconButton(
          icon = if (isExpanded) Icons.Outlined.CloseFullscreen else Icons.Outlined.OpenInFull,
          contentDescription = if (isExpanded) "Collapse to half screen" else "Expand full screen",
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            scope.launch {
              if (isExpanded) sheetState.partialExpand() else sheetState.expand()
            }
          },
          visualSize = 40.dp,
          iconSize = 17.dp,
          modifier = Modifier.testTag("feedback_expand_toggle_button")
        )
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(top = 6.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = "Help improve Have Kya?",
            style = MaterialTheme.typography.titleLarge.copy(
              fontWeight = FontWeight.SemiBold,
              letterSpacing = (-0.3).sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
          )
          Text(
            text = "Drafts a ready-to-send email to $FEEDBACK_EMAIL_TO. Nothing leaves your device unless you send it.",
            style = MaterialTheme.typography.bodySmall,
            color = ext.inkMuted,
            textAlign = TextAlign.Center
          )
        }

        // Category pills
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          FeedbackCategory.entries.forEach { cat ->
            val selected = category == cat
            val interactionSource = remember { MutableInteractionSource() }
            val chipModifier = if (selected) {
              Modifier.tactileRaised(
                shape = TactileTokens.Pill,
                fill = MaterialTheme.colorScheme.onBackground,
                borderColor = MaterialTheme.colorScheme.onBackground,
                elevation = 2.dp
              )
            } else {
              Modifier.tactileWell(
                shape = TactileTokens.Pill,
                fill = ext.well,
                borderColor = ext.hairline
              )
            }
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 40.dp)
                .tactilePressScale(interactionSource = interactionSource, pressedScale = TactileTokens.CompactPressScale)
                .then(chipModifier)
                .selectable(
                  selected = selected,
                  interactionSource = interactionSource,
                  indication = ripple(bounded = true),
                  role = Role.RadioButton,
                  onClick = {
                    if (!selected) {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      category = cat
                    }
                  }
                )
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("feedback_category_${cat.name.lowercase()}"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = cat.label,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
              )
            }
          }
        }

        // Description input
        OutlinedTextField(
          value = description,
          onValueChange = { updated ->
            if (updated.length <= MAX_DESCRIPTION_CHARS) description = updated
          },
          placeholder = {
            Text(
              text = category.hint,
              style = MaterialTheme.typography.bodyMedium,
              color = ext.inkMuted
            )
          },
          minLines = 3,
          maxLines = 6,
          shape = inputShape,
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ext.well,
            unfocusedContainerColor = ext.well,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = ext.hairlineStrong,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedTextColor = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor = MaterialTheme.colorScheme.onBackground
          ),
          supportingText = {
            Text(
              text = "${description.length}/$MAX_DESCRIPTION_CHARS",
              style = MonoCodeStyle,
              color = ext.inkMuted,
              textAlign = TextAlign.End,
              modifier = Modifier.fillMaxWidth()
            )
          },
          modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focusState ->
              if (focusState.isFocused && !isExpanded) {
                scope.launch { runCatching { sheetState.expand() } }
              }
            }
            .testTag("feedback_description_input")
        )

        // Steps to reproduce (bug reports only)
        AnimatedVisibility(
          visible = category == FeedbackCategory.BUG,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut()
        ) {
          OutlinedTextField(
            value = steps,
            onValueChange = { updated ->
              steps = applyAutoNumbering(steps, updated, MAX_STEPS_CHARS)
            },
            label = {
              Text(
                text = "Steps to reproduce (optional)",
                style = MaterialTheme.typography.labelMedium
              )
            },
            placeholder = {
              Text(
                text = "1. Open Week tab\n2. Swipe a lecture…",
                style = MaterialTheme.typography.bodySmall,
                color = ext.inkMuted
              )
            },
            supportingText = {
              Text(
                text = "Press Enter for the next numbered step",
                style = MonoCodeStyle,
                color = ext.inkMuted
              )
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
            minLines = 2,
            maxLines = 5,
            shape = inputShape,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = ext.well,
              unfocusedContainerColor = ext.well,
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = ext.hairlineStrong,
              cursorColor = MaterialTheme.colorScheme.primary,
              focusedTextColor = MaterialTheme.colorScheme.onBackground,
              unfocusedTextColor = MaterialTheme.colorScheme.onBackground
            ),
            modifier = Modifier
              .fillMaxWidth()
              .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                  if (steps.text.isEmpty()) {
                    steps = TextFieldValue(text = "1. ", selection = TextRange(3))
                  }
                  if (!isExpanded) {
                    scope.launch { runCatching { sheetState.expand() } }
                  }
                }
              }
              .testTag("feedback_steps_input")
          )
        }

        // Diagnostics card
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .tactileWell(shape = RoundedCornerShape(18.dp), fill = ext.well, borderColor = ext.hairline)
            .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .tactileClickable(pressedScale = TactileTokens.RowPressScale) {
                includeDiagnostics = !includeDiagnostics
              }
              .testTag("feedback_diagnostics_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Include device & app info",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "Version, Android API, alert settings & counts only (no note text)",
                style = MaterialTheme.typography.bodySmall,
                color = ext.inkMuted
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            TactileSwitch(
              checked = includeDiagnostics,
              onCheckedChange = { includeDiagnostics = it }
            )
          }

          AnimatedVisibility(
            visible = includeDiagnostics,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ext.raised)
                .border(TactileTokens.Hairline, ext.hairline, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
              Text(
                text = diagnosticsText,
                style = MonoCodeStyle.copy(lineHeight = 16.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        // Action buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          PillSecondaryButton(
            text = "Copy report",
            enabled = canSend,
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onCopyReport(buildReport())
            },
            modifier = Modifier
              .weight(1f)
              .testTag("feedback_copy_button")
          )
          PillPrimaryButton(
            text = "Share report",
            enabled = canSend,
            useAccent = true,
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onShareReport(
                emailSubject,
                buildReport()
              )
            },
            modifier = Modifier
              .weight(1f)
              .testTag("feedback_share_button")
          )
        }
      }
    }
  }
}

private val NUMBERED_LINE_REGEX = Regex("^(\\d+)\\.\\s*(.*)$")
private val EMPTY_NUMBERED_LINE_REGEX = Regex("^\\d+\\.\\s*$")

private fun applyAutoNumbering(
  old: TextFieldValue,
  new: TextFieldValue,
  maxLength: Int
): TextFieldValue {
  if (new.text.length > maxLength) return old

  val oldText = old.text
  val newText = new.text
  val cursor = new.selection.start

  // Only trigger auto-numbering when the user inserts a single newline character
  val isSingleNewlineInsert =
    new.selection.collapsed &&
      newText.length == oldText.length + 1 &&
      cursor > 0 &&
      newText[cursor - 1] == '\n'

  if (!isSingleNewlineInsert) return new

  val newlineIdx = cursor - 1
  val prevLineStart = newText.lastIndexOf('\n', startIndex = (newlineIdx - 1).coerceAtLeast(0))
    .let { if (newlineIdx == 0 || it == -1) 0 else it + 1 }
  val prevLine = newText.substring(prevLineStart, newlineIdx)
  val match = NUMBERED_LINE_REGEX.matchEntire(prevLine) ?: return new

  val currentNum = match.groupValues[1].toIntOrNull() ?: return new
  val lineContent = match.groupValues[2]

  // Double-Enter on an empty numbered line exits the numbered list cleanly
  if (lineContent.isBlank()) {
    val updatedText = newText.removeRange(prevLineStart, newlineIdx)
    return new.copy(
      text = updatedText,
      selection = TextRange(prevLineStart + 1)
    )
  }

  val prefix = "${currentNum + 1}. "
  if (newText.length + prefix.length > maxLength) return new

  val before = newText.substring(0, cursor)
  val after = newText.substring(cursor)

  // Renumber any immediately following numbered lines if user hit Enter mid-list
  val renumberedAfter = renumberFollowingLines(after, startingNumber = currentNum + 2)
  val finalText = before + prefix + renumberedAfter
  if (finalText.length > maxLength) {
    return new.copy(
      text = before + prefix + after,
      selection = TextRange(cursor + prefix.length)
    )
  }
  return new.copy(
    text = finalText,
    selection = TextRange(cursor + prefix.length)
  )
}

private fun renumberFollowingLines(tail: String, startingNumber: Int): String {
  if (tail.isEmpty()) return tail
  val lines = tail.split('\n').toMutableList()
  var nextNum = startingNumber
  for (i in lines.indices) {
    val m = NUMBERED_LINE_REGEX.matchEntire(lines[i]) ?: break
    lines[i] = "$nextNum. ${m.groupValues[2]}"
    nextNum += 1
  }
  return lines.joinToString("\n")
}

private fun cleanNumberedSteps(raw: String, maxLength: Int): String {
  val sanitized = sanitizeFeedbackText(raw, maxLength)
  val lines = sanitized.split('\n')
    .filterNot { EMPTY_NUMBERED_LINE_REGEX.matches(it.trim()) }
  return lines.joinToString("\n").trim()
}

private fun sanitizeFeedbackText(raw: String, maxLength: Int): String {
  val filtered = buildString(raw.length) {
    for (ch in raw) {
      if (ch == '\n' || !ch.isISOControl()) {
        append(ch)
      }
    }
  }
  return filtered.trim().take(maxLength)
}

private fun buildFeedbackDiagnostics(
  context: Context,
  profile: StudentProfile,
  overrides: ScheduleOverrides,
  notificationPrefs: NotificationPrefs
): String {
  val postNotifStatus = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    val granted = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED
    if (granted) "granted" else "denied"
  } else {
    "runtime-not-required"
  }
  val exactAlarms = if (ClassReminderScheduler.canUseExactAlarms(context)) "allowed" else "restricted"
  val minor = profile.minorTrackNumber?.let { "#$it" } ?: "none"

  return buildString {
    appendLine("App: Beta ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
    appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
    appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
    appendLine("Profile: ${profile.divisionBatchCode} · EA=${profile.electiveA.key} · EB=${profile.electiveB.key} · Minor=$minor")
    appendLine("Local edits: notes=${overrides.noteCount}, rooms=${overrides.customRoomCount}, overrides=${overrides.dayOverrideCount}, daysOff=${overrides.dayOffCount}")
    appendLine("Alerts: perm=$postNotifStatus, exact=$exactAlarms, next=${notificationPrefs.classAlertsEnabled}, summary=${notificationPrefs.quietSummaryEnabled}, ongoing=${notificationPrefs.ongoingRoomAlertEnabled}, lead=${notificationPrefs.leadTimeMinutes}m")
    append("Theme: ${profile.themeMode.storageValue}, dynamic=${profile.dynamicColorEnabled}, icon=${profile.appIconStyle.storageValue}")
  }
}
