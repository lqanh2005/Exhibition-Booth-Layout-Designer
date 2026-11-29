package com.lqanh.exhibitionboothlayoutdesigner

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "Exhibition Booth Layout Designer") {
        App()
    }
}
