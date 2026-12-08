package com.aegis.applock.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Stores strictly local lock configuration groups (e.g., Banking, Social, Work).
 * Zero usage timestamps, analytics, or sensitive user credentials are ever stored in Room.
 */
@Entity(tableName = "lock_profiles")
data class LockProfileEntity(
    @PrimaryKey val profileId: String,
    val displayName: String,
    val isActive: Boolean
)

@Dao
interface LockProfileDao {
    @Query("SELECT * FROM lock_profiles ORDER BY displayName ASC")
    fun observeAll(): Flow<List<LockProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: LockProfileEntity)
}

@Database(
    entities = [LockProfileEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppLockDatabase : RoomDatabase() {
    abstract fun lockProfileDao(): LockProfileDao

    companion object {
        fun create(context: Context): AppLockDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppLockDatabase::class.java,
                "aegis_local_config.db"
            ).build()
        }
    }
}
