package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockCategory
import com.example.data.ClassType
import com.example.data.CoreRowJson
import com.example.data.DayOfWeekKey
import com.example.data.MinorTrackJson
import com.example.data.ScheduleBlock
import com.example.data.ScheduleOverrides
import com.example.data.TimetableCatalog
import com.example.domain.ScheduleResolver
import com.example.ui.components.EditorialHeader
import com.example.ui.components.TactileTagChip
import com.example.ui.components.TactileTokens
import com.example.ui.components.tactileClickable
import com.example.ui.components.tactilePressScale
import com.example.ui.components.tactileRaised
import com.example.ui.components.tactileWell
import com.example.ui.theme.IndusTheme
import com.example.ui.theme.MonoCodeStyle

private enum class BrowseSection(val label: String) {
  DIRECTORY("Subjects & Faculty"),
  MINORS("Minors")
}

@Composable
fun BrowseScreen(
  catalog: TimetableCatalog,
  myOverrides: ScheduleOverrides,
  onSelectBlock: (ScheduleBlock) -> Unit = {}
) {
  val ext = IndusTheme.colors
  var activeSection by remember { mutableStateOf(BrowseSection.DIRECTORY) }
  var searchQuery by remember { mutableStateOf("") }
  var searchFocused by remember { mutableStateOf(false) }
  var expandedTracks by remember { mutableStateOf(setOf(1, 2, 9)) }

  val filteredTracks by remember(catalog, searchQuery) {
    derivedStateOf {
      val q = searchQuery.trim().lowercase()
      if (q.isEmpty()) catalog.minorTracks else catalog.minorTracks.filter { track ->
        track.name.lowercase().contains(q) ||
          track.subjects.any { s ->
            s.name.lowercase().contains(q) ||
              s.code.lowercase().contains(q) ||
              s.coordinator.lowercase().contains(q) ||
              s.sections.any { sec ->
                sec.branches.lowercase().contains(q) ||
                  sec.faculty.lowercase().contains(q) ||
                  sec.slots.any { it.room.lowercase().contains(q) || it.day.lowercase().contains(q) }
              }
          }
      }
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
      Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        EditorialHeader(
          title = "Campus\nBrowse",
          eyebrow = "Subjects · Faculty · Minor tracks"
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Recessed well 2-tab segmented control with raised active thumb
        Box(
          modifier = Modifier
            .fillMaxWidth()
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
              .heightIn(min = 44.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            BrowseSection.entries.forEach { sec ->
              SegmentTab(
                text = sec.label,
                selected = activeSection == sec,
                onClick = { activeSection = sec },
                modifier = Modifier
                  .weight(1f)
                  .testTag("browse_tab_${sec.name.lowercase()}")
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Recessed well tactile search input
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .tactileWell(
              shape = TactileTokens.Pill,
              fill = ext.well,
              borderColor = if (searchFocused) MaterialTheme.colorScheme.primary else ext.hairlineStrong,
              borderWidth = if (searchFocused) TactileTokens.FocusRing else TactileTokens.Hairline
            )
            .padding(start = 16.dp, end = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = if (searchFocused) MaterialTheme.colorScheme.primary else ext.inkMuted,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Box(modifier = Modifier.weight(1f)) {
            if (searchQuery.isEmpty()) {
              Text(
                text = when (activeSection) {
                  BrowseSection.DIRECTORY -> "Search subject, faculty, or room"
                  BrowseSection.MINORS -> "Search track, subject, faculty, or branch"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ext.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            BasicTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onBackground
              ),
              cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
              modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { searchFocused = it.isFocused }
                .testTag("browse_search_input")
            )
          }
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Clear search",
                tint = ext.inkMuted,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }

      when (activeSection) {
        BrowseSection.DIRECTORY -> DirectoryTab(
          catalog = catalog,
          myOverrides = myOverrides,
          searchQuery = searchQuery,
          onClearSearch = { searchQuery = "" },
          onSelectBlock = onSelectBlock
        )

        BrowseSection.MINORS -> {
          Spacer(modifier = Modifier.height(10.dp))
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 108.dp)
          ) {
            if (filteredTracks.isEmpty()) {
              item(key = "minors_empty") {
                ActionableEmptyCard(
                  title = "No matching minor tracks",
                  message = if (searchQuery.isNotBlank()) {
                    "Nothing matched \"${searchQuery.trim()}\". Try a track name, subject, or faculty."
                  } else {
                    "No minor tracks are listed yet."
                  },
                  actionLabel = "Clear search",
                  actionTag = "minors_clear_search_button",
                  onAction = { searchQuery = "" }
                )
              }
            } else {
              item(key = "minors_panel") {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .tactileRaised(
                      shape = RoundedCornerShape(TactileTokens.RadiusCard),
                      elevation = 2.5.dp
                    )
                ) {
                  filteredTracks.forEachIndexed { idx, track ->
                    val isExpanded = track.number in expandedTracks || searchQuery.isNotBlank()
                    MinorTrackCard(
                      track = track,
                      expanded = isExpanded,
                      onToggle = {
                        expandedTracks = if (track.number in expandedTracks) {
                          expandedTracks - track.number
                        } else {
                          expandedTracks + track.number
                        }
                      }
                    )
                    if (idx < filteredTracks.lastIndex) {
                      HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SegmentTab(
  text: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val ext = IndusTheme.colors
  val interactionSource = remember { MutableInteractionSource() }
  val mod = if (selected) {
    Modifier.tactileRaised(
      shape = TactileTokens.Pill,
      borderColor = ext.hairline,
      elevation = 2.dp
    )
  } else {
    Modifier.clip(TactileTokens.Pill)
  }
  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .heightIn(min = 38.dp)
      .tactilePressScale(interactionSource = interactionSource, pressedScale = TactileTokens.CompactPressScale)
      .then(mod)
      .selectable(
        selected = selected,
        interactionSource = interactionSource,
        indication = ripple(bounded = true),
        role = Role.Tab,
        onClick = onClick
      )
      .padding(horizontal = 12.dp, vertical = 8.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = text,
      style = MonoCodeStyle.copy(
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
      ),
      color = if (selected) MaterialTheme.colorScheme.onSurface else ext.inkMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

internal fun buildBrowseBlock(
  catalog: TimetableCatalog,
  row: CoreRowJson,
  overrides: ScheduleOverrides
): ScheduleBlock {
  val day = DayOfWeekKey.fromCode(row.day) ?: DayOfWeekKey.MON
  val period = catalog.periodByNumber[row.period]
  val startMin = period?.startMinutes ?: 0
  val endMin = period?.endMinutes ?: 0
  val subject = catalog.subjectsByKey[row.subject]
  val teacher = catalog.teachersByCode[row.teacher]
  val originalRoom = ScheduleResolver.formatRoom(row.room)
  val overrideKey = "${day.code}_${row.subject}_${startMin}_${endMin}"
  val dateIso = ScheduleResolver.nextDateIsoForDay(day)
  val dateLabel = ScheduleResolver.formatShortDateLabel(dateIso)
  val dayOv = overrides.dayOverrides[overrideKey]?.takeIf { it.appliesToDate == dateIso }
  val movedRoom = dayOv?.movedRoom?.trim().orEmpty()
  val isCanceled = dayOv?.isCanceled == true
  val isMoved = movedRoom.isNotEmpty()
  val classType = when {
    row.subject == "RECESS" -> ClassType.RECESS
    row.subject == "LIBRARY" -> ClassType.LIBRARY
    row.subject == "ATCD" && row.teacher == "SD" -> ClassType.TUTORIAL
    row.batch != "-" -> ClassType.PRACTICAL
    else -> ClassType.LECTURE
  }
  val category = when {
    row.subject == "RECESS" -> BlockCategory.RECESS
    row.subject == "LIBRARY" -> BlockCategory.LIBRARY
    row.subject == "MINOR1" || row.subject == "MINOR2" -> BlockCategory.MINOR_PLACEHOLDER
    row.subject in setOf("MAD", "AJT", "ADF", "IOT", "DIS") -> BlockCategory.ELECTIVE
    else -> BlockCategory.CORE
  }
  val title = when (row.subject) {
    "RECESS" -> "Recess"
    "LIBRARY" -> "Library"
    "MINOR1", "MINOR2" -> "Minor slot"
    else -> subject?.name ?: row.subject
  }
  val divText = "Div ${row.divs}"
  return ScheduleBlock(
    id = "browse_${row.day}_${row.period}_${row.divs}_${row.subject}_${row.sec}_${row.batch}_${row.room}_${row.teacher}",
    day = day,
    subjectKey = row.subject,
    title = title,
    subjectCode = subject?.code?.takeIf { it != "-" } ?: "-",
    classType = classType,
    category = category,
    startMinutes = startMin,
    endMinutes = endMin,
    periodNumbers = listOf(row.period),
    fullTeacherName = teacher?.name ?: if (row.teacher == "-") "-" else row.teacher,
    roomRaw = row.room,
    roomDisplay = if (isMoved) movedRoom else originalRoom,
    isSplitRoom = (if (isMoved) movedRoom else originalRoom).contains("/"),
    batchLabel = if (row.batch == "-") "" else "$divText B${row.batch}",
    sectionLabel = if (row.sec == "-") divText else "$divText · ${row.sec}",
    sourceOrigin = "Core timetable",
    overrideKey = overrideKey,
    personalNote = overrides.classNotes[overrideKey].orEmpty(),
    isCanceled = isCanceled,
    isMovedRoom = isMoved,
    originalRoomDisplay = originalRoom,
    overrideDateIso = dateIso,
    overrideDateLabel = dateLabel
  )
}

@Composable
private fun MinorTrackCard(
  track: MinorTrackJson,
  expanded: Boolean,
  onToggle: () -> Unit
) {
  val ext = IndusTheme.colors
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .tactileClickable(pressedScale = TactileTokens.RowPressScale, onClick = onToggle)
        .padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .then(
              if (expanded) {
                Modifier.background(MaterialTheme.colorScheme.primary)
              } else {
                Modifier
                  .background(ext.well)
                  .border(1.dp, ext.controlBorder, CircleShape)
              }
            ),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "${track.number}",
            style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
            color = if (expanded) MaterialTheme.colorScheme.onPrimary else ext.inkMuted
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = track.name,
            style = MaterialTheme.typography.titleSmall,
            color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Track ${track.number} · ${track.subjects.size} ${if (track.subjects.size == 1) "subject" else "subjects"}" +
              if (track.statusNote.isNotBlank() && !expanded) " · ${track.statusNote}" else "",
            style = MonoCodeStyle,
            color = ext.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
      Spacer(modifier = Modifier.width(10.dp))
      Icon(
        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
        contentDescription = if (expanded) "Collapse" else "Expand",
        tint = ext.inkMuted
      )
    }

    AnimatedVisibility(visible = expanded) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 48.dp, end = 14.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        if (track.subjects.isEmpty()) {
          Text(
            text = track.statusNote.ifBlank { "No subjects or schedule announced." },
            style = MaterialTheme.typography.bodySmall,
            color = ext.inkMuted
          )
        } else {
          track.subjects.forEach { subj ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "${subj.code} · ${subj.name}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = "Coordinator: ${subj.coordinator.ifBlank { "Not listed" }}",
                style = MaterialTheme.typography.bodySmall,
                color = ext.inkMuted
              )
              if (subj.note.isNotBlank()) {
                Text(
                  text = subj.note,
                  style = MaterialTheme.typography.bodySmall,
                  color = ext.amber
                )
              }

              subj.sections.forEach { sec ->
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .tactileWell(
                      shape = RoundedCornerShape(TactileTokens.RadiusControl),
                      fill = if (sec.isCe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (ext.isDark) 0.24f else 0.35f) else ext.well,
                      borderColor = if (sec.isCe) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else ext.hairline,
                      innerDepth = false
                    )
                    .padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = "Sec ${sec.label} · ${sec.branches}",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.weight(1f)
                    )
                    if (sec.isCe) {
                      TactileTagChip(
                        text = "CE",
                        fg = MaterialTheme.colorScheme.onPrimary,
                        fill = MaterialTheme.colorScheme.primary,
                        borderColor = MaterialTheme.colorScheme.primary
                      )
                    }
                  }
                  Text(
                    text = sec.faculty,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  if (sec.labB1Faculty.isNotBlank() || sec.labB2Faculty.isNotBlank()) {
                    Text(
                      text = "Lab B1/A1: ${sec.labB1Faculty} · B2/A2: ${sec.labB2Faculty}",
                      style = MonoCodeStyle,
                      color = ext.inkMuted
                    )
                  }
                  if (sec.slots.isEmpty()) {
                    Text(
                      text = "Schedule not announced",
                      style = MaterialTheme.typography.bodySmall,
                      color = ext.inkMuted
                    )
                  } else {
                    sec.slots.forEach { slot ->
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                      ) {
                        Text(
                          text = "${slot.day}  ${slot.start}–${slot.end}",
                          style = MonoCodeStyle,
                          color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                          text = ScheduleResolver.formatRoom(slot.room),
                          style = MonoCodeStyle,
                          color = if (slot.room == "-") ext.inkMuted else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
