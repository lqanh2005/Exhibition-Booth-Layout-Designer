package com.lqanh.exhibitionboothlayoutdesigner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lqanh.exhibitionboothlayoutdesigner.data.BoothRepository
import com.lqanh.exhibitionboothlayoutdesigner.data.DriverFactory
import com.lqanh.exhibitionboothlayoutdesigner.db.AppDatabase

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = (application as BoothApp).repo
        setContent { App(repo) }
    }
}

class BoothApp : android.app.Application() {
    val repo: BoothRepository by lazy { BoothRepository(AppDatabase(DriverFactory(this).create())) }
}
