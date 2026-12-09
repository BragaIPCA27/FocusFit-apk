package com.focusfit.app.data

import com.focusfit.app.data.local.AchievementEntity
import com.focusfit.app.data.local.ExtrasDao
import com.focusfit.app.domain.Achievement
import com.focusfit.app.domain.AchievementStats
import com.focusfit.app.domain.Challenge
import com.focusfit.app.domain.GymRecords
import com.focusfit.app.domain.Progression
import com.focusfit.app.domain.bestStreak
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Earned achievements, and the check that awards new ones (also closes challenges that ran out). */
@Singleton
class AchievementRepository @Inject constructor(
    private val dao: ExtrasDao,
    private val daily: DailyRepository,
    private val plans: PlanRepository,
    private val reading: ReadingRepository,
    private val weights: WeightRepository,
    private val extras: ExtrasRepository,
) {
    private val mutex = Mutex()

    /** Achievement → day it was earned. */
    val unlocked: Flow<Map<Achievement, LocalDate>> = dao.observeAchievements().map { rows ->
        rows.mapNotNull { r -> Achievement.entries.firstOrNull { it.name == r.id }?.let { it to LocalDate.parse(r.unlockedOn) } }.toMap()
    }

    suspend fun stats(today: LocalDate = LocalDate.now()): AchievementStats {
        val logs = plans.workoutLogs.first()
        val sets = extras.gymSets.first().sortedBy { it.id }
        return AchievementStats(
            bestStreak = bestStreak(daily.ratiosSince(LocalDate.of(2000, 1, 1)).first()),
            booksFinished = reading.books.first().count { it.finishedOn != null },
            maxRoutineLevel = logs.groupBy { it.routineId }.values.maxOfOrNull { Progression.status(it).level } ?: 1,
            waterTotalMl = dao.totalWaterMl(),
            homeSessions = logs.size,
            sportSessions = extras.sportLogs.first().size,
            weighIns = weights.entries.first().size,
            photos = extras.photos.first().size,
            challengesCompleted = extras.challenges.first().count { it.completed },
            gymRecords = sets.withIndex().count { (i, s) -> GymRecords.isRecord(s, sets.take(i)) },
        )
    }

    /** Closes challenges that ran out, awards new achievements and returns them (empty most of the time). */
    suspend fun check(today: LocalDate = LocalDate.now()): List<Achievement> = mutex.withLock {
        extras.challenges.first().forEach { c -> Challenge.close(c, today)?.let { done -> extras.endChallenge(c, c.end, done) } }
        val have = dao.achievements().map { it.id }.toSet()
        val new = Achievement.earnedBy(stats(today)).filter { it.name !in have }
        new.forEach { dao.insertAchievement(AchievementEntity(it.name, today.toString())) }
        new
    }
}
