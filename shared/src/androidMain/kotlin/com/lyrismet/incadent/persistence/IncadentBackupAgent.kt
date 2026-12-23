package com.lyrismet.incadent.persistence

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.content.Context
import android.os.Build
import android.os.ParcelFileDescriptor
import com.lyrismet.incadent.core.logging.AppLog
import com.lyrismet.incadent.core.preferences.KEY_CLOUD_COPY_OVER_LIMIT
import com.lyrismet.incadent.core.preferences.KEY_CLOUD_COPY_WITHOUT_PHOTOS
import com.lyrismet.incadent.core.preferences.SETTINGS_FILE_NAME
import java.io.File

private const val LOG_COMPONENT = "Backup"

/** sends a light copy of the database to the cloud, a move to another phone takes the files as they are */
class IncadentBackupAgent : BackupAgent() {
    private val settings get() = getSharedPreferences(SETTINGS_FILE_NAME, Context.MODE_PRIVATE)

    override fun onFullBackup(data: FullBackupDataOutput) {
        val copy = getDatabasePath(CLOUD_DATABASE_NAME)
        deleteDatabase(CLOUD_DATABASE_NAME)
        if (data.isDeviceTransfer()) {
            super.onFullBackup(data)
            return
        }
        // the system reports the limit again right after this pass if the copy is still too big
        saveOverLimit(false)
        val withoutPhotos = settings.getBoolean(KEY_CLOUD_COPY_WITHOUT_PHOTOS, false)
        val built =
            runCatching { buildCloudCopy(getDatabasePath(DATABASE_NAME), copy, withoutPhotos) }
                .onFailure { AppLog.error(LOG_COMPONENT, "light copy failed, the full database goes instead", it) }
                .isSuccess
        if (built) {
            fullBackupFile(copy, data)
            fullBackupFile(File(dataDir, "shared_prefs/$SETTINGS_FILE_NAME.xml"), data)
        } else {
            deleteDatabase(CLOUD_DATABASE_NAME)
            super.onFullBackup(data)
        }
        deleteDatabase(CLOUD_DATABASE_NAME)
    }

    override fun onQuotaExceeded(
        backupDataBytes: Long,
        quotaBytes: Long,
    ) {
        AppLog.warn(LOG_COMPONENT, "cloud copy of $backupDataBytes bytes is over the limit of $quotaBytes")
        saveOverLimit(true)
    }

    override fun onRestoreFinished() {
        val copy = getDatabasePath(CLOUD_DATABASE_NAME)
        if (!copy.exists()) return
        deleteDatabase(DATABASE_NAME)
        check(copy.renameTo(getDatabasePath(DATABASE_NAME))) { "the restored database was not put in place" }
    }

    // commit, the process is killed right after the backup
    private fun saveOverLimit(over: Boolean) {
        settings.edit().putBoolean(KEY_CLOUD_COPY_OVER_LIMIT, over).commit()
    }

    // the key-value backup is not used, the manifest asks for the full one only
    override fun onBackup(
        oldState: ParcelFileDescriptor?,
        data: BackupDataOutput?,
        newState: ParcelFileDescriptor?,
    ) = Unit

    override fun onRestore(
        data: BackupDataInput?,
        appVersionCode: Int,
        newState: ParcelFileDescriptor?,
    ) = Unit
}

private fun FullBackupDataOutput.isDeviceTransfer(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
        transportFlags and BackupAgent.FLAG_DEVICE_TO_DEVICE_TRANSFER != 0
