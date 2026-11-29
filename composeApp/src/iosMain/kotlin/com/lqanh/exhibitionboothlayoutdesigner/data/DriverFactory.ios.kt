package com.lqanh.exhibitionboothlayoutdesigner.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import app.cash.sqldelight.driver.native.wrapConnection
import co.touchlab.sqliter.DatabaseConfiguration
import com.lqanh.exhibitionboothlayoutdesigner.db.AppDatabase

actual class DriverFactory {
    actual fun create(): SqlDriver = NativeSqliteDriver(
        DatabaseConfiguration(
            name = "booth.db",
            version = AppDatabase.Schema.version.toInt(),
            create = { conn -> wrapConnection(conn) { AppDatabase.Schema.create(it) } },
            extendedConfig = DatabaseConfiguration.Extended(foreignKeyConstraints = true),
        ),
    )
}
