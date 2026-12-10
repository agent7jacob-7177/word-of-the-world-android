package com.code7.wordoftheworld.ui.word

import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.section_tab_culture
import com.code7.wordoftheworld.resources.section_tab_facts
import com.code7.wordoftheworld.resources.section_tab_map
import com.code7.wordoftheworld.resources.section_tab_origin
import com.code7.wordoftheworld.resources.section_tab_sources
import org.jetbrains.compose.resources.StringResource

/** The sections of a word page, in page order. */
enum class WordSection(
    val label: StringResource,
) {
    ORIGIN(Res.string.section_tab_origin),
    MAP(Res.string.section_tab_map),
    CULTURE(Res.string.section_tab_culture),
    FACTS(Res.string.section_tab_facts),
    SOURCES(Res.string.section_tab_sources),
    ;

    /** Key of the section's item in the page list. */
    val key: String get() = "section-$name"
}
