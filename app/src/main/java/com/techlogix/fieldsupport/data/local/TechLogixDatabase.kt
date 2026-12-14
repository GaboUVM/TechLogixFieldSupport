package com.techlogix.fieldsupport.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ServiceOrderEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TechLogixDatabase : RoomDatabase() {

    abstract fun serviceOrderDao(): ServiceOrderDao

    companion object {
        const val DATABASE_NAME = "techlogix_field_support.db"

        @Volatile
        private var INSTANCE: TechLogixDatabase? = null

        fun getInstance(context: Context): TechLogixDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TechLogixDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
