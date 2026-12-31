package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockCategory
import com.example.data.ClassType
import com.example.data.DayOfWeekKey
import com.example.data.ScheduleBlock
import com.example.data.StudentProfile
import com.example.data.TimeFormatters
import com.example.data.TimetableCatalog
import com.example.data.WeekViewMode
import com.example.domain.ScheduleResolver
import com.example.ui.components.EditorialHeader
import com.example.ui.components.ScheduleBlockCard
import com.example.ui.components.SwipeableScheduleBlockRow
import com.example.ui.components.TactileIconButton
import com.example.ui.components.TactileTokens
import com.example.ui.components.tactileClickable
import com.example.ui.components.tactilePressScale
import com.example.ui.components.tactilePrimarySurface
import com.example.ui.components.tactileRaised
import com.example.ui.components.tactileWell
import com.example.ui.theme.IndusTheme
import com.example.ui.theme.MonoCodeStyle
import kotlinx.coroutines.launch

@Composable
fun WeekScreen(
  profile: StudentProfile,
  catalog: TimetableCatalog,
  weekBlocks: Map<DayOfWeekKey, List<ScheduleBlock>>,
  selectedDay: DayOfWeekKey,
  todayCollegeDay: DayOfWeekKey?,
  viewMode: WeekViewMode,
  dayOffDates: Set<String> = emptySet(),
  onSelectDay: (DayOfWeekKey) -> Unit,
  onJumpToToday: () -> Unit,
  onChangeViewMode: (WeekViewMode) -> Unit,
  onToggleDayOff: (dateIso: String, dateLabel: String) -> Unit = { _, _ -> },
  onShareWeek: () -> Unit = {},
  onToggleCancelBlock: (ScheduleBlock) -> Unit = {},
  onSelectBlock: (ScheduleBlock) -> Unit
) {
  val ext = IndusTheme.colors
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val days = DayOfWeekKey.entries
  val initialPage = days.indexOf(selectedDay).coerceAtLeast(0)
  val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { days.size })

  LaunchedEffect(pagerState.currentPage) {
    val pageDay = days[pagerState.currentPage]
    if (pageDay != selectedDay) {
      onSelectDay(pageDay)
    }
  }

  LaunchedEffect(selectedDay) {
    val target = days.indexOf(selectedDay).coerceAtLeast(0)
    if (pagerState.currentPage != target) {
      pagerState.animateScrollToPage(target)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding(),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 760.dp)
    ) {
      EditorialHeader(
        title = "Weekly\nSchedule",
        eyebrow = "Mon–Fri · ${profile.divisionBatchCode} · ${profile.electiveA.key} / ${profile.electiveB.key}",
        modifier = Modifier.padding(horizontal = 20.dp),
        trailingContent = {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            TactileIconButton(
              icon = Icons.Outlined.Share,
              contentDescription = "Share weekly schedule",
              onClick = onShareWeek,
              modifier = Modifier.testTag("share_week_button")
            )
            // Recessed well segmented toggle: Day | Grid
            Box(
              modifier = Modifier
                .tactileWell(
                  shape = TactileTokens.Pill,
                  fill = ext.well,
                  borderColor = ext.hairline
                )
                .padding(3.dp)
            ) {
              Row(
                modifier = Modifier.heightIn(min = 38.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                ViewModeChip(
                  selected = viewMode == WeekViewMode.AGENDA,
                  label = "Day",
                  onClick = { onChangeViewMode(WeekViewMode.AGENDA) },
                  tag = "week_mode_agenda"
                )
                ViewModeChip(
                  selected = viewMode == WeekViewMode.GRID,
                  label = "Grid",
                  onClick = { onChangeViewMode(WeekViewMode.GRID) },
                  tag = "week_mode_grid"
                )
              }
            }
          }
        }
      )

      Spacer(modifier = Modifier.height(14.dp))

      if (viewMode == WeekViewMode.AGENDA) {
        // Recessed well day strip with tactile raised/primary active day thumb
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .tactileWell(
              shape = TactileTokens.Pill,
              fill = ext.well,
              borderColor = ext.hairline
            )
            .padding(3.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 46.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            days.forEachIndexed { idx, day ->
              val selected = day == selectedDay
              val isTodayCol = day == todayCollegeDay
              val dayIso = ScheduleResolver.nextDateIsoForDay(day)
              val isDayOff = dayIso in dayOffDates
              val count = weekBlocks[day].orEmpty().count {
                it.category != BlockCategory.FREE && it.category != BlockCategory.RECESS && !it.isCanceled
              }
              val hasClash = !isDayOff && weekBlocks[day].orEmpty().any { it.hasClash }
              val interactionSource = remember { MutableInteractionSource() }
              val thumbMod = if (selected) {
                Modifier.tactilePrimarySurface(
                  shape = TactileTokens.Pill,
                  fill = MaterialTheme.colorScheme.primary,
                  elevation = 2.dp
                )
              } else {
                Modifier.clip(TactileTokens.Pill)
              }

              Row(
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .heightIn(min = 42.dp)
                  .tactilePressScale(interactionSource = interactionSource, pressedScale = TactileTokens.CompactPressScale)
                  .then(thumbMod)
                  .selectable(
                    selected = selected,
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    role = Role.Tab,
                    onClick = {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onSelectDay(day)
                      scope.launch { pagerState.animateScrollToPage(idx) }
                    }
                  )
                  .padding(horizontal = 2.dp, vertical = 6.dp)
                  .testTag("week_day_${day.code}"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = day.shortName,
                  style = MonoCodeStyle.copy(
                    fontWeight = if (selected || isTodayCol) FontWeight.SemiBold else FontWeight.Medium
                  ),
                  color = when {
                    selected -> MaterialTheme.colorScheme.onPrimary
                    hasClash -> ext.clash
                    isDayOff -> ext.liveGreen
                    isTodayCol -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  }
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                  text = when {
                    isDayOff -> "–"
                    hasClash -> "!"
                    else -> "$count"
                  },
                  style = MonoCodeStyle,
                  color = when {
                    selected -> MaterialTheme.colorScheme.onPrimary
                    hasClash -> ext.clash
                    isDayOff -> ext.liveGreen
                    else -> ext.inkMuted
                  }
                )
              }
            }
          }
        }

        val jumpTarget = todayCollegeDay ?: DayOfWeekKey.MON
        AnimatedVisibility(visible = selectedDay != jumpTarget) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.End
          ) {
            val jumpInteraction = remember { MutableInteractionSource() }
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(TactileTokens.Pill)
                .clickable(
                  interactionSource = jumpInteraction,
                  indication = ripple(bounded = true),
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onJumpToToday()
                  }
                )
                .testTag("week_jump_today_button"),
              contentAlignment = Alignment.Center
            ) {
              Row(
                modifier = Modifier
                  .tactilePressScale(jumpInteraction, TactileTokens.CompactPressScale)
                  .tactileRaised(
                    shape = TactileTokens.Pill,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    elevation = 1.5.dp
                  )
                  .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
              ) {
                Icon(
                  imageVector = Icons.Outlined.Today,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(13.dp)
                )
                Text(
                  text = if (todayCollegeDay != null) "Jump to ${todayCollegeDay.shortName}" else "Jump to Mon",
                  style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.primary
                )
              }
            }
          }
        }

        HorizontalPager(
          state = pagerState,
          modifier = Modifier.fillMaxSize()
        ) { pageIdx ->
          val pageDay = days[pageIdx]
          val pageDateIso = ScheduleResolver.nextDateIsoForDay(pageDay)
          val pageDateLabel = ScheduleResolver.formatShortDateLabel(pageDateIso)
          val isPageDayOff = pageDateIso in dayOffDates
          val dayBlocks = weekBlocks[pageDay].orEmpty()
          val totalMinutes = dayBlocks
            .filter { it.category != BlockCategory.FREE && it.category != BlockCategory.RECESS && !it.isCanceled }
            .sumOf { it.durationMinutes }

          Column(modifier = Modifier.fillMaxSize()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              val dayTag = when {
                isPageDayOff -> " · Day off"
                todayCollegeDay != null && pageDay == todayCollegeDay -> " · Today"
                todayCollegeDay == null && pageDay == DayOfWeekKey.MON -> " · Next"
                else -> ""
              }
              Text(
                text = "${pageDay.fullName}$dayTag",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isPageDayOff) ext.liveGreen else MaterialTheme.colorScheme.onSurface
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                val toggleInteraction = remember { MutableInteractionSource() }
                Box(
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(TactileTokens.Pill)
                    .clickable(
                      interactionSource = toggleInteraction,
                      indication = ripple(bounded = true),
                      onClick = { onToggleDayOff(pageDateIso, pageDateLabel) }
                    )
                    .testTag("week_toggle_day_off_${pageDay.code}"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = if (isPageDayOff) "Restore" else "Day off",
                    style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isPageDayOff) ext.liveGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                      .tactilePressScale(toggleInteraction, TactileTokens.CompactPressScale)
                      .tactileRaised(
                        shape = TactileTokens.Pill,
                        fill = if (isPageDayOff) ext.liveGreenBg else ext.raised,
                        borderColor = if (isPageDayOff) ext.emeraldBorder else ext.hairlineStrong,
                        elevation = 1.5.dp
                      )
                      .padding(horizontal = 11.dp, vertical = 5.dp)
                  )
                }
                if (!isPageDayOff) {
                  Text(
                    text = TimeFormatters.formatDuration(totalMinutes),
                    style = MonoCodeStyle,
                    color = ext.inkMuted
                  )
                }
              }
            }
            if (isPageDayOff) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp, vertical = 8.dp)
                  .tactileRaised(
                    shape = RoundedCornerShape(TactileTokens.RadiusCard),
                    borderColor = ext.emeraldBorder,
                    elevation = 2.dp
                  )
                  .padding(horizontal = 18.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = "Marked as day off ($pageDateLabel)",
                  style = MaterialTheme.typography.titleSmall,
                  color = ext.liveGreen
                )
                Text(
                  text = "No classes, reminders, or widget items for this date. Tap Restore to bring the schedule back.",
                  style = MaterialTheme.typography.bodySmall,
                  color = ext.inkMuted
                )
              }
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 108.dp)
              ) {
                item(key = "day_panel_${pageDay.code}") {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .tactileRaised(
                        shape = RoundedCornerShape(TactileTokens.RadiusCard),
                        elevation = 2.5.dp
                      )
                  ) {
                    dayBlocks.forEachIndexed { idx, block ->
                      SwipeableScheduleBlockRow(
                        block = block,
                        isCurrent = false,
                        isToday = todayCollegeDay != null && pageDay == todayCollegeDay,
                        onClick = { onSelectBlock(block) },
                        onToggleCancel = { onToggleCancelBlock(block) }
                      )
                      if (idx < dayBlocks.lastIndex) {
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
        }
      } else {
        CompactWeekGrid(
          catalog = catalog,
          weekBlocks = weekBlocks,
          onSelectBlock = onSelectBlock
        )
      }
    }
  }
}

@Composable
private fun ViewModeChip(
  selected: Boolean,
  label: String,
  onClick: () -> Unit,
  tag: String
) {
  val interactionSource = remember { MutableInteractionSource() }
  val mod = if (selected) {
    Modifier.tactileRaised(
      shape = TactileTokens.Pill,
      borderColor = IndusTheme.colors.hairline,
      elevation = 2.dp
    )
  } else {
    Modifier.clip(TactileTokens.Pill)
  }
  Box(
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .heightIn(min = 34.dp)
      .tactilePressScale(interactionSource = interactionSource, pressedScale = TactileTokens.CompactPressScale)
      .then(mod)
      .selectable(
        selected = selected,
        interactionSource = interactionSource,
        indication = ripple(bounded = true),
        role = Role.Tab,
        onClick = onClick
      )
      .padding(horizontal = 13.dp, vertical = 6.dp)
      .testTag(tag),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      style = MonoCodeStyle.copy(
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
      ),
      color = if (selected) MaterialTheme.colorScheme.onSurface else IndusTheme.colors.inkMuted
    )
  }
}

@Composable
private fun CompactWeekGrid(
  catalog: TimetableCatalog,
  weekBlocks: Map<DayOfWeekKey, List<ScheduleBlock>>,
  onSelectBlock: (ScheduleBlock) -> Unit
) {
  val ext = IndusTheme.colors
  val hScroll = rememberScrollState()
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .horizontalScroll(hScroll)
      .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 108.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(modifier = Modifier.width(56.dp)) {
        Text(
          text = "Time",
          style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
          color = ext.inkMuted
        )
      }
      DayOfWeekKey.entries.forEach { day ->
        Box(modifier = Modifier.width(128.dp)) {
          Text(
            text = day.shortName,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
          )
        }
      }
    }
    HorizontalDivider(color = ext.hairlineStrong, thickness = TactileTokens.Hairline)

    catalog.periods.forEach { period ->
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
      ) {
        Column(
          modifier = Modifier
            .width(56.dp)
            .padding(top = 6.dp)
        ) {
          Text(
            text = period.start,
            style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = "P${period.number}",
            style = MonoCodeStyle,
            color = ext.inkMuted
          )
        }

        DayOfWeekKey.entries.forEach { day ->
          val matching = weekBlocks[day].orEmpty().filter { block ->
            block.startMinutes < period.endMinutes && block.endMinutes > period.startMinutes
          }
          val block = matching.firstOrNull { it.category != BlockCategory.FREE } ?: matching.firstOrNull()
          val isContinuation = block != null && block.startMinutes < period.startMinutes

          Box(modifier = Modifier.width(128.dp)) {
            if (block == null) {
              Spacer(modifier = Modifier.height(48.dp))
            } else {
              val isCalm = block.category == BlockCategory.FREE || block.category == BlockCategory.RECESS
              val gridShape = RoundedCornerShape(TactileTokens.RadiusControl)
              val cellModifier = when {
                isCalm || isContinuation -> Modifier.tactileWell(
                  shape = gridShape,
                  fill = if (isContinuation) ext.well else ext.panel,
                  borderColor = ext.hairline,
                  innerDepth = false
                )
                else -> Modifier.tactileRaised(
                  shape = gridShape,
                  fill = if (block.hasClash) ext.clashBg else ext.raised,
                  borderColor = when {
                    block.isCanceled || block.hasClash -> ext.clashBorder
                    block.classType == ClassType.PRACTICAL -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                    else -> ext.hairlineStrong
                  },
                  elevation = 2.dp
                )
              }
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 56.dp)
                  .then(cellModifier)
                  .tactileClickable(pressedScale = TactileTokens.CompactPressScale) { onSelectBlock(block) }
              ) {
                Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)) {
                  if (isContinuation) {
                    Text(
                      text = "↳ ${block.title}",
                      style = MonoCodeStyle.copy(fontWeight = FontWeight.Medium),
                      color = ext.inkMuted,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis
                    )
                  } else {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Text(
                        text = if (block.isCanceled) "Canceled" else block.classType.label,
                        style = MonoCodeStyle,
                        color = if (block.isCanceled || block.hasClash) ext.clash
                        else if (block.classType == ClassType.PRACTICAL) MaterialTheme.colorScheme.primary
                        else ext.inkMuted
                      )
                      if (block.hasClash) {
                        Icon(
                          imageVector = Icons.Outlined.WarningAmber,
                          contentDescription = "Clash",
                          tint = ext.clash,
                          modifier = Modifier.size(13.dp)
                        )
                      }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = block.title,
                      style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isCalm || block.isCanceled) FontWeight.Normal else FontWeight.SemiBold,
                        textDecoration = if (block.isCanceled) TextDecoration.LineThrough else TextDecoration.None
                      ),
                      color = if (isCalm || block.isCanceled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis
                    )
                    if (!isCalm) {
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = block.roomDisplay,
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Medium),
                        color = if (block.isMovedRoom || block.hasCustomMinorRoom) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          ext.inkMuted
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Start
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
      HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
    }
  }
}
