package com.familyboard.tv.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TaskEntity::class, GroceryEntity::class, EventEntity::class, WatchEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FamilyDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun groceryDao(): GroceryDao
    abstract fun eventDao(): EventDao
    abstract fun watchDao(): WatchDao

    companion object {
        fun instance(context: Context): FamilyDatabase =
            Room.databaseBuilder(context, FamilyDatabase::class.java, "family_board.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}