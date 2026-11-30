package com.lqanh.exhibitionboothlayoutdesigner.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.lqanh.exhibitionboothlayoutdesigner.db.AppDatabase
import java.io.File
import java.util.Properties

actual class DriverFactory {
    actual fun create(): SqlDriver {
        val dir = File(System.getProperty("user.home"), ".exhibition-booth").apply { mkdirs() }
        return openDatabaseFile(File(dir, "booth.db"))
    }
}

/**
 * Opens (or creates) the desktop database and brings its schema up to date.
 * The schema version lives in SQLite's `PRAGMA user_version`:
 *  - 0 and no tables  → brand new, or a first launch that died half way: create everything in one transaction.
 *  - 0 with tables    → made before versioning existed: its version is read from the columns it has.
 *  - below current    → run SQLDelight migrations (.sqm files) up to the current version.
 */
fun openDatabaseFile(file: File): SqlDriver {
    val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}", Properties().apply { put("foreign_keys", "true") })
    val target = AppDatabase.Schema.version
    AppDatabase(driver).transaction {
        var version = driver.userVersion()
        if (version == 0L) {
            if (driver.hasTable("booth")) version = if (driver.hasColumn("placed_item", "locked")) 2L else 1L
            else { AppDatabase.Schema.create(driver); version = target }
        }
        if (version < target) AppDatabase.Schema.migrate(driver, version, target)
        driver.execute(null, "PRAGMA user_version = $target", 0)
    }
    return driver
}

private fun SqlDriver.userVersion(): Long =
    executeQuery(null, "PRAGMA user_version", { c -> QueryResult.Value(if (c.next().value) c.getLong(0) ?: 0L else 0L) }, 0).value

private fun SqlDriver.hasTable(name: String): Boolean =
    executeQuery(null, "SELECT count(*) FROM sqlite_master WHERE type = 'table' AND name = ?",
        { c -> c.next(); QueryResult.Value((c.getLong(0) ?: 0L) > 0) }, 1) { bindString(0, name) }.value

private fun SqlDriver.hasColumn(table: String, column: String): Boolean =
    executeQuery(null, "SELECT count(*) FROM pragma_table_info('$table') WHERE name = ?",
        { c -> c.next(); QueryResult.Value((c.getLong(0) ?: 0L) > 0) }, 1) { bindString(0, column) }.value
