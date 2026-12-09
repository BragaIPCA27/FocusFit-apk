package com.focusfit.app.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

// ───────────────────────────── Sport sessions & training load ─────────────────────────────

/** A sport session the user logged. [effort] 1–10, [feeling] 1–5. */
data class SportLog(val date: LocalDate, val title: String, val minutes: Int, val effort: Int, val feeling: Int)

/**
 * Weekly training load = minutes × effort (session-RPE), from sport sessions and guided home workouts.
 * This week is compared with the average of the 3 weeks before it.
 */
object TrainingLoad {

    /** This week is "a lot more than usual" above this ratio, and "lighter than usual" below [LOW]. */
    const val HIGH = 1.3
    const val LOW = 0.7

    enum class Status { NO_HISTORY, LOW, NORMAL, HIGH }

    data class Summary(
        /** Load per week, oldest first; the last one is this week. */
        val weeks: List<Int>,
        val thisWeek: Int,
        val usual: Int?,
        val status: Status,
        val sportMinutes: Int,
    )

    fun load(minutes: Int, effort: Int) = minutes * effort.coerceIn(1, 10)

    fun summary(sports: List<SportLog>, workouts: List<WorkoutLog>, today: LocalDate, weeks: Int = 4): Summary {
        val monday = today.with(DayOfWeek.MONDAY)
        val starts = (weeks - 1 downTo 0).map { monday.minusWeeks(it.toLong()) }
        fun weekLoad(start: LocalDate): Int {
            val end = start.plusDays(6)
            val inWeek = { d: LocalDate -> !d.isBefore(start) && !d.isAfter(end) }
            return sports.filter { inWeek(it.date) }.sumOf { load(it.minutes, it.effort) } +
                workouts.filter { inWeek(it.date) }.sumOf { load((it.durationSec + 30) / 60, it.rpe) }
        }
        val loads = starts.map(::weekLoad)
        val thisWeek = loads.last()
        val previous = loads.dropLast(1)
        val hasHistory = previous.count { it > 0 } >= 2
        val usual = if (hasHistory) previous.average().toInt() else null
        val status = when {
            usual == null || usual == 0 -> Status.NO_HISTORY
            thisWeek > usual * HIGH -> Status.HIGH
            // Only call it light once the week is mostly over.
            thisWeek < usual * LOW && today.dayOfWeek >= DayOfWeek.FRIDAY -> Status.LOW
            else -> Status.NORMAL
        }
        val sportMinutes = sports.filter { !it.date.isBefore(monday) && !it.date.isAfter(today) }.sumOf { it.minutes }
        return Summary(loads, thisWeek, usual, status, sportMinutes)
    }
}

// ───────────────────────────── Sleep ─────────────────────────────

/** One night: went to bed on [date] at [bed], woke at [wake] (the next morning if earlier than [bed]). */
data class SleepNight(val date: LocalDate, val bed: LocalTime, val wake: LocalTime) {
    val minutes: Int
        get() {
            val m = Duration.between(bed, wake).toMinutes().toInt()
            return if (m <= 0) m + 24 * 60 else m
        }
}

object SleepStats {
    /** Average minutes over the last 7 nights that have a log, or null with none. */
    fun weekAverage(nights: List<SleepNight>, today: LocalDate): Int? =
        nights.filter { !it.date.isBefore(today.minusDays(7)) && it.date.isBefore(today) }
            .takeIf { it.isNotEmpty() }?.map { it.minutes }?.average()?.toInt()

    fun format(minutes: Int): String = "${minutes / 60} h ${"%02d".format(minutes % 60)}"
}

// ───────────────────────────── Gym ─────────────────────────────

data class GymSet(val id: Long, val date: LocalDate, val exercise: String, val reps: Int, val kg: Double)

object GymRecords {
    /** Heaviest set per exercise (ties go to more reps). Exercise names match ignoring case. */
    fun records(sets: List<GymSet>): Map<String, GymSet> =
        sets.groupBy { it.exercise.trim().lowercase() }
            .mapValues { (_, s) -> s.maxWith(compareBy<GymSet> { it.kg }.thenBy { it.reps }) }
            .values.associateBy { it.exercise.trim() }

    /** True when [set] beats every earlier set of the same exercise. */
    fun isRecord(set: GymSet, earlier: List<GymSet>): Boolean {
        val same = earlier.filter { it.id != set.id && it.exercise.trim().equals(set.exercise.trim(), ignoreCase = true) }
        if (same.isEmpty()) return false
        val best = same.maxWith(compareBy<GymSet> { it.kg }.thenBy { it.reps })
        return set.kg > best.kg || (set.kg == best.kg && set.reps > best.reps)
    }
}

// ───────────────────────────── 30-day challenges ─────────────────────────────

enum class ChallengeType(val emoji: String, private val en: String, private val pt: String, private val howEn: String, private val howPt: String) {
    PLANK("🧱", "30 days of plank", "30 dias de prancha", "A plank every day, 5 s longer each day", "Uma prancha por dia, mais 5 s cada dia"),
    STEPS("👟", "10,000 steps a day", "10 000 passos por dia", "Hit 10,000 steps every day", "Chega aos 10 000 passos todos os dias"),
    READING("📖", "Read every day", "Ler todos os dias", "At least 10 pages, every day", "Pelo menos 10 páginas, todos os dias"),
    NO_SWEETS("🍬", "No sweets", "Sem doces", "No sweets or sugary drinks", "Sem doces nem bebidas açucaradas");

    val title: String get() = tr(en, pt)
    val how: String get() = tr(howEn, howPt)
}

data class Challenge(
    val id: Long,
    val type: ChallengeType,
    val start: LocalDate,
    val endedOn: LocalDate?,
    val completed: Boolean,
    val doneDays: Set<LocalDate>,
) {
    val taskId: String get() = "challenge_$id"
    val end: LocalDate get() = start.plusDays(LENGTH - 1L)
    val isActive: Boolean get() = endedOn == null

    /** Day number (1–30) on [date]. */
    fun dayOn(date: LocalDate): Int = (ChronoUnit.DAYS.between(start, date) + 1).toInt().coerceIn(1, LENGTH)
    fun doneCount(): Int = doneDays.count { !it.isBefore(start) && !it.isAfter(end) }

    /** Today's target, e.g. "Plank 45 s". */
    fun todayTarget(date: LocalDate): String = when (type) {
        ChallengeType.PLANK -> tr("Plank ${plankSeconds(dayOn(date))} s", "Prancha ${plankSeconds(dayOn(date))} s")
        ChallengeType.STEPS -> tr("10,000 steps", "10 000 passos")
        ChallengeType.READING -> tr("Read 10 pages", "Ler 10 páginas")
        ChallengeType.NO_SWEETS -> tr("No sweets today", "Hoje sem doces")
    }

    companion object {
        const val LENGTH = 30
        /** A challenge counts as completed with this many of its 30 days done. */
        const val TO_COMPLETE = 24
        fun plankSeconds(day: Int) = 20 + 5 * (day - 1)

        /** Whether a challenge that ran out on or before [today] should be closed, and if it was completed. */
        fun close(c: Challenge, today: LocalDate): Boolean? =
            if (c.isActive && today.isAfter(c.end)) c.doneCount() >= TO_COMPLETE else null
    }
}

// ───────────────────────────── Achievements ─────────────────────────────

/** Totals the achievements are checked against. */
data class AchievementStats(
    val bestStreak: Int = 0,
    val booksFinished: Int = 0,
    val maxRoutineLevel: Int = 1,
    val waterTotalMl: Int = 0,
    val homeSessions: Int = 0,
    val sportSessions: Int = 0,
    val weighIns: Int = 0,
    val photos: Int = 0,
    val challengesCompleted: Int = 0,
    val gymRecords: Int = 0,
)

enum class Achievement(
    val emoji: String,
    private val en: String,
    private val pt: String,
    private val descEn: String,
    private val descPt: String,
    val earned: (AchievementStats) -> Boolean,
) {
    FIRST_SESSION("🎯", "First session", "Primeira sessão", "Finish a guided home session", "Termina uma sessão guiada em casa", { it.homeSessions >= 1 }),
    STREAK_7("🔥", "One week strong", "Uma semana em cheio", "7 good days in a row", "7 dias cumpridos seguidos", { it.bestStreak >= 7 }),
    STREAK_30("🏆", "A month strong", "Um mês em cheio", "30 good days in a row", "30 dias cumpridos seguidos", { it.bestStreak >= 30 }),
    LEVEL_2("⬆️", "Level 2", "Nível 2", "Reach level 2 in a home routine", "Chega ao nível 2 numa rotina em casa", { it.maxRoutineLevel >= 2 }),
    LEVEL_3("🚀", "Top level", "Nível máximo", "Reach level 3 in a home routine", "Chega ao nível 3 numa rotina em casa", { it.maxRoutineLevel >= 3 }),
    FIRST_BOOK("📚", "First book", "Primeiro livro", "Finish a book", "Termina um livro", { it.booksFinished >= 1 }),
    WATER_100("💧", "100 litres", "100 litros", "Drink 100 L of water with the app", "Bebe 100 L de água com a app", { it.waterTotalMl >= 100_000 }),
    SESSIONS_10("💪", "10 home sessions", "10 sessões em casa", "Finish 10 guided sessions", "Termina 10 sessões guiadas", { it.homeSessions >= 10 }),
    SPORT_10("🎾", "10 games logged", "10 jogos registados", "Log 10 sport sessions", "Regista 10 sessões de desporto", { it.sportSessions >= 10 }),
    WEIGH_INS_8("⚖️", "Steady weigh-ins", "Pesagens em dia", "Log 8 weigh-ins", "Regista 8 pesagens", { it.weighIns >= 8 }),
    FIRST_PHOTO("📸", "Before photo", "Foto do antes", "Add a progress photo", "Adiciona uma foto de progresso", { it.photos >= 1 }),
    CHALLENGE("🥇", "Challenge done", "Desafio cumprido", "Complete a 30-day challenge", "Cumpre um desafio de 30 dias", { it.challengesCompleted >= 1 }),
    GYM_RECORD("🏋️", "New record", "Novo recorde", "Beat a personal record at the gym", "Bate um recorde pessoal no ginásio", { it.gymRecords >= 1 });

    val title: String get() = tr(en, pt)
    val description: String get() = tr(descEn, descPt)

    companion object {
        fun earnedBy(stats: AchievementStats): Set<Achievement> = entries.filter { it.earned(stats) }.toSet()
    }
}

/** Longest run of good days (≥ [Streaks.GOOD_DAY]) ever. */
fun bestStreak(ratios: Map<LocalDate, Double>): Int {
    var best = 0
    var run = 0
    var prev: LocalDate? = null
    ratios.filterValues { it >= Streaks.GOOD_DAY }.keys.sorted().forEach { d ->
        run = if (prev?.plusDays(1) == d) run + 1 else 1
        best = maxOf(best, run)
        prev = d
    }
    return best
}

// ───────────────────────────── Shopping list ─────────────────────────────

data class ShoppingItem(val name: String, val count: Int, val meals: List<String>)

object ShoppingList {
    /** Ingredients for [meals] (one entry per planned meal), merged and counted, sorted by name. */
    fun build(meals: List<MealIdea>): List<ShoppingItem> =
        meals.flatMap { m -> m.ingredients.map { it to m.name } }
            .groupBy({ it.first }, { it.second })
            .map { (item, from) -> ShoppingItem(item, from.size, from.distinct()) }
            .sortedBy { it.name.lowercase() }
}

// ───────────────────────────── Office breaks ─────────────────────────────

object OfficeBreaks {
    /** Hourly from 10:00 to 17:00, skipping lunch at 13:00. */
    val TIMES: List<LocalTime> = (10..17).filter { it != 13 }.map { LocalTime.of(it, 0) }

    /** A quick stretch for the break, different each hour. */
    fun stretch(i: Int): String = listOf(
        tr("Stand up, roll your shoulders 10 times.", "Levanta-te e roda os ombros 10 vezes."),
        tr("Stand up and reach for the ceiling for 20 s.", "Levanta-te e estica os braços para o teto 20 s."),
        tr("Walk to get some water.", "Vai buscar água a pé."),
        tr("Chest opener: hands behind your back, 20 s.", "Abre o peito: mãos atrás das costas, 20 s."),
        tr("Neck: ear to shoulder, 15 s each side.", "Pescoço: orelha ao ombro, 15 s de cada lado."),
        tr("10 calf raises by your desk.", "10 elevações de gémeos junto à secretária."),
        tr("Hip flexor stretch, 20 s each side.", "Alonga os flexores da anca, 20 s de cada lado."),
    )[i % 7]
}
