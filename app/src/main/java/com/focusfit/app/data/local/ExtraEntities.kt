package com.focusfit.app.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** A sport session the user played (padel, BJJ…): how long, how hard (1–10) and how it felt (1–5). */
@Entity(tableName = "sport_log")
@Serializable
data class SportLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val title: String,
    val minutes: Int,
    val effort: Int,
    val feeling: Int,
    val createdAt: Long,
)

/** A meal eaten today, from the meal ideas or typed in. Protein and kcal are rough estimates. */
@Entity(tableName = "meal_log")
@Serializable
data class MealLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val mealId: String?,
    val name: String,
    val proteinG: Int,
    val kcal: Int,
    val createdAt: Long,
)

/** Body measurements on one day (waist lives with the weigh-ins). */
@Entity(tableName = "measurement")
@Serializable
data class MeasurementEntity(
    @PrimaryKey val date: String,
    val hipsCm: Double?,
    val chestCm: Double?,
    val armCm: Double?,
    val thighCm: Double?,
)

/** A progress photo, kept only in the app's private storage (files/photos/[file]). */
@Entity(tableName = "progress_photo")
@Serializable
data class PhotoEntity(
    @PrimaryKey val date: String,
    val file: String,
)

/** An achievement and the day it was earned. */
@Entity(tableName = "achievement")
@Serializable
data class AchievementEntity(
    @PrimaryKey val id: String,
    val unlockedOn: String,
)

/** A 30-day challenge. Days done are task_log rows with taskId "challenge_<id>". */
@Entity(tableName = "challenge")
@Serializable
data class ChallengeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val startDate: String,
    /** Set when it ended (finished or given up). */
    val endedOn: String? = null,
    val completed: Boolean = false,
)

/** One gym set. */
@Entity(tableName = "gym_set")
@Serializable
data class GymSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val exercise: String,
    val reps: Int,
    val kg: Double,
    val createdAt: Long,
)

/** One night of sleep; [date] is the night's evening (the day you went to bed). */
@Entity(tableName = "sleep")
@Serializable
data class SleepEntity(
    @PrimaryKey val date: String,
    val bedTime: String,
    val wakeTime: String,
)

/** A ticked item on the shopping list of the week starting [weekStart]. */
@Entity(tableName = "shopping_check", primaryKeys = ["weekStart", "item"])
@Serializable
data class ShoppingCheckEntity(
    val weekStart: String,
    val item: String,
)

/** A home routine the user built; [json] is the serialized Routine. */
@Entity(tableName = "custom_routine")
@Serializable
data class CustomRoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val json: String,
    val createdAt: Long,
)

@Dao
interface ExtrasDao {
    // Sport
    @Query("SELECT * FROM sport_log ORDER BY date, createdAt") fun observeSportLogs(): Flow<List<SportLogEntity>>
    @Insert suspend fun insertSportLog(row: SportLogEntity)

    // Meals
    @Query("SELECT * FROM meal_log WHERE date = :date ORDER BY createdAt") fun observeMeals(date: String): Flow<List<MealLogEntity>>
    @Insert suspend fun insertMeal(row: MealLogEntity)
    @Query("DELETE FROM meal_log WHERE id = :id") suspend fun deleteMeal(id: Long)

    // Measurements
    @Query("SELECT * FROM measurement ORDER BY date") fun observeMeasurements(): Flow<List<MeasurementEntity>>
    @Upsert suspend fun upsertMeasurement(row: MeasurementEntity)

    // Photos
    @Query("SELECT * FROM progress_photo ORDER BY date") fun observePhotos(): Flow<List<PhotoEntity>>
    @Upsert suspend fun upsertPhoto(row: PhotoEntity)
    @Query("DELETE FROM progress_photo WHERE date = :date") suspend fun deletePhoto(date: String)

    // Achievements
    @Query("SELECT * FROM achievement") fun observeAchievements(): Flow<List<AchievementEntity>>
    @Query("SELECT * FROM achievement") suspend fun achievements(): List<AchievementEntity>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAchievement(row: AchievementEntity)

    // Challenges
    @Query("SELECT * FROM challenge ORDER BY startDate") fun observeChallenges(): Flow<List<ChallengeEntity>>
    @Insert suspend fun insertChallenge(row: ChallengeEntity): Long
    @Upsert suspend fun upsertChallenge(row: ChallengeEntity)
    @Query("SELECT date FROM task_log WHERE taskId = :taskId AND checked = 1") fun observeCheckedDates(taskId: String): Flow<List<String>>

    // Gym
    @Query("SELECT * FROM gym_set ORDER BY date, createdAt") fun observeGymSets(): Flow<List<GymSetEntity>>
    @Insert suspend fun insertGymSet(row: GymSetEntity)
    @Query("DELETE FROM gym_set WHERE id = :id") suspend fun deleteGymSet(id: Long)

    // Sleep
    @Query("SELECT * FROM sleep ORDER BY date") fun observeSleep(): Flow<List<SleepEntity>>
    @Upsert suspend fun upsertSleep(row: SleepEntity)

    // Shopping list
    @Query("SELECT item FROM shopping_check WHERE weekStart = :weekStart") fun observeShoppingChecks(weekStart: String): Flow<List<String>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun checkShoppingItem(row: ShoppingCheckEntity)
    @Query("DELETE FROM shopping_check WHERE weekStart = :weekStart AND item = :item") suspend fun uncheckShoppingItem(weekStart: String, item: String)

    // Custom routines
    @Query("SELECT * FROM custom_routine ORDER BY createdAt") fun observeCustomRoutines(): Flow<List<CustomRoutineEntity>>
    @Query("SELECT * FROM custom_routine WHERE id = :id") suspend fun customRoutine(id: String): CustomRoutineEntity?
    @Upsert suspend fun upsertCustomRoutine(row: CustomRoutineEntity)
    @Query("DELETE FROM custom_routine WHERE id = :id") suspend fun deleteCustomRoutine(id: String)

    // Achievement stats
    @Query("SELECT COALESCE(SUM(value), 0) FROM task_log WHERE taskId = 'water'") suspend fun totalWaterMl(): Int

    // Backup
    @Query("SELECT * FROM sport_log") suspend fun allSportLogs(): List<SportLogEntity>
    @Query("SELECT * FROM meal_log") suspend fun allMeals(): List<MealLogEntity>
    @Query("SELECT * FROM measurement") suspend fun allMeasurements(): List<MeasurementEntity>
    @Query("SELECT * FROM progress_photo") suspend fun allPhotos(): List<PhotoEntity>
    @Query("SELECT * FROM challenge") suspend fun allChallenges(): List<ChallengeEntity>
    @Query("SELECT * FROM gym_set") suspend fun allGymSets(): List<GymSetEntity>
    @Query("SELECT * FROM sleep") suspend fun allSleep(): List<SleepEntity>
    @Query("SELECT * FROM shopping_check") suspend fun allShoppingChecks(): List<ShoppingCheckEntity>
    @Query("SELECT * FROM custom_routine") suspend fun allCustomRoutines(): List<CustomRoutineEntity>

    @Query("DELETE FROM sport_log") suspend fun clearSportLogs()
    @Query("DELETE FROM meal_log") suspend fun clearMeals()
    @Query("DELETE FROM measurement") suspend fun clearMeasurements()
    @Query("DELETE FROM progress_photo") suspend fun clearPhotos()
    @Query("DELETE FROM achievement") suspend fun clearAchievements()
    @Query("DELETE FROM challenge") suspend fun clearChallenges()
    @Query("DELETE FROM gym_set") suspend fun clearGymSets()
    @Query("DELETE FROM sleep") suspend fun clearSleep()
    @Query("DELETE FROM shopping_check") suspend fun clearShoppingChecks()
    @Query("DELETE FROM custom_routine") suspend fun clearCustomRoutines()

    @Insert suspend fun insertSportLogs(rows: List<SportLogEntity>)
    @Insert suspend fun insertMeals(rows: List<MealLogEntity>)
    @Insert suspend fun insertMeasurements(rows: List<MeasurementEntity>)
    @Insert suspend fun insertPhotos(rows: List<PhotoEntity>)
    @Insert suspend fun insertAchievements(rows: List<AchievementEntity>)
    @Insert suspend fun insertChallenges(rows: List<ChallengeEntity>)
    @Insert suspend fun insertGymSets(rows: List<GymSetEntity>)
    @Insert suspend fun insertSleep(rows: List<SleepEntity>)
    @Insert suspend fun insertShoppingChecks(rows: List<ShoppingCheckEntity>)
    @Insert suspend fun insertCustomRoutines(rows: List<CustomRoutineEntity>)
}
