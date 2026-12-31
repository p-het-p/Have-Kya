package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BlockCategory
import com.example.data.HeroStatus
import com.example.data.ScheduleBlock
import com.example.data.SimulatedMoment
import com.example.data.StudentProfile
import com.example.data.TimeFormatters
import com.example.data.TodaySnapshot
import com.example.ui.components.ClassTypeBadge
import com.example.ui.components.EditorialHeader
import com.example.ui.components.LivePulseDot
import com.example.ui.components.PillSecondaryButton
import com.example.ui.components.ScheduleBlockCard
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.SwipeableScheduleBlockRow
import com.example.ui.components.TactileIconButton
import com.example.ui.components.TactileTagChip
import com.example.ui.components.TactileTokens
import com.example.ui.components.rememberReducedMotion
import com.example.ui.components.tactileClickable
import com.example.ui.components.tactilePressScale
import com.example.ui.components.tactileRaised
import com.example.ui.components.tactileWell
import com.example.ui.theme.IndusTheme
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.RoomCodeStyle

@Composable
fun TodayScreen(
  profile: StudentProfile,
  snapshot: TodaySnapshot,
  simulatedMoment: SimulatedMoment?,
  isAlertsMutedToday: Boolean = false,
  onClearSimulator: () -> Unit,
  onToggleDayOff: (dateIso: String, dateLabel: String) -> Unit,
  onShareDay: () -> Unit,
  onToggleCancelBlock: (ScheduleBlock) -> Unit = {},
  onSelectBlock: (ScheduleBlock) -> Unit
) {
  val ext = IndusTheme.colors
  val activeBlockId = (snapshot.heroStatus as? HeroStatus.InClass)?.current?.id
  val activeClasses = snapshot.blocks.count {
    it.category != BlockCategory.FREE && it.category != BlockCategory.RECESS
  }

  val eyebrow = buildString {
    append("${profile.divisionBatchCode} · ${profile.electiveA.key} · ${profile.electiveB.key}")
    if (isAlertsMutedToday && !snapshot.isDayOff) append(" · Alerts muted")
  }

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
          title = "${snapshot.shownDay.fullName}\nSchedule",
          eyebrow = eyebrow,
          eyebrowColor = if (simulatedMoment != null) MaterialTheme.colorScheme.primary else ext.inkMuted,
          trailingContent = {
            TactileIconButton(
              icon = Icons.Outlined.Share,
              contentDescription = "Share schedule as text",
              onClick = onShareDay,
              modifier = Modifier.testTag("share_today_button")
            )
          }
        )
      }

      if (simulatedMoment != null) {
        item(key = "sim_pill") {
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .tactileWell(
                shape = TactileTokens.Pill,
                fill = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (ext.isDark) 0.35f else 0.55f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                innerDepth = false
              )
              .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Previewing ${simulatedMoment.displayLabel}",
              style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            IconButton(
              onClick = onClearSimulator,
              modifier = Modifier.testTag("clear_time_simulator_button")
            ) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Use live time",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
              )
            }
          }
        }
      }

      if (snapshot.rolloverLabel != null) {
        item(key = "rollover") {
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = snapshot.rolloverLabel,
            style = MonoCodeStyle,
            color = ext.inkMuted
          )
        }
      }

      item(key = "hero") {
        Spacer(modifier = Modifier.height(16.dp))
        StaggeredEntrance(index = 0) {
          HeroStatusCard(
            status = snapshot.heroStatus,
            onRestoreDayOff = {
              onToggleDayOff(snapshot.shownDateIso, snapshot.shownDateLabel)
            },
            onSelectBlock = onSelectBlock
          )
        }
      }

      if (snapshot.clashCount > 0) {
        item(key = "clash_warning") {
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .tactileRaised(
                shape = RoundedCornerShape(TactileTokens.RadiusControl + 2.dp),
                fill = ext.clashBg,
                borderColor = ext.clashBorder,
                elevation = 1.5.dp,
                showTopHighlight = false
              )
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.WarningAmber,
              contentDescription = "Clash",
              tint = ext.clash,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = "${snapshot.clashCount} ${if (snapshot.clashCount == 1) "class clashes" else "classes clash"} today · Both stay visible",
              style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
              color = ext.clash
            )
          }
        }
      }

      if (!snapshot.isDayOff) {
        item(key = "timeline_title") {
          Spacer(modifier = Modifier.height(22.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = if (snapshot.isShowingNextDay) "${snapshot.shownDay.fullName} schedule" else "Today's schedule",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
              color = ext.inkMuted
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              if (snapshot.shownDateIso.isNotBlank()) {
                val dayOffInteraction = remember { MutableInteractionSource() }
                Box(
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(TactileTokens.Pill)
                    .clickable(
                      interactionSource = dayOffInteraction,
                      indication = ripple(bounded = true),
                      onClick = { onToggleDayOff(snapshot.shownDateIso, snapshot.shownDateLabel) }
                    )
                    .testTag("today_mark_day_off_button"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "Day off",
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                      .tactilePressScale(dayOffInteraction, TactileTokens.CompactPressScale)
                      .tactileRaised(
                        shape = TactileTokens.Pill,
                        borderColor = ext.hairlineStrong,
                        elevation = 1.5.dp
                      )
                      .padding(horizontal = 11.dp, vertical = 5.dp)
                  )
                }
              }
              Text(
                text = "$activeClasses ${if (activeClasses == 1) "class" else "classes"}",
                style = MonoCodeStyle,
                color = ext.inkMuted
              )
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
        }

        if (snapshot.blocks.isNotEmpty()) {
          item(key = "timeline_panel") {
            StaggeredEntrance(index = 1) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .tactileRaised(
                    shape = RoundedCornerShape(TactileTokens.RadiusCard),
                    elevation = 2.5.dp
                  )
              ) {
                snapshot.blocks.forEachIndexed { idx, block ->
                  SwipeableScheduleBlockRow(
                    block = block,
                    isCurrent = block.id == activeBlockId,
                    isToday = !snapshot.isShowingNextDay,
                    onClick = { onSelectBlock(block) },
                    onToggleCancel = { onToggleCancelBlock(block) }
                  )
                  if (idx < snapshot.blocks.lastIndex) {
                    HorizontalDivider(
                      color = ext.hairline,
                      thickness = TactileTokens.Hairline
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (snapshot.unannouncedMinors.isNotEmpty()) {
        item(key = "unannounced_minors") {
          Spacer(modifier = Modifier.height(20.dp))
          Text(
            text = "Minors without fixed times",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = ext.inkMuted,
            modifier = Modifier.padding(bottom = 8.dp)
          )
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .tactileRaised(
                shape = RoundedCornerShape(TactileTokens.RadiusCard),
                elevation = 2.dp
              )
          ) {
            snapshot.unannouncedMinors.forEachIndexed { idx, item ->
              Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
              ) {
                Text(
                  text = "${item.code} · ${item.name}",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "${item.note}${if (item.coordinator.isNotBlank() && item.coordinator != "Not announced") " · ${item.coordinator}" else ""}",
                  style = MonoCodeStyle,
                  color = ext.inkMuted
                )
              }
              if (idx < snapshot.unannouncedMinors.lastIndex) {
                HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HeroStatusCard(
  status: HeroStatus,
  onRestoreDayOff: () -> Unit,
  onSelectBlock: (ScheduleBlock) -> Unit
) {
  val ext = IndusTheme.colors
  val reducedMotion = rememberReducedMotion()
  val panelShape = RoundedCornerShape(TactileTokens.RadiusPanel)

  when (status) {
    is HeroStatus.InClass -> {
      val current = status.current
      val interactionSource = remember { MutableInteractionSource() }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .tactilePressScale(interactionSource = interactionSource, pressedScale = TactileTokens.PressScale)
          .tactileRaised(
            shape = panelShape,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            borderWidth = 0.75.dp,
            elevation = 4.dp
          )
          .clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = { onSelectBlock(current) }
          )
          .testTag("hero_in_class_card")
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              LivePulseDot(dotSize = 7.dp, color = MaterialTheme.colorScheme.primary)
              Text(
                text = "In progress",
                style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
              )
            }
            TactileTagChip(
              text = "${status.minutesLeft} min left",
              fg = MaterialTheme.colorScheme.onPrimary,
              fill = MaterialTheme.colorScheme.primary,
              borderColor = MaterialTheme.colorScheme.primary
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          Text(
            text = current.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
          )

          Spacer(modifier = Modifier.height(10.dp))

          Text(
            text = current.roomDisplay,
            style = RoomCodeStyle,
            color = if (current.isMovedRoom || current.hasCustomMinorRoom) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onBackground
            }
          )

          Spacer(modifier = Modifier.height(6.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            ClassTypeBadge(classType = current.classType, hasClash = current.hasClash)
            if (current.isMovedRoom) {
              TactileTagChip(text = "Moved", fg = MaterialTheme.colorScheme.primary)
            } else if (current.hasCustomMinorRoom) {
              TactileTagChip(text = "Your room", fg = MaterialTheme.colorScheme.primary)
            }
            if (current.batchLabel.isNotBlank()) {
              TactileTagChip(text = current.batchLabel)
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = if (current.fullTeacherName != "-" && current.fullTeacherName.isNotBlank()) {
                current.fullTeacherName
              } else {
                ""
              },
              style = MonoCodeStyle,
              color = ext.inkMuted,
              modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = current.timeRangeText,
              style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          val animatedProgress by animateFloatAsState(
            targetValue = status.progress.coerceIn(0.03f, 1f),
            animationSpec = if (reducedMotion) spring(stiffness = Spring.StiffnessHigh) else spring(stiffness = Spring.StiffnessLow),
            label = "hero_progress_fill"
          )

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(4.dp)
              .tactileWell(
                shape = TactileTokens.Pill,
                fill = ext.well,
                borderColor = ext.hairline,
                innerDepth = false
              )
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(4.dp)
                .clip(TactileTokens.Pill)
                .background(MaterialTheme.colorScheme.primary)
            )
          }

          if (status.next != null) {
            val next = status.next
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .tactileClickable(pressedScale = TactileTokens.RowPressScale) { onSelectBlock(next) }
                .padding(top = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Up next · ${next.startTimeText}",
                  style = MonoCodeStyle,
                  color = ext.inkMuted
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "${next.title} · ${next.roomDisplay}",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.onSurface
                )
              }
              Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = "View next class",
                tint = ext.inkMuted,
                modifier = Modifier.size(17.dp)
              )
            }
          }
        }
      }
    }

    is HeroStatus.Upcoming -> {
      val next = status.next
      val interactionSource = remember { MutableInteractionSource() }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .tactilePressScale(interactionSource = interactionSource, pressedScale = TactileTokens.PressScale)
          .tactileRaised(
            shape = panelShape,
            borderColor = ext.hairlineStrong,
            elevation = 3.5.dp
          )
          .clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = { onSelectBlock(next) }
          )
          .testTag("hero_upcoming_card")
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = if (status.currentFreeBlock != null) "Free now · Up next" else "Up next",
              style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
              color = ext.inkMuted
            )
            TactileTagChip(
              text = TimeFormatters.formatCountdown(status.minutesUntil),
              fg = ext.liveGreen,
              fill = ext.liveGreenBg,
              borderColor = ext.emeraldBorder
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Text(
            text = next.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
          )

          Spacer(modifier = Modifier.height(10.dp))

          Text(
            text = next.roomDisplay,
            style = RoomCodeStyle,
            color = if (next.isMovedRoom || next.hasCustomMinorRoom) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onBackground
            }
          )

          Spacer(modifier = Modifier.height(6.dp))

          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            ClassTypeBadge(classType = next.classType, hasClash = next.hasClash)
            if (next.isMovedRoom) {
              TactileTagChip(text = "Moved", fg = MaterialTheme.colorScheme.primary)
            } else if (next.hasCustomMinorRoom) {
              TactileTagChip(text = "Your room", fg = MaterialTheme.colorScheme.primary)
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = if (next.fullTeacherName != "-") next.fullTeacherName else next.sourceOrigin,
              style = MonoCodeStyle,
              color = ext.inkMuted,
              modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = next.timeRangeText,
              style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface
            )
          }
        }
      }
    }

    is HeroStatus.NextDayPreview -> {
      val first = status.firstClass
      val interactionSource = remember { MutableInteractionSource() }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .then(
            if (first != null) {
              Modifier.tactilePressScale(interactionSource = interactionSource, pressedScale = TactileTokens.PressScale)
            } else {
              Modifier
            }
          )
          .tactileRaised(
            shape = panelShape,
            borderColor = ext.hairlineStrong,
            elevation = 3.dp
          )
          .then(
            if (first != null) {
              Modifier.clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = { onSelectBlock(first) }
              )
            } else {
              Modifier
            }
          )
          .testTag("hero_next_day_card")
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Text(
            text = status.reason,
            style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary
          )
          Spacer(modifier = Modifier.height(10.dp))
          if (first != null) {
            Text(
              text = "First class ${status.targetDay.fullName}",
              style = MonoCodeStyle,
              color = ext.inkMuted
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = first.title,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = first.roomDisplay,
              style = RoomCodeStyle,
              color = if (first.isMovedRoom || first.hasCustomMinorRoom) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onBackground
              }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              TactileTagChip(text = first.timeRangeText)
              ClassTypeBadge(classType = first.classType)
            }
          } else {
            Text(
              text = "No classes on ${status.targetDay.fullName}.",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface
            )
          }
        }
      }
    }

    is HeroStatus.DayOff -> {
      val nextFirst = status.nextFirstClass
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .tactileRaised(
            shape = panelShape,
            borderColor = ext.emeraldBorder,
            borderWidth = 0.75.dp,
            elevation = 3.dp
          )
          .testTag("hero_day_off_card")
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          TactileTagChip(
            text = "Day off · ${status.dateLabel}",
            fg = ext.liveGreen,
            fill = ext.liveGreenBg,
            borderColor = ext.emeraldBorder
          )
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "No classes today",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Reminders and widgets are paused for this date.",
            style = MaterialTheme.typography.bodySmall,
            color = ext.inkMuted
          )
          if (nextFirst != null) {
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Next on ${status.nextCollegeDay.fullName} · ${nextFirst.startTimeText}",
              style = MonoCodeStyle,
              color = ext.inkMuted
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = "${nextFirst.title} · ${nextFirst.roomDisplay}",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface
            )
          }
          Spacer(modifier = Modifier.height(16.dp))
          PillSecondaryButton(
            text = "Restore classes",
            onClick = onRestoreDayOff,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("hero_restore_day_off_button")
          )
        }
      }
    }
  }
}
