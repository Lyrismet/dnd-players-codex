package com.lyrismet.incadent.persistence

import app.cash.sqldelight.db.SqlDriver

// shortcut: the spike has no database, the web worker driver needs an async schema first
actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver = error("no database in the web spike")
}
