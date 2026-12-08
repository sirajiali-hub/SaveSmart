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
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val target: Double,
    val deadline: Long          // days since 1970, from LocalDate.toEpochDay()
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
    val date: Long,             // days since 1970
    val note: String = ""       // e.g. "HELB", "pocket money"
)

data class GoalWithSaved(
    @Embedded val goal: GoalEntity,
    val saved: Double
)

@Dao
interface SaveSmartDao {
    @Insert
    suspend fun insertGoal(goal: GoalEntity): Long

    @Insert
    suspend fun insertDeposit(deposit: DepositEntity)

    @Delete
    suspend fun deleteGoal(goal: GoalEntity)

    @Query(
        "SELECT goals.*, COALESCE(SUM(deposits.amount), 0) AS saved " +
                "FROM goals LEFT JOIN deposits ON deposits.goalId = goals.id " +
                "GROUP BY goals.id ORDER BY goals.deadline"
    )
    fun goalsWithSaved(): Flow<List<GoalWithSaved>>

    @Query("SELECT * FROM deposits WHERE goalId = :goalId ORDER BY date DESC, id DESC")
    fun depositsFor(goalId: Int): Flow<List<DepositEntity>>

    @Query("SELECT COUNT(*) FROM goals")
    suspend fun goalCount(): Int
}

@Database(entities = [GoalEntity::class, DepositEntity::class], version = 1, exportSchema = false)
abstract class SaveSmartDatabase : RoomDatabase() {
    abstract fun dao(): SaveSmartDao

    companion object {
        @Volatile
        private var INSTANCE: SaveSmartDatabase? = null

        fun get(context: Context): SaveSmartDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SaveSmartDatabase::class.java,
                    "savesmart.db"
                ).build().also { INSTANCE = it }
            }
    }
}

// turns a database row into the Goal your screen already understands
fun GoalWithSaved.toGoal(): Goal =
    Goal(goal.name, goal.target, saved, LocalDate.ofEpochDay(goal.deadline))

