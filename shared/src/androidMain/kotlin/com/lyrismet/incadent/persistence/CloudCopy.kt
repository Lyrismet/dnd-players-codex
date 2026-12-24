package com.lyrismet.incadent.persistence

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.io.File

private const val CROP_SOURCE_COLUMN = "photo_source"

// the places of the name and the type in a row of table_info
private const val COLUMN_NAME = 1
private const val COLUMN_TYPE = 2

/** copies the closed database [source] without the crop sources of the photos, or without any photo at all */
internal fun buildCloudCopy(
    source: File,
    copy: File,
    withoutPhotos: Boolean,
) {
    source.copyTo(copy, overwrite = true)
    // the last writes may still sit in the write-ahead log
    File("${source.path}-wal").takeIf(File::exists)?.copyTo(File("${copy.path}-wal"), overwrite = true)
    SQLiteDatabase.openDatabase(copy.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
        db
            .photoColumns()
            .filter { (_, column) -> withoutPhotos || column == CROP_SOURCE_COLUMN }
            .forEach { (table, column) -> db.execSQL("UPDATE $table SET $column = NULL WHERE $column IS NOT NULL") }
        // an emptied page stays in the file until the vacuum
        db.execSQL("VACUUM")
    }
}

// every blob of the schema is a photo, the pragma is read table by table as old Android cannot join it
private fun SQLiteDatabase.photoColumns(): List<Pair<String, String>> =
    rows("SELECT name FROM sqlite_master WHERE type = 'table'") { getString(0) }.flatMap { table ->
        rows("PRAGMA table_info($table)") { getString(COLUMN_NAME) to getString(COLUMN_TYPE) }
            .filter { (_, type) -> type == "BLOB" }
            .map { (column, _) -> table to column }
    }

private fun <T> SQLiteDatabase.rows(
    sql: String,
    read: Cursor.() -> T,
): List<T> = rawQuery(sql, null).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.read()) } }
