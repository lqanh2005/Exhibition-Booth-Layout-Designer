package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.lqanh.exhibitionboothlayoutdesigner.data.BoothRepository
import com.lqanh.exhibitionboothlayoutdesigner.db.AppDatabase
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import java.util.Properties

/** Renders a composable headlessly to build/screenshots/<name>.png for visual checks. */
object Screenshots {
    val dir = File("build/screenshots").apply { mkdirs() }

    fun scene(width: Int = 1100, height: Int = 760, content: @Composable () -> Unit) =
        ImageComposeScene(width, height, Density(1.25f)) { AppTheme(content) }

    fun ImageComposeScene.save(name: String, frames: Int = 3) {
        repeat(frames) { render(it * 100_000_000L) }
        val img = render(frames * 100_000_000L)
        File(dir, "$name.png").writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    fun shot(name: String, width: Int = 1100, height: Int = 760, content: @Composable () -> Unit) =
        onEdt { scene(width, height, content).use { it.save(name) } }

    fun memoryRepo(): BoothRepository {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties().apply { put("foreign_keys", "true") })
        AppDatabase.Schema.create(driver)
        return BoothRepository(AppDatabase(driver))
    }
}
