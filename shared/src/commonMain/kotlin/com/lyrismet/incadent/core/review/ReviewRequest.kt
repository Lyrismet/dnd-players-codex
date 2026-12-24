package com.lyrismet.incadent.core.review

import androidx.compose.runtime.Composable

/** asks the store for its rating window, the store decides whether it is shown, does nothing on iOS */
@Composable
expect fun rememberReviewRequest(): () -> Unit
