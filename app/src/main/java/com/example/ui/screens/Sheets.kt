package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AuditNoteJson
import com.example.data.BlockCategory
import com.example.data.DayOfWeekKey
import com.example.data.ScheduleBlock
import com.example.data.SimulatedMoment
import com.example.data.TimeFormatters
import com.example.ui.components.ClassTypeBadge
import com.example.ui.components.ConcentricRadii
import com.example.ui.components.PillPrimaryButton
import com.example.ui.components.PillSecondaryButton
import com.example.ui.components.TactileIconButton
import com.example.ui.components.TactileTagChip
import com.example.ui.components.TactileTokens
import com.example.ui.components.tactileClickable
import com.example.ui.components.tactilePressScale
import com.example.ui.components.tactilePrimarySurface
import com.example.ui.components.tactileRaised
import com.example.ui.components.tactileWell
import com.example.ui.theme.IndusTheme
import com.example.ui.theme.MonoCodeStyle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class PickerOption(
  val id: String,
  val title: String,
  val subtitle: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassDetailSheet(
  block: ScheduleBlock,
  onSaveNote: (overrideKey: String, note: String) -> Unit,
  onSaveMinorRoom: (block: ScheduleBlock, room: String, applyAll: Boolean) -> Unit,
  onSaveDayOverride: (overrideKey: String, isCanceled: Boolean, movedRoom: String, appliesToDate: String, dateLabel: String) -> Unit,
  onDismiss: () -> Unit
) {
  val ext = IndusTheme.colors
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
  val isExpanded = sheetState.targetValue == SheetValue.Expanded

  var noteInput by remember(block.overrideKey) { mutableStateOf(block.personalNote) }
  var roomInput by remember(block.overrideKey) {
    mutableStateOf(
      when {
        block.isMovedRoom -> block.roomDisplay
        block.hasCustomMinorRoom -> block.roomDisplay
        else -> ""
      }
    )
  }
  var isRoomFocused by remember { mutableStateOf(false) }
  var applyRoomToAllMinorSlots by remember(block.overrideKey) { mutableStateOf(false) }

  val isMinorBlock = block.category == BlockCategory.MINOR
  val canEditClassState = block.category != BlockCategory.FREE && block.category != BlockCategory.RECESS
  val targetDateText = block.overrideDateLabel.ifBlank { block.day.fullName }
  val targetDateShort = block.overrideDateLabel.ifBlank { block.day.shortName }
  val headerLabel = if (block.subjectCode.isNotBlank() && block.subjectCode != "-") {
    block.subjectCode
  } else {
    "Class details"
  }
  val listedRoomPrefix = when {
    block.originalRoomDisplay.isNotBlank() && block.originalRoomDisplay != "-" -> block.originalRoomDisplay
    block.roomDisplay.isNotBlank() && block.roomDisplay != "-" -> block.roomDisplay
    else -> "Listed"
  }
  val inputShape = RoundedCornerShape(12.dp)

  val dismissSmoothly: () -> Unit = {
    scope.launch {
      runCatching { sheetState.hide() }
      onDismiss()
    }
  }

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
      // Quiet drag pill affordance for half <-> full detent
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

      // Floating circular chrome header inspired by Linear mobile sheet
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        TactileIconButton(
          icon = Icons.Outlined.Close,
          contentDescription = "Close class menu",
          onClick = dismissSmoothly,
          visualSize = 40.dp,
          iconSize = 18.dp,
          modifier = Modifier.testTag("detail_close_button")
        )
        Text(
          text = headerLabel,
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
          modifier = Modifier.testTag("detail_expand_toggle_button")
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
        // Centered hero heading & concise subtitle
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = block.title,
            style = MaterialTheme.typography.headlineSmall.copy(
              fontWeight = FontWeight.SemiBold,
              letterSpacing = (-0.3).sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${block.day.fullName} · ${block.timeRangeText} · ${block.roomDisplay}",
            style = MaterialTheme.typography.bodyMedium,
            color = ext.inkMuted,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 2.dp)
          ) {
            ClassTypeBadge(
              classType = block.classType,
              hasClash = block.hasClash,
              isCanceled = block.isCanceled
            )
            if (block.sectionLabel.isNotBlank()) {
              TactileTagChip(text = "Sec ${block.sectionLabel}")
            }
            if (block.batchLabel.isNotBlank()) {
              TactileTagChip(text = "Batch ${block.batchLabel}")
            }
          }
        }

        if (block.hasClash && block.clashWith.isNotEmpty()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .tactileRaised(
                shape = inputShape,
                fill = ext.clashBg,
                borderColor = ext.clashBorder,
                elevation = 1.dp,
                showTopHighlight = false
              )
              .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
          ) {
            Icon(
              imageVector = Icons.Outlined.WarningAmber,
              contentDescription = "Clash",
              tint = ext.clash,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = "Clashes with ${block.clashWith.joinToString(", ")}. Both stay visible.",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
              color = ext.clash
            )
          }
        }

        if (canEditClassState) {
          // Note field (clean external label + crisp rounded well)
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = "Note",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
              color = ext.inkMuted
            )
            OutlinedTextField(
              value = noteInput,
              onValueChange = { noteInput = it.filter { ch -> ch == '\n' || !ch.isISOControl() }.take(500) },
              placeholder = {
                Text(
                  text = "Bring lab manual, assignment due…",
                  style = MaterialTheme.typography.bodyMedium,
                  color = ext.inkMuted.copy(alpha = 0.72f)
                )
              },
              singleLine = false,
              minLines = 1,
              maxLines = 3,
              shape = inputShape,
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = ext.hairlineStrong,
                focusedContainerColor = ext.well,
                unfocusedContainerColor = ext.well,
                cursorColor = MaterialTheme.colorScheme.primary
              ),
              modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
                  if (state.isFocused && sheetState.currentValue != SheetValue.Expanded) {
                    scope.launch { sheetState.expand() }
                  }
                }
                .testTag("detail_note_input")
            )
            Row(
              modifier = Modifier.padding(top = 2.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              PillSecondaryButton(
                text = "Remove",
                onClick = {
                  noteInput = ""
                  onSaveNote(block.overrideKey, "")
                  dismissSmoothly()
                },
                modifier = Modifier.weight(0.9f)
              )
              PillPrimaryButton(
                text = "Save note",
                useAccent = true,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSaveNote(block.overrideKey, noteInput)
                  dismissSmoothly()
                },
                modifier = Modifier
                  .weight(1.3f)
                  .testTag("detail_save_note_button")
              )
            }
          }

          // Split Room field echoing Linear's prefix-well input
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = if (isMinorBlock) "Room on this device" else "Moved room for $targetDateShort",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
              color = ext.inkMuted
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(inputShape)
                .background(ext.well, inputShape)
                .border(
                  width = if (isRoomFocused) 1.5.dp else TactileTokens.Hairline,
                  color = if (isRoomFocused) MaterialTheme.colorScheme.primary else ext.hairlineStrong,
                  shape = inputShape
                ),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .height(50.dp)
                  .background(ext.panel)
                  .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = listedRoomPrefix,
                  style = MonoCodeStyle.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                  ),
                  color = ext.inkMuted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              VerticalDivider(
                thickness = TactileTokens.Hairline,
                color = ext.hairlineStrong
              )
              Box(
                modifier = Modifier
                  .weight(1f)
                  .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
              ) {
                if (roomInput.isEmpty()) {
                  Text(
                    text = if (isMinorBlock) "LH-21 or BB-402-A" else "Temporary room",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.inkMuted.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                BasicTextField(
                  value = roomInput,
                  onValueChange = { roomInput = it.filter { ch -> !ch.isISOControl() }.take(40) },
                  singleLine = true,
                  textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                  ),
                  cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                  modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                      isRoomFocused = state.isFocused
                      if (state.isFocused && sheetState.currentValue != SheetValue.Expanded) {
                        scope.launch { sheetState.expand() }
                      }
                    }
                    .testTag("detail_room_input")
                )
              }
            }

            if (isMinorBlock) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .clickable { applyRoomToAllMinorSlots = !applyRoomToAllMinorSlots }
              ) {
                Checkbox(
                  checked = applyRoomToAllMinorSlots,
                  onCheckedChange = { applyRoomToAllMinorSlots = it }
                )
                Text(
                  text = "Apply to all ${block.subjectCode} classes",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            Row(
              modifier = Modifier.padding(top = 2.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              PillSecondaryButton(
                text = "Use listed room",
                onClick = {
                  if (isMinorBlock) {
                    onSaveMinorRoom(block, "", applyRoomToAllMinorSlots)
                  } else {
                    onSaveDayOverride(
                      block.overrideKey,
                      block.isCanceled,
                      "",
                      block.overrideDateIso,
                      block.overrideDateLabel
                    )
                  }
                  dismissSmoothly()
                },
                modifier = Modifier.weight(1f)
              )
              PillPrimaryButton(
                text = "Save room",
                useAccent = false,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  if (isMinorBlock) {
                    onSaveMinorRoom(block, roomInput, applyRoomToAllMinorSlots)
                  } else {
                    onSaveDayOverride(
                      block.overrideKey,
                      block.isCanceled,
                      roomInput,
                      block.overrideDateIso,
                      block.overrideDateLabel
                    )
                  }
                  dismissSmoothly()
                },
                modifier = Modifier
                  .weight(1.2f)
                  .testTag("detail_save_room_button")
              )
            }
          }
        }

        // Grouped schedule metadata panel
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .tactileRaised(
              shape = RoundedCornerShape(TactileTokens.RadiusCard),
              elevation = 1.5.dp
            )
        ) {
          DetailRow(
            icon = Icons.Outlined.Schedule,
            label = "Day & time",
            value = "${block.day.fullName} · ${block.timeRangeText}",
            extra = "${TimeFormatters.formatDuration(block.durationMinutes)}${if (block.periodSpanText.isNotBlank()) " · ${block.periodSpanText}" else ""}"
          )
          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          DetailRow(
            icon = if (block.isMovedRoom || block.hasCustomMinorRoom) Icons.Outlined.EditLocationAlt else Icons.Outlined.LocationOn,
            label = "Room",
            value = block.roomDisplay,
            extra = when {
              block.isMovedRoom -> "Moved for $targetDateText · listed: ${block.originalRoomDisplay}"
              block.hasCustomMinorRoom -> "Your room on this device · listed: ${block.originalRoomDisplay}"
              block.isSplitRoom -> "Split across both listed rooms"
              else -> ""
            }
          )
          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          DetailRow(
            icon = Icons.Outlined.PersonOutline,
            label = "Faculty",
            value = if (block.fullTeacherName == "-" || block.fullTeacherName.isBlank()) "Not listed" else block.fullTeacherName
          )
          if (block.batchLabel.isNotBlank() || block.sectionLabel.isNotBlank()) {
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
            val tags = listOfNotNull(
              block.sectionLabel.takeIf { it.isNotBlank() }?.let { "Section $it" },
              block.batchLabel.takeIf { it.isNotBlank() }?.let { "Batch $it" }
            ).joinToString(" · ")
            DetailRow(
              icon = Icons.Outlined.Tag,
              label = "Section / batch",
              value = tags
            )
          }
          if (block.sourceOrigin.isNotBlank()) {
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
            DetailRow(
              icon = Icons.Outlined.Info,
              label = "Source",
              value = block.sourceOrigin
            )
          }
        }

        if (canEditClassState) {
          val actionFill = if (block.isCanceled) ext.liveGreenBg else ext.clashBg
          val actionBorder = if (block.isCanceled) ext.emeraldBorder else ext.clashBorder
          val actionTint = if (block.isCanceled) ext.liveGreen else ext.clash
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .tactileRaised(
                shape = TactileTokens.Pill,
                fill = actionFill,
                borderColor = actionBorder,
                elevation = 1.5.dp,
                showTopHighlight = false
              )
              .tactileClickable(pressedScale = TactileTokens.PressScale) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onSaveDayOverride(
                  block.overrideKey,
                  !block.isCanceled,
                  if (block.isMovedRoom) block.roomDisplay else "",
                  block.overrideDateIso,
                  block.overrideDateLabel
                )
                dismissSmoothly()
              }
              .padding(horizontal = 16.dp, vertical = 13.dp)
              .testTag("detail_toggle_cancel_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = if (block.isCanceled) Icons.Outlined.Restore else Icons.Outlined.Block,
              contentDescription = null,
              tint = actionTint,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (block.isCanceled) "Restore $targetDateText class" else "Cancel on $targetDateText",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
              color = actionTint
            )
          }
        }

        if (block.notes.isNotEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .tactileWell(
                shape = RoundedCornerShape(TactileTokens.RadiusControl + 2.dp),
                fill = ext.well,
                borderColor = ext.hairline,
                innerDepth = false
              )
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text(
              text = "Source notes",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface
            )
            block.notes.forEach { note ->
              Text(
                text = "• $note",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        // Subtle privacy note + clearly visible Done pill button
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = "Edits stay private on this device",
            style = MaterialTheme.typography.bodySmall,
            color = ext.inkMuted,
            textAlign = TextAlign.Center
          )
          PillSecondaryButton(
            text = "Done",
            onClick = dismissSmoothly,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("detail_done_button")
          )
        }
      }
    }
  }
}

@Composable
private fun DetailRow(
  icon: ImageVector,
  label: String,
  value: String,
  extra: String = ""
) {
  val ext = IndusTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 11.dp),
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = ext.inkMuted,
      modifier = Modifier
        .padding(top = 2.dp)
        .size(17.dp)
    )
    Column {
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
      if (extra.isNotBlank()) {
        Text(
          text = extra,
          style = MaterialTheme.typography.bodySmall,
          color = ext.inkMuted
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeSimulatorSheet(
  currentSimulated: SimulatedMoment?,
  onApply: (SimulatedMoment?) -> Unit,
  onDismiss: () -> Unit
) {
  val ext = IndusTheme.colors
  var isWeekend by remember { mutableStateOf(currentSimulated?.isWeekend ?: false) }
  var weekendLabel by remember { mutableStateOf(currentSimulated?.weekendLabel ?: "Saturday") }
  var day by remember { mutableStateOf(currentSimulated?.day ?: DayOfWeekKey.MON) }
  var minutesSlider by remember {
    mutableFloatStateOf((currentSimulated?.minutesOfDay ?: (9 * 60 + 20)).toFloat())
  }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = ext.overlay,
    shape = RoundedCornerShape(topStart = ConcentricRadii.SheetTop, topEnd = ConcentricRadii.SheetTop)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 6.dp)
        .padding(bottom = 22.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(
        text = "Preview a time",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = "Check how your timetable looks at another day or time",
        style = MaterialTheme.typography.bodySmall,
        color = ext.inkMuted
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        PresetChip("8:00 AM") {
          isWeekend = false; day = DayOfWeekKey.MON; minutesSlider = (8 * 60).toFloat()
        }
        PresetChip("First class") {
          isWeekend = false; day = DayOfWeekKey.MON; minutesSlider = (9 * 60 + 20).toFloat()
        }
        PresetChip("Minor slot") {
          isWeekend = false; day = DayOfWeekKey.MON; minutesSlider = (12 * 60 + 35).toFloat()
        }
        PresetChip("After classes") {
          isWeekend = false; day = DayOfWeekKey.TUE; minutesSlider = (17 * 60 + 15).toFloat()
        }
        PresetChip("Sunday") {
          isWeekend = true; weekendLabel = "Sunday"; minutesSlider = (19 * 60).toFloat()
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        DayOfWeekKey.entries.forEach { d ->
          val active = !isWeekend && day == d
          DayChip(d.shortName, active) { isWeekend = false; day = d }
        }
        DayChip("Sat", isWeekend && weekendLabel == "Saturday") {
          isWeekend = true; weekendLabel = "Saturday"
        }
        DayChip("Sun", isWeekend && weekendLabel == "Sunday") {
          isWeekend = true; weekendLabel = "Sunday"
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .tactileWell(
            shape = RoundedCornerShape(TactileTokens.RadiusCard),
            fill = ext.well,
            borderColor = ext.hairline
          )
          .padding(horizontal = 16.dp, vertical = 12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Time of day",
            style = MonoCodeStyle,
            color = ext.inkMuted
          )
          Text(
            text = TimeFormatters.formatMinutes(minutesSlider.roundToInt()),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onBackground
          )
        }
        Slider(
          value = minutesSlider,
          onValueChange = { minutesSlider = it },
          valueRange = (7 * 60f)..(20 * 60f),
          steps = ((20 - 7) * 12) - 1,
          colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = ext.hairlineStrong
          )
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        PillSecondaryButton(
          text = "Use live time",
          onClick = { onApply(null); onDismiss() },
          modifier = Modifier.weight(1f)
        )
        PillPrimaryButton(
          text = "Preview time",
          useAccent = true,
          onClick = {
            onApply(
              SimulatedMoment(
                isWeekend = isWeekend,
                weekendLabel = weekendLabel,
                day = day,
                minutesOfDay = minutesSlider.roundToInt()
              )
            )
            onDismiss()
          },
          modifier = Modifier
            .weight(1.2f)
            .testTag("apply_time_preview_button")
        )
      }
    }
  }
}

@Composable
private fun PresetChip(label: String, onClick: () -> Unit) {
  val ext = IndusTheme.colors
  val chipShape = TactileTokens.Pill
  val interactionSource = remember { MutableInteractionSource() }
  Box(
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clip(chipShape)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = true),
        onClick = onClick
      ),
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .tactilePressScale(interactionSource, TactileTokens.CompactPressScale)
        .tactileRaised(
          shape = chipShape,
          borderColor = ext.hairlineStrong,
          elevation = 1.5.dp
        )
        .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
      Text(
        text = label,
        style = MonoCodeStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurface
      )
    }
  }
}

@Composable
private fun DayChip(label: String, selected: Boolean, onClick: () -> Unit) {
  val ext = IndusTheme.colors
  val chipShape = TactileTokens.Pill
  val interactionSource = remember { MutableInteractionSource() }
  Box(
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clip(chipShape)
      .selectable(
        selected = selected,
        interactionSource = interactionSource,
        indication = ripple(bounded = true),
        role = Role.RadioButton,
        onClick = onClick
      ),
    contentAlignment = Alignment.Center
  ) {
    val chipMod = if (selected) {
      Modifier.tactilePrimarySurface(
        shape = chipShape,
        fill = MaterialTheme.colorScheme.primary,
        elevation = 2.dp
      )
    } else {
      Modifier.tactileRaised(
        shape = chipShape,
        borderColor = ext.hairlineStrong,
        elevation = 1.5.dp
      )
    }
    Box(
      modifier = Modifier
        .tactilePressScale(interactionSource, TactileTokens.CompactPressScale)
        .then(chipMod)
        .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
      Text(
        text = label,
        style = MonoCodeStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptionPickerSheet(
  title: String,
  options: List<PickerOption>,
  selectedId: String,
  onSelect: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val ext = IndusTheme.colors
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = ext.overlay,
    shape = RoundedCornerShape(topStart = ConcentricRadii.SheetTop, topEnd = ConcentricRadii.SheetTop)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 6.dp)
        .padding(bottom = 22.dp)
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(bottom = 12.dp)
      )
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .tactileRaised(
            shape = RoundedCornerShape(TactileTokens.RadiusCard),
            elevation = 2.dp
          )
      ) {
        options.forEachIndexed { idx, opt ->
          val selected = opt.id == selectedId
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
                onClick = { onSelect(opt.id) }
              )
              .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                  contentDescription = "Selected",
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
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = opt.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
              )
              if (opt.subtitle.isNotBlank()) {
                Text(
                  text = opt.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = ext.inkMuted
                )
              }
            }
          }
          if (idx < options.lastIndex) {
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataAuditSheet(
  notes: List<AuditNoteJson>,
  onDismiss: () -> Unit
) {
  val ext = IndusTheme.colors
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = ext.overlay,
    shape = RoundedCornerShape(topStart = ConcentricRadii.SheetTop, topEnd = ConcentricRadii.SheetTop)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 6.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Text(
        text = "Source notes",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground
      )
      Text(
        text = "Notes on missing rooms and differences in the campus timetables",
        style = MaterialTheme.typography.bodySmall,
        color = ext.inkMuted
      )
      Spacer(modifier = Modifier.height(2.dp))
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .tactileRaised(
            shape = RoundedCornerShape(TactileTokens.RadiusCard),
            elevation = 2.dp
          )
      ) {
        notes.forEachIndexed { idx, item ->
          Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
              text = item.title,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = item.detail,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          if (idx < notes.lastIndex) {
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          }
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      PillPrimaryButton(
        text = "Done",
        onClick = onDismiss,
        useAccent = false,
        modifier = Modifier.fillMaxWidth()
      )
    }
  }
}
