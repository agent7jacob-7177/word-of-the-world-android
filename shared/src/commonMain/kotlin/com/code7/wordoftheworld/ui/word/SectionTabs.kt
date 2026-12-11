package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.section_tab_description
import com.code7.wordoftheworld.ui.res.stringResource
import kotlin.math.roundToInt

/** Chips that jump to a section; [selected] is the one in view and is kept visible in the row. */
@Composable
internal fun SectionTabs(
    selected: WordSection,
    onSelect: (WordSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    val positions = remember { mutableMapOf<WordSection, Int>() }
    val reduceMotion = rememberReduceMotion()
    LaunchedEffect(selected) {
        // Leave part of the previous chip in view.
        val previous = WordSection.entries.getOrNull(selected.ordinal - 1)
        val target = positions[previous] ?: 0
        if (reduceMotion) scroll.scrollTo(target) else scroll.animateScrollTo(target)
    }
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
            .selectableGroup()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WordSection.entries.forEach { section ->
            SectionTab(
                section = section,
                selected = section == selected,
                onClick = { onSelect(section) },
                modifier = Modifier.onPlaced { positions[section] = it.positionInParent().x.roundToInt() },
            )
        }
    }
}

@Composable
private fun SectionTab(
    section: WordSection,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(section.label)
    val description = stringResource(Res.string.section_tab_description, label)
    Surface(
        selected = selected,
        onClick = onClick,
        modifier =
            modifier.testTag("section-tab-${section.name.lowercase()}").semantics {
                role = Role.Tab
                contentDescription = description
            },
        shape = RoundedCornerShape(16.dp),
        color =
            if (selected) MaterialTheme.colorScheme.inverseSurface else MaterialTheme.colorScheme.surface,
        contentColor =
            if (selected) {
                MaterialTheme.colorScheme.inverseOnSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
    ) {
        Text(
            label,
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
    }
}
