package com.focusfit.app.ui.today

import com.focusfit.app.domain.tr
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusfit.app.data.DailyRepository
import com.focusfit.app.data.ProfileRepository
import com.focusfit.app.data.SettingsRepository
import com.focusfit.app.data.StepsRepository
import com.focusfit.app.data.SuggestionRepository
import com.focusfit.app.domain.Suggestion
import com.focusfit.app.domain.DailyTaskGenerator
import com.focusfit.app.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import java.time.LocalTime
import com.focusfit.app.domain.HealthCalculator
import com.focusfit.app.domain.Streaks
import com.focusfit.app.domain.TaskDef
import com.focusfit.app.domain.TaskKind
import com.focusfit.app.domain.TaskProgress
import com.focusfit.app.domain.WeekPlanner
import com.focusfit.app.domain.isDone
import com.focusfit.app.ui.common.WeekDot
import com.focusfit.app.domain.model.WorkMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class TodayItem(val def: TaskDef, val progress: TaskProgress, val done: Boolean)

data class TodayUiState(
    val date: LocalDate,
    val dateLabel: String,
    val dayLabel: String,
    val items: List<TodayItem>,
    val streak: Int,
    val weekScore: Double,
    val stepsLive: Boolean = false,
    /** True when this week's shield already saved the streak from a missed day. */
    val streakProtected: Boolean = false,
    /** Mon–Sun of this week with each day's completion (null = future / nothing logged). */
    val week: List<WeekDot> = emptyList(),
    /** Last 7 days, oldest first, today last. */
    val waterWeek: List<Int> = emptyList(),
    val stepsWeek: List<Int> = emptyList(),
) {
    val doneCount: Int get() = items.count { it.done }
    val progress: Float get() = if (items.isEmpty()) 0f else doneCount / items.size.toFloat()

    private val moveItems get() = items.filter { it.def.id.startsWith("session_") || it.def.kind is TaskKind.Steps }
    private val habitItems get() = items.filter { !it.def.id.startsWith("session_") && it.def.kind == TaskKind.Check }

    /** Training ring: today's sessions plus the steps to-do. */
    val moveDone: Int get() = moveItems.count { it.done }
    val moveTotal: Int get() = moveItems.size

    /** Water ring: ml drunk vs today's target. */
    val waterMl: Int get() = items.firstOrNull { it.def.id == "water" }?.progress?.value ?: 0
    val waterTarget: Int get() = (items.firstOrNull { it.def.id == "water" }?.def?.kind as? TaskKind.Counter)?.target ?: 0

    /** Habits ring: every other tick-off to-do (reading, protein, sleep, your own). */
    val habitsDone: Int get() = habitItems.count { it.done }
    val habitsTotal: Int get() = habitItems.size
}

data class MealsState(
    val logged: List<com.focusfit.app.data.LoggedMeal>,
    val proteinTarget: Int,
    val kcalTarget: Int,
    /** Meal ideas that fit the user's diet, for one-tap logging. */
    val ideas: List<com.focusfit.app.domain.MealIdea>,
) {
    val proteinG: Int get() = logged.sumOf { it.proteinG }
    val kcal: Int get() = logged.sumOf { it.kcal }
}

/** How a new custom to-do repeats. */
enum class Repeat { TODAY, DAILY, DAYS }

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val profileRepo: ProfileRepository,
    private val daily: DailyRepository,
    private val settings: SettingsRepository,
    private val steps: StepsRepository,
    private val suggestions: SuggestionRepository,
    private val extras: com.focusfit.app.data.ExtrasRepository,
    private val achievementRepo: com.focusfit.app.data.AchievementRepository,
    private val library: com.focusfit.app.data.LibraryRepository,
) : ViewModel() {

    /** Emits the current date, re-checked every minute so the list rolls over at midnight. */
    private val today = flow {
        while (true) {
            emit(LocalDate.now())
            delay(60_000)
        }
    }.distinctUntilChanged()

    /** True while steps come from Health Connect (otherwise the steps to-do is ticked by hand). */
    private val stepsLive = MutableStateFlow(false)

    private data class Inputs(val profile: UserProfile, val stepGoal: Int?, val bedTime: LocalTime, val live: Boolean)

    private val inputs = combine(profileRepo.profile, settings.stepGoal, settings.notifications, stepsLive) { p, g, n, live ->
        Inputs(p, g, n.bedTime, live)
    }

    val state: StateFlow<TodayUiState?> = today.flatMapLatest { date ->
        val history = combine(
            daily.history("water", date.minusDays(6), date),
            daily.history("steps", date.minusDays(6), date),
        ) { w, st -> w to st }
        combine(
            inputs,
            daily.customTasks,
            daily.progress(date),
            daily.ratiosSince(date.minusDays(STREAK_LOOKBACK_DAYS)),
            history,
        ) { (profile, stepGoal, bedTime, live), custom, progress, ratios, (waterLog, stepsLog) ->
            val defs = DailyTaskGenerator.tasksFor(profile, date, custom, stepGoal, bedTime)
            val items = defs.map { d ->
                val p = progress[d.id] ?: TaskProgress()
                TodayItem(d, p, d.isDone(p))
            }
            // Use the live ratio for today so the streak reacts immediately.
            val todayRatio = if (items.isEmpty()) 0.0 else items.count { it.done }.toDouble() / items.size
            val allRatios = ratios + (date to todayRatio)

            val dayPlan = WeekPlanner.dayPlan(profile, date)
            val t = HealthCalculator.targets(profile)
            val mode = when (dayPlan.workMode) {
                WorkMode.OFFICE -> tr("Office day", "Dia de escritório")
                WorkMode.REMOTE -> tr("Remote day", "Dia remoto")
                WorkMode.OFF -> tr("Day off", "Dia de folga")
            }
            val kcal = if (dayPlan.isTrainingDay) t.kcalTrainingDay else t.kcalRestDay
            TodayUiState(
                date = date,
                dateLabel = date.format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.getDefault())),
                dayLabel = tr("$mode · ${if (dayPlan.isTrainingDay) "Training day" else "Light day"} · ~$kcal kcal", "$mode · ${if (dayPlan.isTrainingDay) "Dia de treino" else "Dia leve"} · ~$kcal kcal"),
                items = items,
                streak = Streaks.current(allRatios, date, Streaks.SHIELDS_PER_WEEK),
                streakProtected = Streaks.streak(allRatios, date, Streaks.SHIELDS_PER_WEEK).protectedDays
                    .any { !it.isBefore(date.with(DayOfWeek.MONDAY)) },
                weekScore = Streaks.weekScore(allRatios, date),
                stepsLive = live,
                week = (0L..6L).map { i ->
                    val d = date.with(DayOfWeek.MONDAY).plusDays(i)
                    WeekDot(d, if (d.isAfter(date)) null else allRatios[d], d == date)
                },
                waterWeek = (6L downTo 0L).map { waterLog[date.minusDays(it)] ?: 0 },
                stepsWeek = (6L downTo 0L).map { stepsLog[date.minusDays(it)] ?: 0 },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Top smart suggestion right now (re-checked every minute and whenever today's progress changes). */
    val suggestion: StateFlow<Suggestion?> = today.flatMapLatest { date ->
        val ticks = flow { while (true) { emit(Unit); delay(60_000) } }
        combine(ticks, daily.progress(date), suggestions.dismissedToday(date), profileRepo.profile) { _, _, dismissed, profile ->
            suggestions.evaluate(profile).firstOrNull { it.rule !in dismissed }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** True once "Not now" was tapped on the turn-on-reminders card. */
    val notificationPromptDismissed: StateFlow<Boolean> =
        settings.notificationPromptDismissed.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun dismissNotificationPrompt() = viewModelScope.launch { settings.dismissNotificationPrompt() }

    fun dismissSuggestion(s: Suggestion) = viewModelScope.launch { suggestions.dismiss(s.rule) }

    fun addWater() = viewModelScope.launch {
        val date = LocalDate.now()
        val current = daily.progress(date).first()["water"] ?: TaskProgress()
        daily.saveProgress(date, "water", current.copy(value = current.value + DailyTaskGenerator.WATER_STEP_ML))
    }

    init {
        // Weekly step-goal progression, then a Health Connect sync every 2 minutes while Today is open.
        viewModelScope.launch {
            steps.currentGoal(profileRepo.profile.first())
            while (isActive) {
                syncSteps()
                delay(STEPS_SYNC_MS)
            }
        }

        // Keep the day summary in sync for streaks: whenever done/total changes, save it.
        viewModelScope.launch {
            state.filterNotNull()
                .map { Triple(it.date, it.doneCount, it.items.size) }
                .distinctUntilChanged()
                .collect { (date, done, total) -> if (total > 0) daily.saveSummary(date, done, total) }
        }
    }

    /** Called on resume too, so steps update as soon as you open the app. */
    fun syncSteps() = viewModelScope.launch {
        val date = LocalDate.now()
        val count = steps.stepsOn(date)
        stepsLive.value = count != null
        if (count == null) return@launch
        val current = daily.progress(date).first()["steps"] ?: TaskProgress()
        if (current.value != count) daily.saveProgress(date, "steps", current.copy(value = count))
    }

    fun toggle(item: TodayItem) = save(item, item.progress.copy(checked = !item.progress.checked))

    fun changeCounter(item: TodayItem, steps: Int) {
        val k = item.def.kind as? TaskKind.Counter ?: return
        val value = (item.progress.value + steps * k.step).coerceIn(0, k.target * 2)
        save(item, item.progress.copy(value = value))
    }

    fun addCustom(title: String, repeat: Repeat, days: Set<DayOfWeek>) {
        if (title.isBlank()) return
        val date = state.value?.date ?: LocalDate.now()
        viewModelScope.launch {
            when (repeat) {
                Repeat.TODAY -> daily.addCustomTask(title, emptySet(), date)
                Repeat.DAILY -> daily.addCustomTask(title, DayOfWeek.entries.toSet(), null)
                Repeat.DAYS -> daily.addCustomTask(title, days, null)
            }
        }
    }

    private var deletedTask: com.focusfit.app.data.local.CustomTaskEntity? = null

    fun deleteCustom(id: Long) = viewModelScope.launch { deletedTask = daily.deleteCustomTask(id) }

    fun undoDelete() = viewModelScope.launch {
        deletedTask?.let { daily.restoreCustomTask(it) }
        deletedTask = null
    }

    private fun save(item: TodayItem, progress: TaskProgress) {
        val date = state.value?.date ?: return
        viewModelScope.launch {
            daily.saveProgress(date, item.def.id, progress)
            checkAchievements()
        }
    }

    // ── Sport sessions: ticking one can log how long, how hard and how it felt.

    fun logSport(item: TodayItem, minutes: Int, effort: Int, feeling: Int) {
        val date = state.value?.date ?: return
        viewModelScope.launch {
            extras.logSport(date, item.def.title, minutes, effort, feeling)
            daily.saveProgress(date, item.def.id, item.progress.copy(checked = true))
            checkAchievements()
        }
    }

    // ── Meals: quick log with rough protein and kcal.

    val meals: StateFlow<MealsState?> = today.flatMapLatest { date ->
        combine(extras.meals(date), profileRepo.profile) { logged, profile ->
            val t = HealthCalculator.targets(profile)
            val training = WeekPlanner.dayPlan(profile, date).isTrainingDay
            MealsState(
                logged = logged,
                proteinTarget = t.proteinG,
                kcalTarget = if (training) t.kcalTrainingDay else t.kcalRestDay,
                ideas = library.meals.meals.filter { com.focusfit.app.domain.MealFilter.allowed(it, profile.excludedFoods) },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun logMeal(mealId: String?, name: String, proteinG: Int, kcal: Int) {
        if (name.isBlank()) return
        val date = state.value?.date ?: return
        viewModelScope.launch {
            extras.logMeal(date, mealId, name, proteinG, kcal)
            // Enough protein logged → tick the protein to-do.
            val m = meals.value
            val total = (m?.proteinG ?: 0) + proteinG
            if (m != null && total >= m.proteinTarget) {
                val p = daily.progress(date).first()["protein"] ?: TaskProgress()
                if (!p.checked) daily.saveProgress(date, "protein", p.copy(checked = true))
            }
        }
    }

    fun deleteMeal(id: Long) = viewModelScope.launch { extras.deleteMeal(id) }

    // ── 30-day challenge

    val challenge: StateFlow<com.focusfit.app.domain.Challenge?> =
        extras.challenges.map { list -> list.firstOrNull { it.isActive } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun toggleChallenge(c: com.focusfit.app.domain.Challenge) {
        val date = state.value?.date ?: return
        viewModelScope.launch {
            daily.saveProgress(date, c.taskId, TaskProgress(checked = date !in c.doneDays))
            checkAchievements()
        }
    }

    // ── Achievements: checked on resume and after each change; new ones get confetti.

    private val _newAchievements = MutableStateFlow<List<com.focusfit.app.domain.Achievement>>(emptyList())
    val newAchievements: StateFlow<List<com.focusfit.app.domain.Achievement>> = _newAchievements

    fun checkAchievements() = viewModelScope.launch {
        val new = achievementRepo.check()
        if (new.isNotEmpty()) _newAchievements.value = new
    }

    fun achievementsShown() { _newAchievements.value = emptyList() }

    private companion object {
        const val STREAK_LOOKBACK_DAYS = 120L
        const val STEPS_SYNC_MS = 2 * 60_000L
    }
}
