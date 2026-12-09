package com.focusfit.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.media.ExifInterface
import com.focusfit.app.data.local.ChallengeEntity
import com.focusfit.app.data.local.CustomRoutineEntity
import com.focusfit.app.data.local.ExtrasDao
import com.focusfit.app.data.local.GymSetEntity
import com.focusfit.app.data.local.MealLogEntity
import com.focusfit.app.data.local.MeasurementEntity
import com.focusfit.app.data.local.PhotoEntity
import com.focusfit.app.data.local.ShoppingCheckEntity
import com.focusfit.app.data.local.SleepEntity
import com.focusfit.app.data.local.SportLogEntity
import com.focusfit.app.domain.Challenge
import com.focusfit.app.domain.ChallengeType
import com.focusfit.app.domain.GymSet
import com.focusfit.app.domain.Routine
import com.focusfit.app.domain.SleepNight
import com.focusfit.app.domain.SportLog
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

data class LoggedMeal(val id: Long, val name: String, val proteinG: Int, val kcal: Int)
data class Measurement(val date: LocalDate, val hipsCm: Double?, val chestCm: Double?, val armCm: Double?, val thighCm: Double?)
data class ProgressPhoto(val date: LocalDate, val file: File)

/** Sport sessions, meals, measurements, photos, challenges, gym sets, sleep, shopping list and custom routines. */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class ExtrasRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dao: ExtrasDao,
) {
    // ── Sport sessions
    val sportLogs: Flow<List<SportLog>> = dao.observeSportLogs().map { rows ->
        rows.map { SportLog(LocalDate.parse(it.date), it.title, it.minutes, it.effort, it.feeling) }
    }

    suspend fun logSport(date: LocalDate, title: String, minutes: Int, effort: Int, feeling: Int) =
        dao.insertSportLog(SportLogEntity(date = date.toString(), title = title, minutes = minutes, effort = effort.coerceIn(1, 10), feeling = feeling.coerceIn(1, 5), createdAt = System.currentTimeMillis()))

    // ── Meals
    fun meals(date: LocalDate): Flow<List<LoggedMeal>> = dao.observeMeals(date.toString()).map { rows ->
        rows.map { LoggedMeal(it.id, it.name, it.proteinG, it.kcal) }
    }

    suspend fun logMeal(date: LocalDate, mealId: String?, name: String, proteinG: Int, kcal: Int) =
        dao.insertMeal(MealLogEntity(date = date.toString(), mealId = mealId, name = name.trim(), proteinG = proteinG, kcal = kcal, createdAt = System.currentTimeMillis()))

    suspend fun deleteMeal(id: Long) = dao.deleteMeal(id)

    // ── Measurements
    val measurements: Flow<List<Measurement>> = dao.observeMeasurements().map { rows ->
        rows.map { Measurement(LocalDate.parse(it.date), it.hipsCm, it.chestCm, it.armCm, it.thighCm) }
    }

    suspend fun logMeasurement(m: Measurement) =
        dao.upsertMeasurement(MeasurementEntity(m.date.toString(), m.hipsCm, m.chestCm, m.armCm, m.thighCm))

    // ── Photos (private app storage only; never shared unless the user shares them)
    private val photoDir get() = File(context.filesDir, "photos").apply { mkdirs() }

    val photos: Flow<List<ProgressPhoto>> = dao.observePhotos().map { rows ->
        rows.map { ProgressPhoto(LocalDate.parse(it.date), File(photoDir, it.file)) }.filter { it.file.exists() }
    }

    /** Copies the picked image in, scaled down to at most [MAX_PHOTO_PX] and upright. One photo per day. */
    suspend fun addPhoto(date: LocalDate, uri: Uri) = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_PHOTO_PX) sample *= 2
        var bmp = resolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
            ?: error("Not an image")
        val rotation = runCatching {
            resolver.openInputStream(uri)!!.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            }
        }.getOrDefault(0)
        if (rotation != 0) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(rotation.toFloat()) }, true)
        val name = "$date.jpg"
        File(photoDir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        dao.upsertPhoto(PhotoEntity(date.toString(), name))
    }

    suspend fun deletePhoto(date: LocalDate) = withContext(Dispatchers.IO) {
        File(photoDir, "$date.jpg").delete()
        dao.deletePhoto(date.toString())
    }

    // ── Challenges
    val challenges: Flow<List<Challenge>> = dao.observeChallenges().flatMapLatest { rows ->
        if (rows.isEmpty()) return@flatMapLatest flowOf(emptyList())
        combine(rows.map { r -> dao.observeCheckedDates("challenge_${r.id}").map { r to it } }) { pairs ->
            pairs.mapNotNull { (r, dates) ->
                val type = ChallengeType.entries.firstOrNull { it.name == r.type } ?: return@mapNotNull null
                Challenge(r.id, type, LocalDate.parse(r.startDate), r.endedOn?.let(LocalDate::parse), r.completed, dates.map(LocalDate::parse).toSet())
            }
        }
    }

    suspend fun startChallenge(type: ChallengeType, date: LocalDate) {
        if (challenges.first().any { it.isActive }) return
        dao.insertChallenge(ChallengeEntity(type = type.name, startDate = date.toString()))
    }

    suspend fun endChallenge(c: Challenge, date: LocalDate, completed: Boolean) =
        dao.upsertChallenge(ChallengeEntity(c.id, c.type.name, c.start.toString(), date.toString(), completed))

    // ── Gym
    val gymSets: Flow<List<GymSet>> = dao.observeGymSets().map { rows ->
        rows.map { GymSet(it.id, LocalDate.parse(it.date), it.exercise, it.reps, it.kg) }
    }

    suspend fun addGymSet(date: LocalDate, exercise: String, reps: Int, kg: Double) =
        dao.insertGymSet(GymSetEntity(date = date.toString(), exercise = exercise.trim(), reps = reps, kg = kg, createdAt = System.currentTimeMillis()))

    suspend fun deleteGymSet(id: Long) = dao.deleteGymSet(id)

    // ── Sleep
    val sleep: Flow<List<SleepNight>> = dao.observeSleep().map { rows ->
        rows.map { SleepNight(LocalDate.parse(it.date), LocalTime.parse(it.bedTime), LocalTime.parse(it.wakeTime)) }
    }

    suspend fun logSleep(night: SleepNight) =
        dao.upsertSleep(SleepEntity(night.date.toString(), night.bed.toString(), night.wake.toString()))

    // ── Shopping list
    fun shoppingChecks(weekStart: LocalDate): Flow<Set<String>> = dao.observeShoppingChecks(weekStart.toString()).map { it.toSet() }

    suspend fun setShoppingChecked(weekStart: LocalDate, item: String, checked: Boolean) =
        if (checked) dao.checkShoppingItem(ShoppingCheckEntity(weekStart.toString(), item))
        else dao.uncheckShoppingItem(weekStart.toString(), item)

    // ── Custom routines
    val customRoutines: Flow<List<Routine>> = dao.observeCustomRoutines().map { rows -> rows.mapNotNull { decode(it.json) } }

    suspend fun customRoutine(id: String): Routine? = dao.customRoutine(id)?.let { decode(it.json) }

    suspend fun saveCustomRoutine(r: Routine) =
        dao.upsertCustomRoutine(CustomRoutineEntity(r.id, r.name, json.encodeToString(Routine.serializer(), r), System.currentTimeMillis()))

    suspend fun deleteCustomRoutine(id: String) = dao.deleteCustomRoutine(id)

    private fun decode(text: String): Routine? = runCatching { json.decodeFromString(Routine.serializer(), text) }.getOrNull()

    companion object {
        const val MAX_PHOTO_PX = 1600
        const val CUSTOM_PREFIX = "custom_"
        private val json = Json { ignoreUnknownKeys = true }
    }
}
