package com.lyrismet.incadent.persistence

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.lyrismet.incadent.core.preferences.KEY_CLOUD_COPY_OVER_LIMIT
import com.lyrismet.incadent.core.preferences.SettingsFactory
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val PHOTO_BYTES = 200_000

@RunWith(RobolectricTestRunner::class)
class IncadentBackupAgentTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val database = context.getDatabasePath(DATABASE_NAME)
    private val copy = context.getDatabasePath(CLOUD_DATABASE_NAME)
    private val photo = ByteArray(PHOTO_BYTES) { it.toByte() }

    // the driver is left open so the write-ahead log still holds the rows, like after a killed process
    private fun writeNpc() {
        val driver = DatabaseDriverFactory(context).createDriver()
        driver.execute(
            null,
            "INSERT INTO campaign(id, name, status, created_at, last_opened_at) VALUES ('c', 'c', 'LIVE', 0, 0)",
            0,
        )
        driver.execute(
            null,
            "INSERT INTO npc(campaign_id, name, status, description) VALUES ('c', 'Измарк', 'FRIEND', '')",
            0,
        )
        driver.execute(null, "UPDATE npc SET portrait = ?, portrait_thumb = ?, photo_source = ?", 3) {
            bindBytes(0, photo)
            bindBytes(1, photo)
            bindBytes(2, photo)
        }
    }

    private fun photosOf(file: File): Pair<String, List<ByteArray?>> =
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.rawQuery("SELECT name, portrait, portrait_thumb, photo_source FROM npc", null).use {
                it.moveToFirst()
                it.getString(0) to listOf(it.getBlob(1), it.getBlob(2), it.getBlob(3))
            }
        }

    @Test
    fun `the cloud copy keeps the photo and drops its crop source`() {
        writeNpc()
        buildCloudCopy(database, copy, withoutPhotos = false)

        val (name, photos) = photosOf(copy)
        assertEquals("Измарк", name)
        assertContentEquals(photo, photos[0])
        assertContentEquals(photo, photos[1])
        assertNull(photos[2])
        assertFalse(File("${copy.path}-wal").exists())
    }

    @Test
    fun `the copy without photos keeps the records and shrinks`() {
        writeNpc()
        buildCloudCopy(database, copy, withoutPhotos = true)

        assertTrue(copy.length() < PHOTO_BYTES * 3)
        val (name, photos) = photosOf(copy)
        assertEquals("Измарк", name)
        assertEquals(listOf(null, null, null), photos)
        assertContentEquals(photo, photosOf(database).second[2])
    }

    @Test
    fun `a restored cloud copy becomes the database of the app`() {
        writeNpc()
        buildCloudCopy(database, copy, withoutPhotos = false)
        context.deleteDatabase(DATABASE_NAME)

        Robolectric.setupBackupAgent(IncadentBackupAgent::class.java).onRestoreFinished()

        assertFalse(copy.exists())
        assertEquals("Измарк", photosOf(database).first)
    }

    @Test
    fun `a copy over the quota raises the warning of the settings`() {
        Robolectric.setupBackupAgent(IncadentBackupAgent::class.java).onQuotaExceeded(2, 1)

        assertTrue(SettingsFactory(context).createSettings().getBoolean(KEY_CLOUD_COPY_OVER_LIMIT, false))
    }
}
