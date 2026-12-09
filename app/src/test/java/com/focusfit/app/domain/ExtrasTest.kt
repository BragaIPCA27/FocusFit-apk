package com.focusfit.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ExtrasTest {
    private val friday = LocalDate.of(2026, 12, 11)

    @Test fun `training load compares this week with the usual`() {
        val sports = (1L..3L).map { w -> SportLog(friday.minusWeeks(w), "Padel", 60, 5, 3) } + // 300 a week before
            listOf(SportLog(friday, "Padel", 90, 8, 3), SportLog(friday.minusDays(2), "Padel", 60, 7, 3)) // 1140 this week
        val s = TrainingLoad.summary(sports, emptyList(), friday)
        assertEquals(1140, s.thisWeek)
        assertEquals(300, s.usual)
        assertEquals(TrainingLoad.Status.HIGH, s.status)
        assertEquals(150, s.sportMinutes)
    }

    @Test fun `no usual load without two earlier weeks`() {
        val s = TrainingLoad.summary(listOf(SportLog(friday, "Padel", 60, 5, 3)), emptyList(), friday)
        assertNull(s.usual)
        assertEquals(TrainingLoad.Status.NO_HISTORY, s.status)
    }

    @Test fun `home workouts count towards the load`() {
        val s = TrainingLoad.summary(emptyList(), listOf(WorkoutLog(friday, "core_a", 1, 900, 6)), friday)
        assertEquals(90, s.thisWeek)
    }

    @Test fun `sleep across midnight`() {
        assertEquals(450, SleepNight(friday, LocalTime.of(23, 30), LocalTime.of(7, 0)).minutes)
        assertEquals(420, SleepNight(friday, LocalTime.of(0, 30), LocalTime.of(7, 30)).minutes)
        assertEquals("7 h 30", SleepStats.format(450))
    }

    @Test fun `sleep average uses the last week only`() {
        val nights = listOf(
            SleepNight(friday.minusDays(1), LocalTime.of(23, 0), LocalTime.of(7, 0)),
            SleepNight(friday.minusDays(2), LocalTime.of(0, 0), LocalTime.of(7, 0)),
            SleepNight(friday.minusDays(20), LocalTime.of(21, 0), LocalTime.of(9, 0)),
        )
        assertEquals(450, SleepStats.weekAverage(nights, friday))
    }

    @Test fun `gym records`() {
        val sets = listOf(
            GymSet(1, friday, "Bench press", 8, 60.0),
            GymSet(2, friday, "bench press ", 5, 70.0),
            GymSet(3, friday, "Squat", 5, 80.0),
        )
        assertEquals(70.0, GymRecords.records(sets).getValue("bench press").kg, 0.0)
        assertTrue(GymRecords.isRecord(GymSet(4, friday, "Bench press", 3, 72.5), sets))
        assertFalse(GymRecords.isRecord(GymSet(4, friday, "Bench press", 3, 70.0), sets))
        assertFalse("first set of an exercise isn't a record", GymRecords.isRecord(GymSet(4, friday, "Deadlift", 5, 100.0), sets))
    }

    @Test fun `plank challenge grows 5 s a day and closes after 30 days`() {
        val start = friday
        val c = Challenge(1, ChallengeType.PLANK, start, null, false, (0L..24L).map { start.plusDays(it) }.toSet())
        assertEquals(20, Challenge.plankSeconds(1))
        assertEquals(165, Challenge.plankSeconds(30))
        assertEquals(6, c.dayOn(start.plusDays(5)))
        assertNull(Challenge.close(c, start.plusDays(29)))
        assertEquals(true, Challenge.close(c, start.plusDays(30)))
        assertEquals(false, Challenge.close(c.copy(doneDays = emptySet()), start.plusDays(30)))
    }

    @Test fun `achievements`() {
        val earned = Achievement.earnedBy(AchievementStats(bestStreak = 8, homeSessions = 1, waterTotalMl = 100_000))
        assertTrue(Achievement.STREAK_7 in earned)
        assertTrue(Achievement.FIRST_SESSION in earned)
        assertTrue(Achievement.WATER_100 in earned)
        assertFalse(Achievement.STREAK_30 in earned)
    }

    @Test fun `best streak`() {
        val d = friday
        val ratios = mapOf(d to 1.0, d.plusDays(1) to 0.9, d.plusDays(2) to 0.5, d.plusDays(3) to 1.0)
        assertEquals(2, bestStreak(ratios))
    }

    @Test fun `shopping list merges ingredients`() {
        val a = MealIdea("a", "Eggs on toast", "BREAKFAST", 25, ingredients = listOf("Eggs", "Bread"))
        val b = MealIdea("b", "Omelette", "DINNER", 30, ingredients = listOf("Eggs", "Spinach"))
        val list = ShoppingList.build(listOf(a, b, a))
        assertEquals(listOf("Bread", "Eggs", "Spinach"), list.map { it.name })
        assertEquals(3, list.first { it.name == "Eggs" }.count)
    }

    @Test fun `office breaks skip lunch`() {
        assertEquals(7, OfficeBreaks.TIMES.size)
        assertFalse(LocalTime.of(13, 0) in OfficeBreaks.TIMES)
    }
}
