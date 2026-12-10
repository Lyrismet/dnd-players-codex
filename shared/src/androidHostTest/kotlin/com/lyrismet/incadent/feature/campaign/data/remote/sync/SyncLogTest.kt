package com.lyrismet.incadent.feature.campaign.data.remote.sync

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.platformLogWriter
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains

class SyncLogTest {
    private val lines = mutableListOf<String>()

    @AfterTest
    fun restore() {
        Logger.setLogWriters(platformLogWriter())
    }

    @Test
    fun `the debug log counts writes and reads`() =
        runTest {
            Logger.setMinSeverity(Severity.Debug)
            Logger.setLogWriters(
                object : LogWriter() {
                    override fun log(
                        severity: Severity,
                        message: String,
                        tag: String,
                        throwable: Throwable?,
                    ) {
                        if (tag == "Sync") lines += message
                    }
                },
            )
            val server = FakeServer()
            val a = SyncPeer(server, "a")
            val b = SyncPeer(server, "b")
            a.addNpc("Bob")
            backgroundScope.launch { a.engine().run() }
            backgroundScope.launch { b.engine().run() }
            settle()

            assertContains(lines, "${SyncPeer.ROOM} writes 1 reads 1")
        }
}
