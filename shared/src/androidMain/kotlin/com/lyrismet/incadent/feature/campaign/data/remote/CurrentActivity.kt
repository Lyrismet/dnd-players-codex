package com.lyrismet.incadent.feature.campaign.data.remote

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.lang.ref.WeakReference

/** the resumed activity, the Google account picker needs one to show over */
internal class CurrentActivity(
    application: Application,
) {
    private var resumed = WeakReference<Activity>(null)

    val activity: Activity? get() = resumed.get()

    init {
        application.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityResumed(activity: Activity) {
                    resumed = WeakReference(activity)
                }

                override fun onActivityPaused(activity: Activity) = Unit

                override fun onActivityCreated(
                    activity: Activity,
                    savedInstanceState: Bundle?,
                ) = Unit

                override fun onActivityStarted(activity: Activity) = Unit

                override fun onActivityStopped(activity: Activity) = Unit

                override fun onActivitySaveInstanceState(
                    activity: Activity,
                    outState: Bundle,
                ) = Unit

                override fun onActivityDestroyed(activity: Activity) {
                    if (resumed.get() === activity) resumed = WeakReference(null)
                }
            },
        )
    }
}
