package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.QuestionDao
import com.example.data.model.MockExamResult
import com.example.data.model.Question
import com.example.data.model.StudyDay

@Database(
    entities = [Question::class, MockExamResult::class, StudyDay::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun questionDao(): QuestionDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `study_days` (
                        `dateKey` TEXT NOT NULL,
                        `bank` TEXT NOT NULL,
                        `answeredCount` INTEGER NOT NULL,
                        `correctCount` INTEGER NOT NULL,
                        `examCount` INTEGER NOT NULL,
                        PRIMARY KEY(`dateKey`, `bank`)
                    )
                    """.trimIndent()
                )
                database.execSQL(
                    """
                    INSERT OR REPLACE INTO study_days
                        (dateKey, bank, answeredCount, correctCount, examCount)
                    SELECT
                        strftime('%Y-%m-%d', timestamp / 1000, 'unixepoch', 'localtime'),
                        bank,
                        SUM(answeredCount),
                        SUM(correctCount),
                        0
                    FROM questions
                    WHERE answeredCount > 0
                    GROUP BY
                        strftime('%Y-%m-%d', timestamp / 1000, 'unixepoch', 'localtime'),
                        bank
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hoho_quiz_database"
                )
                .addMigrations(MIGRATION_1_2)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
