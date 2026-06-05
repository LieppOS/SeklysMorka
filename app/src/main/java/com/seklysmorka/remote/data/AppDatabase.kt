package com.seklysmorka.remote.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.seklysmorka.remote.data.dao.CommandConfigDao
import com.seklysmorka.remote.data.dao.CommandLogDao
import com.seklysmorka.remote.data.dao.ContactDao
import com.seklysmorka.remote.data.entities.*

class Converters {
    @TypeConverter
    fun fromCommandType(value: CommandType): String = value.name

    @TypeConverter
    fun toCommandType(value: String): CommandType = CommandType.valueOf(value)
}

@Database(
    entities = [AuthorizedContact::class, CommandConfig::class, CommandLog::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun contactDao(): ContactDao
    abstract fun commandConfigDao(): CommandConfigDao
    abstract fun commandLogDao(): CommandLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        private val LOCK = Any()

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE authorized_contacts ADD COLUMN enabled INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(LOCK) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "seklysmorka.db"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
        }
    }
}
