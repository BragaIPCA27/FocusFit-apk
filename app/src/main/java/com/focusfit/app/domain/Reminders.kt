package com.focusfit.app.domain

import com.focusfit.app.domain.model.UserProfile
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class ReminderCategory(private val labelEn: String, private val labelPt: String, private val descEn: String, private val descPt: String) {
    MORNING("Morning plan", "Plano da manhã", "Your day at a glance when you wake up", "O teu dia num relance quando acordas"),
    TRAINING("Training", "Treino", "2 h before (snack) and 30 min before your sport; core/mobility in the evening", "2 h antes (lanche) e 30 min antes do teu desporto; core/mobilidade à noite"),
    WATER("Water", "Água", "Every 2.5 h during the day, with a +250 ml button", "A cada 2,5 h durante o dia, com um botão +250 ml"),
    READING("Reading", "Leitura", "Evening nudge if you haven't read yet", "Lembrete à noite se ainda não leste"),
    BEDTIME("Bedtime", "Hora de dormir", "Wind-down 45 min before bed", "Abrandar 45 min antes de ir para a cama"),
    WEEKLY("Weekly check-ins", "Balanços semanais", "Monday weigh-in and Sunday evening review", "Pesagem à segunda e revisão no domingo à noite"),
    NUDGES("Smart suggestions", "Sugestões inteligentes", "Up to 2 a day, only when useful (e.g. a walk when you're behind on steps)", "Até 2 por dia, só quando são úteis (ex.: uma caminhada quando estás atrasado nos passos)"),
    OFFICE_BREAKS("Office breaks", "Pausas no escritório", "On office days, every hour: stand up for 2 min with a quick stretch", "Nos dias de escritório, a cada hora: levanta-te 2 min com um alongamento rápido");

    // Translated on every read, so a language change shows up without restarting the app.
    val label: String get() = tr(labelEn, labelPt)
    val description: String get() = tr(descEn, descPt)
}

data class NotificationSettings(
    /** Office breaks are off until turned on (hourly reminders are a lot for everyone). */
    val enabled: Set<ReminderCategory> = ReminderCategory.entries.toSet() - ReminderCategory.OFFICE_BREAKS,
    val wakeTime: LocalTime = LocalTime.of(8, 0),
    val bedTime: LocalTime = LocalTime.of(23, 30),
    val quietStart: LocalTime = LocalTime.of(23, 0),
    val quietEnd: LocalTime = LocalTime.of(7, 30),
    /** When core/mobility days get their "today" reminder. */
    val homeWorkoutTime: LocalTime = LocalTime.of(18, 0),
    val readingTime: LocalTime = LocalTime.of(22, 0),
    /** Last water reminder of the day (they run every 2.5 h from wake + 2 h). */
    val lastWaterTime: LocalTime = LocalTime.of(20, 0),
    val weeklyReviewTime: LocalTime = LocalTime.of(19, 0),
) {
    /** True when [t] falls in quiet hours (the window may wrap past midnight). */
    fun isQuiet(t: LocalTime): Boolean =
        if (quietStart <= quietEnd) t >= quietStart && t < quietEnd
        else t >= quietStart || t < quietEnd
}

/**
 * One notification to show at [time]. [taskId] links it to a Today to-do: if that to-do is
 * already done when the reminder fires, the notification is skipped.
 */
data class Reminder(
    val id: Int,
    val time: LocalDateTime,
    val category: ReminderCategory,
    val title: String,
    val text: String,
    val taskId: String? = null,
    /** Routine to open from the notification (core/mobility). */
    val routineId: String? = null,
)

object ReminderPlanner {

    /** Hourly moments to check for a smart suggestion: from 1 h after waking until 21:00, outside quiet hours. */
    fun nudgeTimes(date: LocalDate, settings: NotificationSettings, now: LocalDateTime): List<LocalDateTime> {
        if (ReminderCategory.NUDGES !in settings.enabled) return emptyList()
        val last = LocalTime.of(21, 0)
        return generateSequence(settings.wakeTime.plusHours(1).withMinute(15)) { t -> t.plusHours(1).takeIf { it > t } }
            .takeWhile { it <= last }
            .filter { !settings.isQuiet(it) }
            .map(date::atTime)
            .filter { it.isAfter(now) }
            .toList()
    }

    private const val WATER_INTERVAL_MIN = 150L

    /** All reminders for [date] that are still in the future at [now], respecting settings and quiet hours. */
    fun remindersFor(
        profile: UserProfile,
        date: LocalDate,
        settings: NotificationSettings,
        now: LocalDateTime,
        custom: List<CustomTask> = emptyList(),
    ): List<Reminder> {
        val tasks = DailyTaskGenerator.tasksFor(profile, date, custom)
        val dayPlan = WeekPlanner.dayPlan(profile, date)
        val all = mutableListOf<Reminder>()
        fun add(slot: Int, time: LocalTime, cat: ReminderCategory, title: String, text: String, taskId: String? = null, routineId: String? = null) {
            all += Reminder(cat.ordinal * 100 + slot, date.atTime(time), cat, title, text, taskId, routineId)
        }

        // Morning
        val sessions = dayPlan.sessions.filter { it.type != SessionType.REST }
        val summary = if (sessions.isEmpty()) tr("Rest day", "Dia de descanso") else sessions.joinToString(" + ") { s ->
            s.title + (s.time?.let { tr(" at $it", " às $it") } ?: "")
        }
        add(0, settings.wakeTime, ReminderCategory.MORNING, tr("Good morning ☀️", "Bom dia ☀️"), tr("$summary · ${tasks.size} to-dos today", "$summary · ${tasks.size} tarefas hoje"))

        // Training
        var slot = 0
        sessions.forEach { s ->
            val task = s.taskId
            when {
                s.type == SessionType.SPORT && s.time != null -> {
                    add(slot++, s.time.minusHours(2), ReminderCategory.TRAINING, tr("${s.emoji} ${s.title} at ${s.time}", "${s.emoji} ${s.title} às ${s.time}"),
                        tr("Have a carb + protein snack now (e.g. banana + yogurt).", "Come agora um lanche com hidratos e proteína (ex.: banana + iogurte)."), task)
                    add(slot++, s.time.minusMinutes(30), ReminderCategory.TRAINING, tr("${s.emoji} ${s.title} in 30 min", "${s.emoji} ${s.title} daqui a 30 min"),
                        tr("Do the 5-min warm-up, then go. Tap to start it.", "Faz o aquecimento de 5 min e vai. Toca para começar."), task, WeekPlanner.WARMUP)
                }
                s.routineId != null -> add(slot++, settings.homeWorkoutTime, ReminderCategory.TRAINING, tr("${s.emoji} ${s.title} today", "${s.emoji} ${s.title} hoje"),
                    tr("${s.durationMin} min. Tap to start the guided session.", "${s.durationMin} min. Toca para começar a sessão guiada."), task, s.routineId)
            }
        }

        // Water
        var t = settings.wakeTime.plusHours(2)
        slot = 0
        while (t <= settings.lastWaterTime && slot < 8) {
            add(slot++, t, ReminderCategory.WATER, tr("💧 Water break", "💧 Pausa para água"), tr("Have a glass of water.", "Bebe um copo de água."), "water")
            t = t.plusMinutes(WATER_INTERVAL_MIN)
        }

        add(0, settings.readingTime, ReminderCategory.READING, tr("📖 Reading time", "📖 Hora de ler"), tr("10 pages before bed?", "10 páginas antes de dormir?"), "reading")
        add(0, settings.bedTime.minusMinutes(45), ReminderCategory.BEDTIME, tr("😴 Wind down", "😴 Abrandar"),
            tr("Screens off soon. Bed by ${settings.bedTime}.", "Ecrãs desligados em breve. Cama às ${settings.bedTime}."), "sleep")
        if (date.dayOfWeek == DayOfWeek.MONDAY) {
            add(1, settings.wakeTime.plusMinutes(15), ReminderCategory.WEEKLY, tr("⚖️ Weigh-in day", "⚖️ Dia de pesagem"),
                tr("Weigh yourself before breakfast and log it in Progress.", "Pesa-te antes do pequeno-almoço e regista em Progresso."))
        }
        if (date.dayOfWeek == DayOfWeek.SUNDAY) {
            add(0, settings.weeklyReviewTime, ReminderCategory.WEEKLY, tr("📋 Weekly review", "📋 Revisão semanal"), tr("How did this week go? Plan the next one.", "Como correu esta semana? Planeia a próxima."))
        }

        if (profile.workModeOn(date.dayOfWeek) == com.focusfit.app.domain.model.WorkMode.OFFICE) {
            OfficeBreaks.TIMES.forEachIndexed { i, time ->
                add(i, time, ReminderCategory.OFFICE_BREAKS, tr("🧍 Stand up for 2 min", "🧍 Levanta-te 2 min"), OfficeBreaks.stretch(i))
            }
        }

        return all
            .filter { it.category in settings.enabled }
            .filter { !settings.isQuiet(it.time.toLocalTime()) }
            .filter { it.time.isAfter(now) }
            .sortedBy { it.time }
    }
}
