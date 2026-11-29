package com.lqanh.exhibitionboothlayoutdesigner.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.lqanh.exhibitionboothlayoutdesigner.db.AppDatabase
import java.io.File
import java.util.Properties

actual class DriverFactory {
    actual fun create(): SqlDriver {
        val dir = File(System.getProperty("user.home"), ".exhibition-booth").apply { mkdirs() }
        val file = File(dir, "booth.db")
        val isNew = !file.exists()
        val driver = JdbcSqliteDriver(
            "jdbc:sqlite:${file.absolutePath}",
            Properties().apply { put("foreign_keys", "true") },
        )
        if (isNew) AppDatabase.Schema.create(driver)
        return driver
    }
}
