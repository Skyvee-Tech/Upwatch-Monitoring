package com.upwatch.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.upwatch.app.data.local.dao.AlertEventDao
import com.upwatch.app.data.local.dao.CheckResultDao
import com.upwatch.app.data.local.dao.GroupDao
import com.upwatch.app.data.local.dao.IncidentDao
import com.upwatch.app.data.local.dao.MonitorDao
import com.upwatch.app.data.local.entity.AlertEventEntity
import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.local.entity.GroupEntity
import com.upwatch.app.data.local.entity.IncidentEntity
import com.upwatch.app.data.local.entity.MonitorEntity

/** Database Room lokal (PRD §6); versi 3 menambah interval detik dan ikon kustom monitor. */
@Database(
    entities = [
        MonitorEntity::class,
        CheckResultEntity::class,
        IncidentEntity::class,
        GroupEntity::class,
        AlertEventEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun monitorDao(): MonitorDao
    abstract fun checkResultDao(): CheckResultDao
    abstract fun incidentDao(): IncidentDao
    abstract fun groupDao(): GroupDao
    abstract fun alertEventDao(): AlertEventDao

    companion object {
        /** Migrasi 1 → 2: data lama dipertahankan, kolom baru diberi default aman. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `groups` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`iconKey` TEXT NOT NULL, " +
                        "`sortOrder` INTEGER NOT NULL, " +
                        "`isDefault` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `alert_events` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`monitorId` INTEGER, " +
                        "`monitorName` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`message` TEXT NOT NULL, " +
                        "`timestamp` INTEGER NOT NULL, " +
                        "`isRead` INTEGER NOT NULL)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alert_events_timestamp` ON `alert_events` (`timestamp`)")
                db.execSQL("ALTER TABLE monitors ADD COLUMN deviceKind TEXT NOT NULL DEFAULT 'WEBSITE_API'")
                db.execSQL("ALTER TABLE monitors ADD COLUMN groupId INTEGER")
                db.execSQL("ALTER TABLE monitors ADD COLUMN checkSsl INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE monitors ADD COLUMN sslWarnDays INTEGER NOT NULL DEFAULT 14")
                db.execSQL("ALTER TABLE monitors ADD COLUMN sslNotAfter INTEGER")
                db.execSQL("ALTER TABLE monitors ADD COLUMN sslIssuer TEXT")
                db.execSQL("ALTER TABLE monitors ADD COLUMN sslCheckedAt INTEGER")
                db.execSQL("ALTER TABLE monitors ADD COLUMN sslProtocol TEXT")
            }
        }

        /** Migrasi 2 → 3: interval detik diisi dari menit lama, ikon kustom default null. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE monitors ADD COLUMN intervalSeconds INTEGER NOT NULL DEFAULT 900")
                db.execSQL("ALTER TABLE monitors ADD COLUMN customIconPath TEXT")
                db.execSQL("UPDATE monitors SET intervalSeconds = intervalMinutes * 60")
            }
        }
    }
}
