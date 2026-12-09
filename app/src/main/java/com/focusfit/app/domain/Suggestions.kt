package com.focusfit.app.domain

import com.focusfit.app.domain.model.UserProfile
import com.focusfit.app.domain.model.WorkMode
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.ceil

/** What tapping a suggestion does. */
sealed interface SuggestionAction {
    data object None : SuggestionAction
    data object AddWater : SuggestionAction
    data class StartRoutine(val routineId: String) : SuggestionAction
}

enum class SuggestionRule {
    MISSED_SESSION, BACK_TO_BACK, EVENING_STEPS, PRE_TRAINING, POST_TRAINING,
    WATER_BEHIND, WEIGHT_TOO_FAST, WEIGHT_PLATEAU, PROTEIN_HABIT, TOO_HARD, OFFICE_DAY, READING_EVENING,
}

data class Suggestion(
    val rule: SuggestionRule,
    val emoji: String,
    val title: String,
    val text: String,
    val action: SuggestionAction = SuggestionAction.None,
    val actionLabel: String? = null,
    /** False when a scheduled reminder already covers this, so it's only shown as a banner. */
    val notify: Boolean = true,
)

/** Everything the rules look at. Built by the data layer; kept plain so the rules are easy to test. */
data class SuggestionInput(
    val now: LocalDateTime,
    val profile: UserProfile,
    val stepGoal: Int,
    /** Today's saved progress by task id. */
    val today: Map<String, TaskProgress>,
    /** Yesterday's saved progress by task id. */
    val yesterday: Map<String, TaskProgress>,
    /** Consecutive previous days (not counting today) without the protein to-do ticked. */
    val proteinMissedDays: Int,
    /** RPE of the most recent guided sessions, oldest first. */
    val recentRpe: List<Int>,
    val weights: List<WeightEntry> = emptyList(),
)

/**
 * Offline, rule-based suggestions (docs/PRODUCT_SPEC.md F7). Returns every rule that applies now,
 * most important first; the caller shows one as a banner and caps notifications per day.
 */
object SuggestionEngine {

    private const val STEPS_PER_MIN = 100
    private const val PROTEIN_MISS_DAYS = 3

    fun evaluate(i: SuggestionInput): List<Suggestion> {
        val date = i.now.toLocalDate()
        val time = i.now.toLocalTime()

        val day = WeekPlanner.dayPlan(i.profile, date)
        val yesterdayPlan = WeekPlanner.dayPlan(i.profile, date.minusDays(1))
        val dayBefore = WeekPlanner.dayPlan(i.profile, date.minusDays(2))
        val tasks = DailyTaskGenerator.tasksFor(i.profile, date, emptyList(), i.stepGoal)
        fun done(id: String) = tasks.firstOrNull { it.id == id }?.isDone(i.today[id]) == true
        val out = mutableListOf<Suggestion>()

        // Missed a session yesterday and today is free → offer a short catch-up (morning to evening).
        if (!day.isTrainingDay && time.isBefore(LocalTime.of(20, 0))) {
            yesterdayPlan.sessions.firstOrNull { s ->
                (s.type == SessionType.SPORT || s.type == SessionType.CORE) &&
                    i.yesterday[s.taskId]?.checked != true
            }?.let { missed ->
                out += Suggestion(
                    SuggestionRule.MISSED_SESSION, "🔁", tr("Missed ${missed.title} yesterday?", "Falhaste ${missed.title} ontem?"),
                    tr("No problem. A 5-min Quick Core today keeps the habit going.", "Não faz mal. 5 min de Core Rápido hoje mantêm o hábito."),
                    SuggestionAction.StartRoutine("quick_core"), tr("Start Quick Core", "Começar Core Rápido"),
                )
            }
        }

        // Two sport days in a row → recovery focus.
        if (yesterdayPlan.isTrainingDay && dayBefore.isTrainingDay && !day.isTrainingDay && time.isBefore(LocalTime.of(14, 0))) {
            out += Suggestion(
                SuggestionRule.BACK_TO_BACK, "🧘", tr("Recovery day", "Dia de recuperação"),
                tr("Two training days in a row. 10 min of mobility and an early night help you recover.", "Dois dias de treino seguidos. 10 min de mobilidade e deitar cedo ajudam a recuperar."),
                SuggestionAction.StartRoutine(WeekPlanner.MOBILITY), tr("Start mobility", "Começar mobilidade"),
            )
        }

        // Evening and well behind on steps.
        val steps = i.today["steps"]?.value ?: 0
        if (time >= LocalTime.of(18, 0) && time < LocalTime.of(21, 30) && steps > 0 && steps < i.stepGoal / 2) {
            val minutes = (ceil((i.stepGoal - steps).toDouble() / STEPS_PER_MIN / 5) * 5).toInt().coerceAtMost(60)
            out += Suggestion(
                SuggestionRule.EVENING_STEPS, "👟", tr("You're at ${"%,d".format(steps)} steps", "Vais em ${"%,d".format(steps)} passos"),
                tr("A $minutes-min walk gets you close to ${"%,d".format(i.stepGoal)}.", "Uma caminhada de $minutes min deixa-te perto de ${"%,d".format(i.stepGoal)}."),
            )
        }

        // Around today's sport session.
        day.sessions.filter { it.type == SessionType.SPORT && it.time != null }.forEach { s ->
            val start = s.time!!
            val end = start.plusMinutes(s.durationMin.toLong())
            when {
                time >= start.minusHours(3) && time < start.minusHours(1) -> out += Suggestion(
                    SuggestionRule.PRE_TRAINING, s.emoji, tr("${s.title} at $start", "${s.title} às $start"),
                    tr("Fuel up 2–3 h before: a carb + protein snack like a banana with yogurt, or a ham & cheese toast.", "Abastece 2–3 h antes: um lanche com hidratos e proteína, como banana com iogurte ou uma tosta mista."),
                    notify = false, // the training reminder already covers this
                )
                time >= end && time < end.plusHours(3) -> out += Suggestion(
                    SuggestionRule.POST_TRAINING, "🍗", tr("Good session!", "Boa sessão!"),
                    tr("Aim for ~40 g of protein at your next meal to recover.", "Aponta para ~40 g de proteína na próxima refeição para recuperar."),
                )
            }
        }

        // Afternoon and behind on water.
        val waterTask = tasks.first { it.id == "water" }
        val waterTarget = (waterTask.kind as TaskKind.Counter).target
        if (time >= LocalTime.of(15, 0) && time < LocalTime.of(21, 0) && (i.today["water"]?.value ?: 0) < waterTarget / 2) {
            out += Suggestion(
                SuggestionRule.WATER_BEHIND, "💧", tr("Catch up on water", "Põe a água em dia"),
                tr("You're under half your ${waterTarget / 1000.0} L. Have a glass now.", "Estás abaixo de metade dos teus ${waterTarget / 1000.0} L. Bebe um copo agora."),
                SuggestionAction.AddWater, tr("+250 ml", "+250 ml"), notify = false,
            )
        }

        when (WeightAdvice.check(i.profile, i.weights, date)) {
            WeightAdvice.Kind.TOO_FAST -> out += Suggestion(
                SuggestionRule.WEIGHT_TOO_FAST, "⚖️", tr("Losing weight fast", "A perder peso depressa"),
                tr("Over 1% of your weight per week. Eat ~150 kcal more a day (e.g. a yogurt) to protect your muscle.", "Mais de 1% do teu peso por semana. Come ~150 kcal a mais por dia (ex.: um iogurte) para proteger o músculo."),
            )
            WeightAdvice.Kind.PLATEAU -> out += Suggestion(
                SuggestionRule.WEIGHT_PLATEAU, "⚖️", tr("Weight has been flat for 3 weeks", "O peso está estável há 3 semanas"),
                tr("Totally normal. Small fix: ~150 kcal less a day, or 1,000 more steps.", "É perfeitamente normal. Pequeno ajuste: ~150 kcal a menos por dia, ou mais 1000 passos."),
            )
            null -> Unit
        }

        if (i.proteinMissedDays >= PROTEIN_MISS_DAYS && !done("protein")) {
            out += Suggestion(
                SuggestionRule.PROTEIN_HABIT, "🥚", tr("Easy protein wins", "Proteína fácil"),
                tr("Skyr or cottage cheese, 2 boiled eggs, or tuna on toast are ~15–25 g each, no cooking needed.", "Skyr ou queijo cottage, 2 ovos cozidos ou atum numa tosta têm ~15–25 g cada, sem cozinhar."),
            )
        }

        if (i.recentRpe.size >= 2 && i.recentRpe.takeLast(2).all { it >= Progression.HARD_RPE }) {
            out += Suggestion(
                SuggestionRule.TOO_HARD, "⬇", tr("Workouts feel very hard", "Os treinos estão muito difíceis"),
                tr("Use the Easier buttons next session. Consistency beats intensity.", "Usa os botões Mais fácil na próxima sessão. A consistência vence a intensidade."),
                notify = false,
            )
        }

        if (day.workMode == WorkMode.OFFICE && time >= LocalTime.of(6, 0) && time < LocalTime.of(11, 0)) {
            out += Suggestion(
                SuggestionRule.OFFICE_DAY, "🏢", tr("Office day", "Dia de escritório"),
                tr("Get off one stop early or plan a 20-min lunch walk. Pack a lunch with protein.", "Sai uma paragem antes ou planeia uma caminhada de 20 min ao almoço. Leva um almoço com proteína."),
            )
        }

        if (time >= LocalTime.of(21, 30) && time < LocalTime.of(23, 0) && !done("reading")) {
            out += Suggestion(
                SuggestionRule.READING_EVENING, "📖", tr("Wind down with a book", "Abranda com um livro"),
                tr("10 pages before bed. Screens off helps you sleep too.", "10 páginas antes de dormir. Desligar os ecrãs também ajuda a dormir."),
                notify = false, // the reading reminder already covers this
            )
        }

        return out.sortedBy { it.rule.ordinal } // enum order = priority
    }
}
