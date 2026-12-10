package com.lyrismet.incadent

import android.app.Application
import com.lyrismet.incadent.core.appinfo.AppVersionReader
import com.lyrismet.incadent.core.file.FileStorage
import com.lyrismet.incadent.core.preferences.SettingsFactory
import com.lyrismet.incadent.di.AppGraph
import com.lyrismet.incadent.di.createAppGraph
import com.lyrismet.incadent.feature.campaign.data.remote.RemoteFactory
import com.lyrismet.incadent.persistence.DatabaseDriverFactory
import com.lyrismet.incadent.telemetry.Telemetry
import com.lyrismet.incadent.telemetry.installAppCheck
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** owns the DI graph, so a rotated or recreated activity reuses the open database and the single-instance state */
class IncadentApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        installAppCheck(this)
        // on the main thread before any activity, so the account picker always knows the resumed one
        remoteFactory = RemoteFactory(this)
        // the database opens and the graph is built beside the activity start, not inside it
        CoroutineScope(Dispatchers.Default).launch { graph }
    }

    private lateinit var remoteFactory: RemoteFactory

    private val lazyGraph =
        lazy {
            val telemetry = Telemetry.create(applicationContext)
            createAppGraph(
                DatabaseDriverFactory(applicationContext),
                SettingsFactory(applicationContext),
                FileStorage(applicationContext),
                AppVersionReader(applicationContext),
                remoteFactory,
                telemetry.analytics,
                telemetry.crashReporter,
            )
        }

    val graph: AppGraph get() = lazyGraph.value

    /** true once [graph] is built, so a recreated activity can show its content without leaving the main thread */
    val isGraphBuilt: Boolean get() = lazyGraph.isInitialized()
}
