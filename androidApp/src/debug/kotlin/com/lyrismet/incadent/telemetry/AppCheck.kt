package com.lyrismet.incadent.telemetry

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/** a debug build logs its App Check token, add it under App Check debug tokens in the console to pass enforcement */
fun installAppCheck(context: Context) {
    if (FirebaseApp.getApps(context).isEmpty()) return
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}
