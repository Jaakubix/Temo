package com.movieshelf.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Lokalna baza SQLite — działa w pełni offline */
@Database(
    entities = [MovieEntity::class],
    version = 2,
    exportSchema = false
)
abstract class MovieDatabase : RoomDatabase() {
    abstract fun movieDao(): MovieDao

    companion object {
        @Volatile
        private var instance: MovieDatabase? = null

        /** Wersja 2: dochodzi kolumna ownerId. Stare filmy zostają i trafiają do gościa */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE movies ADD COLUMN ownerId TEXT NOT NULL DEFAULT '$GUEST_ID'")
            }
        }

        /** Zwraca zawsze tę samą bazę (singleton), tworzy ją przy pierwszym wywołaniu */
        fun getInstance(context: Context): MovieDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MovieDatabase::class.java,
                    "movieshelf.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    // Uwaga: po zmianie wersji bazy bez migracji stare dane zostaną usunięte
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
        }
    }
}
