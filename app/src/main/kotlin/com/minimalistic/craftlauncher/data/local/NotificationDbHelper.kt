package com.minimalistic.craftlauncher.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.minimalistic.craftlauncher.data.model.FilteredNotificationItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 100% offline SQLite store for locally filtered notifications captured by NotificationListenerService.
 */
class NotificationDbHelper private constructor(
    context: Context,
) : SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    private val _notifications = MutableStateFlow<List<FilteredNotificationItem>>(emptyList())
    val notifications: Flow<List<FilteredNotificationItem>> = _notifications.asStateFlow()

    init {
        refreshFlow()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_NAME (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_PKG TEXT NOT NULL,
                $COL_LABEL TEXT NOT NULL,
                $COL_TITLE TEXT NOT NULL,
                $COL_TEXT TEXT NOT NULL,
                $COL_TS INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NAME")
        onCreate(db)
    }

    @Synchronized
    fun insert(item: FilteredNotificationItem) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_PKG, item.packageName)
            put(COL_LABEL, item.appLabel)
            put(COL_TITLE, item.title)
            put(COL_TEXT, item.text)
            put(COL_TS, item.timestampMs)
        }
        db.insert(TABLE_NAME, null, values)
        // Retain at most MAX_ITEMS newest filtered notifications locally
        db.execSQL(
            """
            DELETE FROM $TABLE_NAME
            WHERE $COL_ID NOT IN (
                SELECT $COL_ID FROM $TABLE_NAME ORDER BY $COL_TS DESC LIMIT $MAX_ITEMS
            )
            """.trimIndent(),
        )
        refreshFlow()
    }

    @Synchronized
    fun clearAll() {
        writableDatabase.delete(TABLE_NAME, null, null)
        refreshFlow()
    }

    @Synchronized
    fun deleteById(id: Long) {
        writableDatabase.delete(TABLE_NAME, "$COL_ID = ?", arrayOf(id.toString()))
        refreshFlow()
    }

    @Synchronized
    fun refreshFlow() {
        val result = mutableListOf<FilteredNotificationItem>()
        val db = readableDatabase
        db.query(
            TABLE_NAME,
            arrayOf(COL_ID, COL_PKG, COL_LABEL, COL_TITLE, COL_TEXT, COL_TS),
            null,
            null,
            null,
            null,
            "$COL_TS DESC",
            MAX_ITEMS.toString(),
        ).use { cursor ->
            val idxId = cursor.getColumnIndexOrThrow(COL_ID)
            val idxPkg = cursor.getColumnIndexOrThrow(COL_PKG)
            val idxLabel = cursor.getColumnIndexOrThrow(COL_LABEL)
            val idxTitle = cursor.getColumnIndexOrThrow(COL_TITLE)
            val idxText = cursor.getColumnIndexOrThrow(COL_TEXT)
            val idxTs = cursor.getColumnIndexOrThrow(COL_TS)
            while (cursor.moveToNext()) {
                result.add(
                    FilteredNotificationItem(
                        id = cursor.getLong(idxId),
                        packageName = cursor.getString(idxPkg),
                        appLabel = cursor.getString(idxLabel),
                        title = cursor.getString(idxTitle),
                        text = cursor.getString(idxText),
                        timestampMs = cursor.getLong(idxTs),
                    ),
                )
            }
        }
        _notifications.value = result
    }

    companion object {
        private const val DB_NAME = "craft_filtered_notifications.db"
        private const val DB_VERSION = 1
        private const val TABLE_NAME = "filtered_notifications"
        private const val COL_ID = "id"
        private const val COL_PKG = "package_name"
        private const val COL_LABEL = "app_label"
        private const val COL_TITLE = "title"
        private const val COL_TEXT = "text"
        private const val COL_TS = "timestamp_ms"
        private const val MAX_ITEMS = 200

        @Volatile
        private var instance: NotificationDbHelper? = null

        fun getInstance(context: Context): NotificationDbHelper {
            return instance ?: synchronized(this) {
                instance ?: NotificationDbHelper(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
