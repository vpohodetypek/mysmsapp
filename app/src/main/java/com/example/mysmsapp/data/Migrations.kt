package com.example.mysmsapp.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migrations {
    // Start at version 1; add future migrations here as you evolve the schema
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Example placeholder; update when schema changes in future versions
            // database.execSQL("ALTER TABLE messages ADD COLUMN example INTEGER NOT NULL DEFAULT 0")
        }
    }

    val ALL: Array<Migration> = arrayOf(
        // Keep empty for now since DB version is 1; future: MIGRATION_1_2, ...
    )
}


