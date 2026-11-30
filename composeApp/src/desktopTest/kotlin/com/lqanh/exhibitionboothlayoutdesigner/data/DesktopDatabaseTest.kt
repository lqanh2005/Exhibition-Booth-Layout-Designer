package com.lqanh.exhibitionboothlayoutdesigner.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.lqanh.exhibitionboothlayoutdesigner.db.AppDatabase
import java.io.File
import java.nio.file.Files
import java.util.Properties
import kotlin.test.Test
import kotlinx.coroutines.flow.first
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

    @Test fun version1DatabaseIsUpgradedKeepingItsData() {
        val f = tempFile()
        JdbcSqliteDriver("jdbc:sqlite:${f.absolutePath}", Properties()).let { old ->
            val sql = javaClass.getResource("/schema-v1.sql")!!.readText()
                .lines().filterNot { it.startsWith("--") }.joinToString(" ")
            sql.split(";").map { it.trim() }.filter { it.isNotEmpty() }.forEach { old.execute(null, it, 0) }
            old.execute(null, "INSERT INTO booth VALUES (1, 'Old', 600, 400, 50, 'BOTTOM', 5, 2, 2)", 0)
            old.execute(null, "INSERT INTO equipment_type VALUES (1, 1, 'Table', 'TABLE', 120, 60, 4)", 0)
            old.execute(null, "INSERT INTO placed_item VALUES (1, 1, 1, 0, 0, 0)", 0)
            old.execute(null, "PRAGMA user_version = 1", 0)
            old.close()
        }
        val d = openDatabaseFile(f)
        assertEquals(AppDatabase.Schema.version, d.userVersion())
        assertEquals(2L, AppDatabase.Schema.version)
        val repo = BoothRepository(AppDatabase(d))
        val item = kotlinx.coroutines.runBlocking { repo.currentItems(1) }.single()
        assertEquals(false, item.locked)
        assertEquals("", item.note)
        val type = kotlinx.coroutines.runBlocking { repo.types(1).first() }.single()
        assertEquals(0L, type.unitCost)
        assertEquals(null, type.colorHex)
        d.close()
    }
}
