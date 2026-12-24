package com.lyrismet.incadent.persistence

import android.app.Application
import android.app.backup.FullBackupDataOutput
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.lyrismet.incadent.core.preferences.KEY_CLOUD_COPY_OVER_LIMIT
import com.lyrismet.incadent.core.preferences.KEY_CLOUD_COPY_WITHOUT_PHOTOS
import com.lyrismet.incadent.core.preferences.SETTINGS_FILE_NAME
import com.lyrismet.incadent.core.preferences.SettingsFactory
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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

    @Test
    fun `the warning stays for a copy over the quota and goes away for one that fits`() {
        writeNpc()
        val settings = SettingsFactory(context).createSettings()
        settings.putBoolean(KEY_CLOUD_COPY_OVER_LIMIT, true)
        // Robolectric leaves it empty, the system compares every path with it
        context.applicationInfo.nativeLibraryDir = "/lib"
        val agent = Robolectric.setupBackupAgent(IncadentBackupAgent::class.java)

        agent.onFullBackup(outputWithQuota(1))
        assertTrue(settings.getBoolean(KEY_CLOUD_COPY_OVER_LIMIT, false))

        agent.onFullBackup(outputWithQuota(Long.MAX_VALUE))
        assertFalse(settings.getBoolean(KEY_CLOUD_COPY_OVER_LIMIT, false))
    }

    @Test
    fun `a failed copy without photos sends nothing instead of the full database`() {
        SettingsFactory(context).createSettings().putBoolean(KEY_CLOUD_COPY_WITHOUT_PHOTOS, true)
        val agent = Robolectric.setupBackupAgent(IncadentBackupAgent::class.java)

        // there is no database file yet, so the light copy cannot be built
        assertFailsWith<IOException> { agent.onFullBackup(outputWithQuota(Long.MAX_VALUE)) }
    }

    // the constructor is hidden from the SDK, only the system creates the output
    private fun outputWithQuota(quota: Long): FullBackupDataOutput =
        FullBackupDataOutput::class.java.getDeclaredConstructor(Long::class.java).newInstance(quota)

    // a file the rules do not name is silently left out of the copy and is not restored from it
    @Test
    fun `every section of the backup rules names the files of the app`() {
        val rules = File("../androidApp/src/main/res/xml")
        val sections =
            listOf(
                "backup_rules.xml" to "full-backup-content",
                "data_extraction_rules.xml" to "cloud-backup",
                "data_extraction_rules.xml" to "device-transfer",
            )
        val expected = setOf(DATABASE_NAME, "$DATABASE_NAME-wal", CLOUD_DATABASE_NAME, "$SETTINGS_FILE_NAME.xml")

        sections.forEach { (file, section) ->
            val body = File(rules, file).readText().substringAfter("<$section>").substringBefore("</$section>")
            assertEquals(expected, Regex("path=\"(.+?)\"").findAll(body).map { it.groupValues[1] }.toSet(), section)
        }
    }
}
