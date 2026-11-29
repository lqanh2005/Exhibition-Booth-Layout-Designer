package com.lqanh.exhibitionboothlayoutdesigner

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.lqanh.exhibitionboothlayoutdesigner.data.BoothRepository
import com.lqanh.exhibitionboothlayoutdesigner.data.DriverFactory
import com.lqanh.exhibitionboothlayoutdesigner.db.AppDatabase

fun main() {
    val repo = BoothRepository(AppDatabase(DriverFactory().create()))
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Exhibition Booth Designer",
            icon = @Suppress("DEPRECATION") painterResource("icon.png"),
            state = rememberWindowState(width = 1100.dp, height = 760.dp),
        ) {
            App(repo)
        }
    }
}
