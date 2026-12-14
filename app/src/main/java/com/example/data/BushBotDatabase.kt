package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [AppProjectEntity::class], version = 1, exportSchema = false)
abstract class BushBotDatabase : RoomDatabase() {
  abstract fun projectDao(): AppProjectDao

  companion object {
    @Volatile
    private var INSTANCE: BushBotDatabase? = null

    fun getInstance(context: Context): BushBotDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          BushBotDatabase::class.java,
          "bushbot_tech_projects.db"
        ).build().also { INSTANCE = it }
      }
    }
  }
}
