package com.lyrismet.incadent.testing

import app.cash.turbine.ReceiveTurbine

internal suspend fun <T> ReceiveTurbine<T>.awaitUntil(check: (T) -> Boolean): T {
    while (true) {
        val state = awaitItem()
        if (check(state)) return state
    }
}
