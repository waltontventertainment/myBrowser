package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [DownloadTaskEntity::class, BookmarkEntity::class, HistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CineDriveDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var INSTANCE: CineDriveDatabase? = null

        fun getInstance(context: Context): CineDriveDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): CineDriveDatabase {
            return Room.databaseBuilder(
                context,
                CineDriveDatabase::class.java,
                "cinedrive_tv.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaultQuickDials(getInstance(context).bookmarkDao())
                        }
                    }
                })
                .build()
        }

        private suspend fun seedDefaultQuickDials(dao: BookmarkDao) {
            if (dao.count() > 0) return
            dao.insertAll(
                listOf(
                    BookmarkEntity(
                        title = "Google",
                        url = "https://www.google.com",
                        category = "Search",
                        isQuickDial = true,
                        accentHex = 0xFF4285F4
                    ),
                    BookmarkEntity(
                        title = "YouTube",
                        url = "https://www.youtube.com",
                        category = "Video",
                        isQuickDial = true,
                        accentHex = 0xFFEF4444
                    ),
                    BookmarkEntity(
                        title = "Internet Archive",
                        url = "https://archive.org",
                        category = "Media",
                        isQuickDial = true,
                        accentHex = 0xFFF5A623
                    ),
                    BookmarkEntity(
                        title = "GitHub Releases",
                        url = "https://github.com",
                        category = "Apps",
                        isQuickDial = true,
                        accentHex = 0xFF38BDF8
                    ),
                    BookmarkEntity(
                        title = "Wikipedia",
                        url = "https://www.wikipedia.org",
                        category = "Knowledge",
                        isQuickDial = true,
                        accentHex = 0xFF94A3B8
                    ),
                    BookmarkEntity(
                        title = "DuckDuckGo",
                        url = "https://duckduckgo.com",
                        category = "Search",
                        isQuickDial = true,
                        accentHex = 0xFFF97316
                    ),
                    BookmarkEntity(
                        title = "Vimeo",
                        url = "https://vimeo.com",
                        category = "Video",
                        isQuickDial = true,
                        accentHex = 0xFF22D3EE
                    ),
                    BookmarkEntity(
                        title = "F-Droid",
                        url = "https://f-droid.org",
                        category = "Apps",
                        isQuickDial = true,
                        accentHex = 0xFF22C55E
                    )
                )
            )
        }
    }
}
