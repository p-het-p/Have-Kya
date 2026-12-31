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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ScheduleBlock
import com.example.data.ScheduleOverrides
import com.example.data.TimetableCatalog
import com.example.domain.ScheduleResolver
import com.example.ui.components.PillSecondaryButton
import com.example.ui.components.TactileTokens
import com.example.ui.components.tactileClickable
import com.example.ui.components.tactilePressScale
import com.example.ui.components.tactilePrimarySurface
import com.example.ui.components.tactileRaised
import com.example.ui.components.tactileWell
import com.example.ui.theme.IndusTheme
import com.example.ui.theme.MonoCodeStyle

@Composable
fun DirectoryTab(
  catalog: TimetableCatalog,
  myOverrides: ScheduleOverrides,
  searchQuery: String,
  onClearSearch: () -> Unit,
  onSelectBlock: (ScheduleBlock) -> Unit = {}
) {
  val ext = IndusTheme.colors
  var showTeachers by remember { mutableStateOf(false) }
  var expandedKey by remember { mutableStateOf<String?>(null) }

  val q = searchQuery.trim().lowercase()
  val teachers by remember(catalog, q) {
    derivedStateOf {
      val all = ScheduleResolver.buildTeacherDirectory(catalog)
      if (q.isEmpty()) all else all.filter {
        it.name.lowercase().contains(q) ||
          it.code.lowercase().contains(q) ||
          it.roleHint.lowercase().contains(q) ||
          it.coreSessions.any { r -> r.room.lowercase().contains(q) || r.subject.lowercase().contains(q) }
      }
    }
  }
  val subjects by remember(catalog, q) {
    derivedStateOf {
      val all = ScheduleResolver.buildSubjectDirectory(catalog)
      if (q.isEmpty()) all else all.filter {
        it.name.lowercase().contains(q) ||
          it.code.lowercase().contains(q) ||
          it.key.lowercase().contains(q) ||
          it.facultySummary.lowercase().contains(q) ||
          it.coreSessions.any { r -> r.room.lowercase().contains(q) }
      }
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      BrowseFilterPill("Subjects (${subjects.size})", !showTeachers) { showTeachers = false; expandedKey = null }
      BrowseFilterPill("Faculty (${teachers.size})", showTeachers) { showTeachers = true; expandedKey = null }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 108.dp)
    ) {
      if (showTeachers) {
        if (teachers.isEmpty()) {
          item(key = "teachers_empty") {
            ActionableEmptyCard(
              title = "No matching faculty",
              message = if (searchQuery.isNotBlank()) {
                "Nothing matched \"${searchQuery.trim()}\". Try a name, code, or subject."
              } else {
                "No faculty entries are listed."
              },
              actionLabel = "Clear search",
              actionTag = "directory_clear_search_button",
              onAction = onClearSearch
            )
          }
        } else {
          item(key = "teachers_panel") {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .tactileRaised(
                  shape = RoundedCornerShape(TactileTokens.RadiusCard),
                  elevation = 2.5.dp
                )
            ) {
              teachers.forEachIndexed { idx, teacher ->
                val expanded = expandedKey == teacher.code
                Column(modifier = Modifier.fillMaxWidth()) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .minimumInteractiveComponentSize()
                      .tactileClickable(pressedScale = TactileTokens.RowPressScale) {
                        expandedKey = if (expanded) null else teacher.code
                      }
                      .padding(horizontal = 14.dp, vertical = 12.dp)
                      .testTag("dir_teacher_${teacher.code}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.weight(1f)
                    ) {
                      Box(
                        modifier = Modifier
                          .size(18.dp)
                          .clip(CircleShape)
                          .then(
                            if (expanded) Modifier.background(MaterialTheme.colorScheme.primary)
                            else Modifier
                              .background(ext.well)
                              .border(1.dp, ext.controlBorder, CircleShape)
                          )
                      )
                      Spacer(modifier = Modifier.width(12.dp))
                      Column {
                        Text(
                          text = teacher.name,
                          style = MaterialTheme.typography.titleSmall,
                          color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                          text = "${teacher.code} · ${teacher.coreSessions.size} weekly ${if (teacher.coreSessions.size == 1) "class" else "classes"}${if (teacher.roleHint.isNotBlank()) " · ${teacher.roleHint}" else ""}",
                          style = MonoCodeStyle,
                          color = ext.inkMuted
                        )
                      }
                    }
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
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                        .tactileWell(
                          shape = RoundedCornerShape(TactileTokens.RadiusControl),
                          fill = ext.well,
                          borderColor = ext.hairline,
                          innerDepth = false
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                      teacher.coreSessions.forEachIndexed { rIdx, row ->
                        val period = catalog.periodByNumber[row.period]
                        Row(
                          modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .tactileClickable(pressedScale = TactileTokens.RowPressScale) {
                              onSelectBlock(buildBrowseBlock(catalog, row, myOverrides))
                            }
                            .padding(vertical = 8.dp),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          Text(
                            text = "${row.day} ${period?.start ?: "P${row.period}"} · ${row.subject} (Div ${row.divs}${if (row.batch != "-") " B${row.batch}" else ""})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                          )
                          Spacer(modifier = Modifier.width(8.dp))
                          Text(
                            text = ScheduleResolver.formatRoom(row.room),
                            style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                          )
                        }
                        if (rIdx < teacher.coreSessions.lastIndex) {
                          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                        }
                      }
                      if (teacher.minorNotes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        teacher.minorNotes.forEach { mn ->
                          Text(
                            text = "Minor: $mn",
                            style = MonoCodeStyle,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 4.dp)
                          )
                        }
                      }
                    }
                  }
                }
                if (idx < teachers.lastIndex) {
                  HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                }
              }
            }
          }
        }
      } else {
        if (subjects.isEmpty()) {
          item(key = "subjects_empty") {
            ActionableEmptyCard(
              title = "No matching subjects",
              message = if (searchQuery.isNotBlank()) {
                "Nothing matched \"${searchQuery.trim()}\". Try a subject name, code, or faculty."
              } else {
                "No subject entries are listed."
              },
              actionLabel = "Clear search",
              actionTag = "directory_clear_search_button",
              onAction = onClearSearch
            )
          }
        } else {
          item(key = "subjects_panel") {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .tactileRaised(
                  shape = RoundedCornerShape(TactileTokens.RadiusCard),
                  elevation = 2.5.dp
                )
            ) {
              subjects.forEachIndexed { idx, subj ->
                val expanded = expandedKey == subj.code
                Column(modifier = Modifier.fillMaxWidth()) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .minimumInteractiveComponentSize()
                      .tactileClickable(
                        enabled = subj.coreSessions.isNotEmpty(),
                        pressedScale = TactileTokens.RowPressScale
                      ) {
                        expandedKey = if (expanded) null else subj.code
                      }
                      .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.weight(1f)
                    ) {
                      Box(
                        modifier = Modifier
                          .size(18.dp)
                          .clip(CircleShape)
                          .then(
                            if (expanded) Modifier.background(MaterialTheme.colorScheme.primary)
                            else Modifier
                              .background(ext.well)
                              .border(
                                1.dp,
                                if (subj.isMinor) ext.controlBorder else MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                CircleShape
                              )
                          )
                      )
                      Spacer(modifier = Modifier.width(12.dp))
                      Column {
                        Text(
                          text = subj.name,
                          style = MaterialTheme.typography.titleSmall,
                          color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                          text = "${subj.code}${if (subj.tag.isNotBlank()) " · ${subj.tag}" else ""} · ${subj.sessionCount} ${if (subj.sessionCount == 1) "class" else "classes"}",
                          style = MonoCodeStyle,
                          color = ext.inkMuted
                        )
                        Text(
                          text = subj.facultySummary,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                    }
                    if (subj.coreSessions.isNotEmpty()) {
                      Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = ext.inkMuted
                      )
                    }
                  }
                  AnimatedVisibility(visible = expanded && subj.coreSessions.isNotEmpty()) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                        .tactileWell(
                          shape = RoundedCornerShape(TactileTokens.RadiusControl),
                          fill = ext.well,
                          borderColor = ext.hairline,
                          innerDepth = false
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                      subj.coreSessions.forEachIndexed { rIdx, row ->
                        val period = catalog.periodByNumber[row.period]
                        Row(
                          modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .tactileClickable(pressedScale = TactileTokens.RowPressScale) {
                              onSelectBlock(buildBrowseBlock(catalog, row, myOverrides))
                            }
                            .padding(vertical = 8.dp),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          Text(
                            text = "${row.day} ${period?.start ?: "P${row.period}"} · Div ${row.divs}${if (row.sec != "-") " ${row.sec}" else ""}${if (row.batch != "-") " B${row.batch}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                          )
                          Spacer(modifier = Modifier.width(8.dp))
                          Text(
                            text = "${row.teacher} · ${ScheduleResolver.formatRoom(row.room)}",
                            style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                          )
                        }
                        if (rIdx < subj.coreSessions.lastIndex) {
                          HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
                        }
                      }
                    }
                  }
                }
                if (idx < subjects.lastIndex) {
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

@Composable
internal fun BrowseFilterPill(
  label: String,
  selected: Boolean,
  role: Role = Role.RadioButton,
  onClick: () -> Unit
) {
  val ext = IndusTheme.colors
  val pillShape = TactileTokens.Pill
  val interactionSource = remember { MutableInteractionSource() }
  Box(
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clip(pillShape)
      .selectable(
        selected = selected,
        interactionSource = interactionSource,
        indication = ripple(bounded = true),
        role = role,
        onClick = onClick
      ),
    contentAlignment = Alignment.Center
  ) {
    val pillMod = if (selected) {
      Modifier.tactilePrimarySurface(
        shape = pillShape,
        fill = MaterialTheme.colorScheme.primary,
        elevation = 2.dp
      )
    } else {
      Modifier.tactileRaised(
        shape = pillShape,
        borderColor = ext.hairlineStrong,
        elevation = 1.5.dp
      )
    }
    Box(
      modifier = Modifier
        .tactilePressScale(interactionSource, TactileTokens.CompactPressScale)
        .then(pillMod)
        .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
      Text(
        text = label,
        style = MonoCodeStyle.copy(
          fontSize = 12.sp,
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        ),
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
internal fun ActionableEmptyCard(
  title: String,
  message: String,
  actionLabel: String,
  actionTag: String,
  onAction: () -> Unit
) {
  val ext = IndusTheme.colors
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 12.dp)
      .tactileRaised(
        shape = RoundedCornerShape(TactileTokens.RadiusCard),
        elevation = 2.5.dp
      )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Icon(
        imageVector = Icons.Outlined.SearchOff,
        contentDescription = null,
        tint = ext.inkMuted,
        modifier = Modifier.size(26.dp)
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )
      Spacer(modifier = Modifier.height(6.dp))
      PillSecondaryButton(
        text = actionLabel,
        onClick = onAction,
        modifier = Modifier.testTag(actionTag)
      )
    }
  }
}
