package com.lqanh.exhibitionboothlayoutdesigner.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.lqanh.exhibitionboothlayoutdesigner.db.AppDatabase
import java.io.File
import java.nio.file.Files
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopDatabaseTest {
    private fun tempFile(): File = Files.createTempDirectory("booth-db").toFile().resolve("booth.db")

    private fun SqlDriver.userVersion(): Long =
        executeQuery(null, "PRAGMA user_version", { c -> QueryResult.Value(if (c.next().value) c.getLong(0)!! else 0L) }, 0).value

    private fun SqlDriver.boothCount(): Long =
        executeQuery(null, "SELECT count(*) FROM booth", { c -> c.next(); QueryResult.Value(c.getLong(0)!!) }, 0).value

    @Test fun newFileGetsSchemaAndVersion() {
        val d = openDatabaseFile(tempFile())
        assertEquals(0L, d.boothCount())
        assertEquals(AppDatabase.Schema.version, d.userVersion())
        d.close()
    }

    @Test fun emptyFileLeftByAFailedFirstLaunchStillOpens() {
        val f = tempFile().apply { createNewFile() } // file exists, no tables
        val d = openDatabaseFile(f)
        assertEquals(0L, d.boothCount())
        d.close()
    }

    @Test fun existingDataFromBeforeVersioningIsKept() {
        val f = tempFile()
        JdbcSqliteDriver("jdbc:sqlite:${f.absolutePath}", Properties()).let { old ->
            AppDatabase.Schema.create(old)
            AppDatabase(old).appDatabaseQueries.insertBooth("Old", 600, 400, 50, "BOTTOM", 5, 2, 2)
            old.close()
        }
        val d = openDatabaseFile(f)
        assertEquals(1L, d.boothCount())
        assertEquals(AppDatabase.Schema.version, d.userVersion())
        d.close()
        // and a second open is a no-op
        val again = openDatabaseFile(f)
        assertEquals(1L, again.boothCount())
        again.close()
    }
}
