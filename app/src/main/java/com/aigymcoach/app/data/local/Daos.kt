package com.aigymcoach.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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

    @Query("SELECT * FROM workout_plans WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WorkoutPlanEntity?

    @Query("SELECT * FROM workout_plans WHERE dateIso = :dateIso AND isCompleted = 0 LIMIT 1")
    suspend fun getByDate(dateIso: String): WorkoutPlanEntity?

    @Query("SELECT * FROM workout_plans WHERE dateIso > :dateIso AND isCompleted = 0 ORDER BY dateIso ASC LIMIT 1")
    suspend fun getNextUpcoming(dateIso: String): WorkoutPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(plan: WorkoutPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(plans: List<WorkoutPlanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: WorkoutLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRank(rank: RankProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertState(state: AthleteStateEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRankIfAbsent(rank: RankProgressEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLog(log: WorkoutLogEntity): Long

    @Query("DELETE FROM workout_plans WHERE isCompleted = 0")
    suspend fun deleteIncomplete()

    @Query("SELECT id FROM workout_logs WHERE planId = :planId OR id = :logId LIMIT 1")
    suspend fun findDuplicateLog(planId: String, logId: String): String?

    @Query("UPDATE workout_plans SET isCompleted = 1 WHERE id = :planId AND isCompleted = 0")
    suspend fun markCompleted(planId: String): Int

    @Query("SELECT * FROM rank_progress WHERE id = 1 LIMIT 1")
    suspend fun getRank(): RankProgressEntity?

    @Query("UPDATE rank_progress SET totalXp = totalXp + :xp, completedWorkouts = completedWorkouts + 1, currentStreak = currentStreak + 1, lastAwardReason = :reason WHERE id = 1")
    suspend fun incrementWorkoutRank(xp: Int, reason: String): Int

    @Query("UPDATE workout_logs SET coachFeedback = :coachFeedback, xpAwarded = xpAwarded + :xpBonus, syncedWithLlm = 1 WHERE id = :logId AND syncedWithLlm = 0 AND coachFeedback = :expectedCoachFeedback AND xpAwarded = :expectedXpAwarded")
    suspend fun applyLlmLogUpdate(
        logId: String,
        expectedCoachFeedback: String,
        expectedXpAwarded: Int,
        coachFeedback: String,
        xpBonus: Int,
    ): Int

    @Query("UPDATE rank_progress SET totalXp = totalXp + :xp, strengthGainBonusXp = strengthGainBonusXp + :xp, lastAwardReason = :reason WHERE id = 1")
    suspend fun incrementStrengthBonus(xp: Int, reason: String): Int

    @Transaction
    suspend fun replaceIncomplete(plans: List<WorkoutPlanEntity>) {
        deleteIncomplete()
        upsertAll(plans)
    }

    @Transaction
    suspend fun completeWorkout(
        plan: WorkoutPlanEntity,
        log: WorkoutLogEntity,
        xp: Int,
        reason: String,
    ) {
        val storedPlan = getById(plan.id) ?: error("План тренировки не найден")
        if (storedPlan.isCompleted) error("Тренировка уже завершена")
        if (findDuplicateLog(plan.id, log.id) != null) error("Лог тренировки уже существует")
        if (markCompleted(plan.id) != 1) error("Тренировка уже завершена")
        upsert(plan.copy(isCompleted = true))
        insertLog(log)

        val rank = getRank()
        val currentStreak = rank?.currentStreak ?: 0
        if (rank == null) {
            insertRankIfAbsent(
                RankProgressEntity(
                    id = 1,
                    totalXp = 0,
                    completedWorkouts = 0,
                    currentStreak = 0,
                    photoCheckInsCount = 0,
                    strengthGainBonusXp = 0,
                    lastAwardReason = "",
                ),
            )
        }
        val streakBonus = (currentStreak + 1).coerceAtMost(5) * 10
        if (incrementWorkoutRank(xp + streakBonus, reason) != 1) {
            error("Не удалось начислить опыт")
        }
    }

    @Transaction
    suspend fun applyWorkoutLlmAdaptation(
        logId: String,
        expectedCoachFeedback: String,
        expectedXpAwarded: Int,
        coachFeedback: String,
        xpBonus: Int,
        state: AthleteStateEntity,
        adjustedPlan: WorkoutPlanEntity?,
        rankReason: String,
    ) {
        val updatedLogs = applyLlmLogUpdate(
            logId = logId,
            expectedCoachFeedback = expectedCoachFeedback,
            expectedXpAwarded = expectedXpAwarded,
            coachFeedback = coachFeedback,
            xpBonus = xpBonus,
        )
        if (updatedLogs != 1) error("Лог тренировки изменён или уже синхронизирован")

        if (xpBonus > 0) {
            if (getRank() == null) {
                insertRankIfAbsent(
                    RankProgressEntity(
                        id = 1,
                        totalXp = 0,
                        completedWorkouts = 0,
                        currentStreak = 0,
                        photoCheckInsCount = 0,
                        strengthGainBonusXp = 0,
                        lastAwardReason = "",
                    ),
                )
            }
            if (incrementStrengthBonus(xpBonus, rankReason) != 1) {
                error("Не удалось начислить бонусный опыт")
            }
        }
        upsertState(state)
        if (adjustedPlan != null) upsert(adjustedPlan)
    }
}

@Dao
interface WorkoutLogDao {
    @Query("SELECT * FROM workout_logs ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<WorkoutLogEntity>>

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
