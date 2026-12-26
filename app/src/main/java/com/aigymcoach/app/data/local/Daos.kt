package com.aigymcoach.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observe(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun get(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserProfileEntity)
}

@Dao
interface AthleteStateDao {
    @Query("SELECT * FROM athlete_state WHERE id = 1")
    fun observe(): Flow<AthleteStateEntity?>

    @Query("SELECT * FROM athlete_state WHERE id = 1")
    suspend fun get(): AthleteStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AthleteStateEntity)
}

@Dao
interface RankProgressDao {
    @Query("SELECT * FROM rank_progress WHERE id = 1")
    fun observe(): Flow<RankProgressEntity?>

    @Query("SELECT * FROM rank_progress WHERE id = 1")
    suspend fun get(): RankProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RankProgressEntity)
}

@Dao
interface WorkoutPlanDao {
    @Query("SELECT * FROM workout_plans ORDER BY dateIso ASC")
    fun observeAll(): Flow<List<WorkoutPlanEntity>>

    @Query("SELECT * FROM workout_plans ORDER BY dateIso ASC")
    suspend fun getAll(): List<WorkoutPlanEntity>

    @Query("SELECT * FROM workout_plans WHERE dateIso = :dateIso LIMIT 1")
    fun observeByDate(dateIso: String): Flow<WorkoutPlanEntity?>

    @Query("SELECT * FROM workout_plans WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getByDate(dateIso: String): WorkoutPlanEntity?

    @Query("SELECT * FROM workout_plans WHERE dateIso > :dateIso AND isCompleted = 0 ORDER BY dateIso ASC LIMIT 1")
    suspend fun getNextUpcoming(dateIso: String): WorkoutPlanEntity?

    @Query("SELECT * FROM workout_plans WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WorkoutPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(plan: WorkoutPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(plans: List<WorkoutPlanEntity>)

    @Query("DELETE FROM workout_plans WHERE isCompleted = 0")
    suspend fun deleteIncomplete()
}

@Dao
interface WorkoutLogDao {
    @Query("SELECT * FROM workout_logs ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<WorkoutLogEntity>>

    @Query("SELECT * FROM workout_logs ORDER BY createdAtMillis DESC")
    suspend fun getAll(): List<WorkoutLogEntity>

    @Query("SELECT * FROM workout_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WorkoutLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: WorkoutLogEntity)
}

@Dao
interface PhotoCheckInDao {
    @Query("SELECT * FROM photo_checkins ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<PhotoCheckInEntity>>

    @Query("SELECT * FROM photo_checkins WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PhotoCheckInEntity?

    @Query("SELECT * FROM photo_checkins ORDER BY createdAtMillis DESC LIMIT 1")
    suspend fun getLatest(): PhotoCheckInEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PhotoCheckInEntity)

    @Query("DELETE FROM photo_checkins WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ExerciseCacheDao {
    @Query("SELECT * FROM exercise_cache ORDER BY name ASC")
    fun observeAll(): Flow<List<ExerciseCacheEntity>>

    @Query("SELECT * FROM exercise_cache ORDER BY name ASC")
    suspend fun getAll(): List<ExerciseCacheEntity>

    @Query("SELECT * FROM exercise_cache WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ExerciseCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ExerciseCacheEntity>)
}

@Dao
interface PendingSyncDao {
    @Query("SELECT * FROM pending_sync ORDER BY createdAtMillis ASC")
    fun observeAll(): Flow<List<PendingSyncEntity>>

    @Query("SELECT * FROM pending_sync ORDER BY createdAtMillis ASC")
    suspend fun getAll(): List<PendingSyncEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PendingSyncEntity)

    @Query("DELETE FROM pending_sync WHERE id = :id")
    suspend fun deleteById(id: String)
}
