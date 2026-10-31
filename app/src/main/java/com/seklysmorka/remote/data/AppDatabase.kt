package com.seklysmorka.remote.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.seklysmorka.remote.data.dao.CommandConfigDao
import com.seklysmorka.remote.data.dao.CommandLogDao
import com.seklysmorka.remote.data.dao.ContactDao
import com.seklysmorka.remote.data.dao.LocationTrackDao
import com.seklysmorka.remote.data.entities.*

class Converters {
    @TypeConverter
    fun fromCommandType(value: CommandType): String = value.name

    @TypeConverter
    fun toCommandType(value: String): CommandType =
        runCatching { CommandType.valueOf(value) }.getOrDefault(CommandType.HELP)
}

@Database(
    entities = [AuthorizedContact::class, CommandConfig::class, CommandLog::class, LocationTrackPoint::class],
    version = 4,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun contactDao(): ContactDao
    abstract fun commandConfigDao(): CommandConfigDao
    abstract fun commandLogDao(): CommandLogDao
    abstract fun locationTrackDao(): LocationTrackDao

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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "DELETE FROM authorized_contacts WHERE id NOT IN " +
                        "(SELECT MIN(id) FROM authorized_contacts GROUP BY phoneNumber)"
                )
                db.execSQL(
                    "DELETE FROM command_configs WHERE id NOT IN " +
                        "(SELECT MIN(id) FROM command_configs GROUP BY commandType)"
                )
                db.execSQL(
                    "DELETE FROM command_configs WHERE id NOT IN " +
                        "(SELECT MIN(id) FROM command_configs GROUP BY triggerPhrase)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_authorized_contacts_phoneNumber " +
                        "ON authorized_contacts(phoneNumber)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_command_configs_commandType " +
                        "ON command_configs(commandType)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_command_configs_triggerPhrase " +
                        "ON command_configs(triggerPhrase)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_command_log_timestamp ON command_log(timestamp)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_command_log_sender ON command_log(sender)"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS location_track_points (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "timestamp INTEGER NOT NULL, " +
                        "latitude REAL NOT NULL, " +
                        "longitude REAL NOT NULL, " +
                        "accuracy REAL NOT NULL, " +
                        "altitude REAL, " +
                        "speed REAL, " +
                        "batteryPercent INTEGER, " +
                        "provider TEXT)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_location_track_points_timestamp " +
                        "ON location_track_points(timestamp)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(LOCK) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "seklysmorka.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build().also { INSTANCE = it }
            }
        }
    }
}
