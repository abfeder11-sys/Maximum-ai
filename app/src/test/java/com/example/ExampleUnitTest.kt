package com.example

import com.example.data.model.GoalHorizon
import com.example.data.model.GrowthDomain
import com.example.data.model.MemoryCategory
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun growthDomains_coverAllSixAreas() {
        assertEquals(6, GrowthDomain.entries.size)
        assertEquals(GrowthDomain.SELF_MASTERY, GrowthDomain.fromKey("שליטה עצמית"))
        assertEquals(GrowthDomain.LEARNING_GROWTH, GrowthDomain.fromKey("LEARNING_GROWTH"))
        assertEquals(GrowthDomain.BODY_ENERGY, GrowthDomain.fromKey("גוף ואנרגיה"))
        assertEquals(GrowthDomain.CAREER_MONEY, GrowthDomain.fromKey("קריירה וכסף"))
        assertEquals(GrowthDomain.RELATIONSHIPS, GrowthDomain.fromKey("מערכות יחסים"))
        assertEquals(GrowthDomain.IDENTITY_MEANING, GrowthDomain.fromKey("זהות ומשמעות"))
    }

    @Test
    fun goalHorizons_resolveProperly() {
        assertEquals(GoalHorizon.SHORT, GoalHorizon.fromKey("SHORT"))
        assertEquals(GoalHorizon.MEDIUM, GoalHorizon.fromKey("טווח בינוני"))
        assertEquals(GoalHorizon.LONG, GoalHorizon.fromKey("LONG"))
    }

    @Test
    fun memoryCategories_separateHypothesesFromConfirmedFacts() {
        assertTrue(MemoryCategory.FACT.isUserConfirmedDefault)
        assertTrue(MemoryCategory.APPROVED_INSIGHT.isUserConfirmedDefault)
        assertFalse(MemoryCategory.COACH_HYPOTHESIS.isUserConfirmedDefault)
    }

    @Test
    fun dateUtils_generatesDistinctTodayAndTomorrowKeys() {
        val today = DateUtils.todayKey()
        val tomorrow = DateUtils.tomorrowKey()
        assertEquals(10, today.length)
        assertEquals(10, tomorrow.length)
        assertTrue(today != tomorrow)
        assertEquals(7, DateUtils.lastNDaysKeys(7).size)
        assertEquals(30, DateUtils.lastNDaysKeys(30).size)
    }
}
