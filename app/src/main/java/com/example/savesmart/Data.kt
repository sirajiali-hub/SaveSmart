package com.example.savesmart

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val target: Double,
    val deadline: Long,                 // days since 1970, from LocalDate.toEpochDay()
    val reminder: String = "Weekly"     // Daily, Weekly or HELB day
)

@Entity(
    tableName = "deposits",
    foreignKeys = [ForeignKey(
        entity = GoalEntity::class,
        parentColumns = ["id"],
        childColumns = ["goalId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("goalId")]
)
data class DepositEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val goalId: Int,
    val amount: Double,
    val date: Long,                     // days since 1970
    val note: String = "",              // e.g. "HELB upkeep", "Pocket money from home"
    val method: String = "M-PESA"       // M-PESA or cash
)

data class GoalWithSaved(
    @Embedded val goal: GoalEntity,
    val saved: Double
)

// one deposit with its goal's name, for the Savings and Insights tabs
data class DepositRow(
    val id: Int,
    val goalId: Int,
    val goalName: String,
    val amount: Double,
    val date: Long,
    val note: String,
    val method: String
)

// one goal with how much has been saved towards it
data class GoalTotal(
    val id: Int,
    val name: String,
    val target: Double,
    val deadline: Long,
    val saved: Double
)

@Dao
interface SaveSmartDao {
    @Insert
    suspend fun insertGoal(goal: GoalEntity): Long

    @Update
    suspend fun updateGoal(goal: GoalEntity)

    @Insert
    suspend fun insertDeposit(deposit: DepositEntity)

    @Delete
    suspend fun deleteDeposit(deposit: DepositEntity)

    @Query(
        "SELECT goals.*, COALESCE(SUM(deposits.amount), 0) AS saved " +
                "FROM goals LEFT JOIN deposits ON deposits.goalId = goals.id " +
                "GROUP BY goals.id ORDER BY goals.deadline"
    )
    fun goalsWithSaved(): Flow<List<GoalWithSaved>>

    @Query(
        "SELECT goals.*, COALESCE(SUM(deposits.amount), 0) AS saved " +
                "FROM goals LEFT JOIN deposits ON deposits.goalId = goals.id " +
                "WHERE goals.id = :goalId GROUP BY goals.id"
    )
    fun goalWithSaved(goalId: Int): Flow<GoalWithSaved?>

    @Query(
        "SELECT goals.*, COALESCE(SUM(deposits.amount), 0) AS saved " +
                "FROM goals LEFT JOIN deposits ON deposits.goalId = goals.id " +
                "GROUP BY goals.id ORDER BY goals.deadline"
    )
    suspend fun goalsNow(): List<GoalWithSaved>

    @Query("SELECT * FROM deposits WHERE goalId = :goalId ORDER BY date DESC, id DESC")
    fun depositsFor(goalId: Int): Flow<List<DepositEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM deposits WHERE date >= :fromDay")
    fun savedSince(fromDay: Long): Flow<Double>

    @Query("DELETE FROM deposits WHERE goalId = :goalId")
    suspend fun deleteDepositsFor(goalId: Int)

    @Query("DELETE FROM goals WHERE id = :goalId")
    suspend fun deleteGoalById(goalId: Int)
}

// read only queries for the Savings and Insights tabs
@Dao
interface InsightsDao {
    @Query(
        "SELECT d.id AS id, d.goalId AS goalId, g.name AS goalName, d.amount AS amount, " +
                "d.date AS date, d.note AS note, d.method AS method " +
                "FROM deposits d JOIN goals g ON g.id = d.goalId ORDER BY d.date DESC, d.id DESC"
    )
    fun allDeposits(): Flow<List<DepositRow>>

    @Query(
        "SELECT g.id AS id, g.name AS name, g.target AS target, g.deadline AS deadline, " +
                "COALESCE(SUM(d.amount), 0) AS saved " +
                "FROM goals g LEFT JOIN deposits d ON d.goalId = g.id GROUP BY g.id ORDER BY g.deadline"
    )
    fun goalTotals(): Flow<List<GoalTotal>>
}

// version 2 adds the reminder and payment method columns; old test data is cleared once
@Database(entities = [GoalEntity::class, DepositEntity::class], version = 2, exportSchema = false)
abstract class SaveSmartDatabase : RoomDatabase() {
    abstract fun dao(): SaveSmartDao
    abstract fun insightsDao(): InsightsDao

    companion object {
        @Volatile
        private var INSTANCE: SaveSmartDatabase? = null

        fun get(context: Context): SaveSmartDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SaveSmartDatabase::class.java,
                    "savesmart.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
    }
}

// turns a database row into the Goal the screens understand
fun GoalWithSaved.toGoal(): Goal =
    Goal(goal.name, goal.target, saved, LocalDate.ofEpochDay(goal.deadline))