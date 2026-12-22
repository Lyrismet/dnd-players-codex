package com.lyrismet.incadent.core.coroutines

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

// a browser page has one thread
actual val DatabaseDispatcher: CoroutineDispatcher = Dispatchers.Default
