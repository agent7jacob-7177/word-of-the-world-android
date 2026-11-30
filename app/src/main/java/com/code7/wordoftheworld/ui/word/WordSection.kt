package com.code7.wordoftheworld.ui.word

import androidx.annotation.StringRes
import com.code7.wordoftheworld.R

/** The sections of a word page, in page order. */
enum class WordSection(
    @param:StringRes val label: Int,
) {
    ORIGIN(R.string.section_tab_origin),
    MAP(R.string.section_tab_map),
    CULTURE(R.string.section_tab_culture),
    FACTS(R.string.section_tab_facts),
    SOURCES(R.string.section_tab_sources),
    ;

    /** Key of the section's item in the page list. */
    val key: String get() = "section-$name"
}
