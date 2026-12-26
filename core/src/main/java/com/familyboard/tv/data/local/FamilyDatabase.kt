package com.familyboard.tv.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TaskEntity::class, GroceryEntity::class, EventEntity::class, WatchEntity::class],
    version = 2,
    exportSchema = false
)
abstract class FamilyDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun groceryDao(): GroceryDao
    abstract fun eventDao(): EventDao
    abstract fun watchDao(): WatchDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE TaskEntity ADD COLUMN dueDate TEXT")
            }
        }

        fun instance(context: Context): FamilyDatabase =
            Room.databaseBuilder(context, FamilyDatabase::class.java, "family_board.db")
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration()
                .build()
    }
}
