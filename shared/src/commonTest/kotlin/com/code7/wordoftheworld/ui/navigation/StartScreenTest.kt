package com.code7.wordoftheworld.ui.navigation

import com.code7.wordoftheworld.domain.quiz.QuizMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StartScreenTest {
    @Test
    fun tabsByName() {
        assertEquals(StartScreen.Tab(TodayRoute), StartScreen.parse("today"))
        assertEquals(StartScreen.Tab(ExploreRoute), StartScreen.parse("Explore"))
        assertEquals(StartScreen.Tab(PassportRoute), StartScreen.parse("passport"))
        assertEquals(StartScreen.Tab(SettingsRoute), StartScreen.parse(" settings "))
        assertEquals(StartScreen.Atlas, StartScreen.parse("atlas"))
    }

    @Test
    fun wordAndQuizCarryTheirIds() {
        assertEquals(StartScreen.ExploreWord("komorebi-jpn"), StartScreen.parse("explore:komorebi-jpn"))
        assertEquals(StartScreen.Word("hygge"), StartScreen.parse("word:hygge"))
        assertEquals(StartScreen.Quiz("hygge", QuizMode.REPLAY), StartScreen.parse("quiz:hygge:REPLAY"))
        assertEquals(StartScreen.Quiz("hygge", QuizMode.DAILY), StartScreen.parse("quiz:hygge"))
        assertEquals(StartScreen.Quiz("hygge", QuizMode.DAILY), StartScreen.parse("quiz:hygge:NOPE"))
    }

    @Test
    fun nothingForUnknownOrIncompleteSpecs() {
        assertNull(StartScreen.parse(null))
        assertNull(StartScreen.parse(""))
        assertNull(StartScreen.parse("welcome"))
        assertNull(StartScreen.parse("explore:"))
        assertNull(StartScreen.parse("word:"))
        assertNull(StartScreen.parse("quiz"))
    }
}
