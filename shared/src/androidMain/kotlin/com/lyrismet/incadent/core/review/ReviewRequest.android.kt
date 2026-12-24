package com.lyrismet.incadent.core.review

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.google.android.play.core.review.ReviewManagerFactory
import com.lyrismet.incadent.core.logging.AppLog

private const val LOG_COMPONENT = "Review"

@Composable
@ReadOnlyComposable
actual fun rememberReviewRequest(): () -> Unit {
    val activity = LocalActivity.current
    return { activity?.requestReview() }
}

private fun Activity.requestReview() {
    val manager = ReviewManagerFactory.create(this)
    manager.requestReviewFlow().addOnCompleteListener { request ->
        if (request.isSuccessful && !isFinishing) {
            AppLog.info(LOG_COMPONENT, "review window requested")
            manager.launchReviewFlow(this, request.result)
        } else {
            // no store on the device or no connection, the player is not told
            AppLog.warn(LOG_COMPONENT, "review is not available, ${request.exception?.message}")
        }
    }
}
