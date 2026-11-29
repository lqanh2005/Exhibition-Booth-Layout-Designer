package com.lqanh.exhibitionboothlayoutdesigner.data

import app.cash.sqldelight.db.SqlDriver

/** Creates the platform SQLite driver with the schema in place and foreign keys enabled. */
expect class DriverFactory {
    fun create(): SqlDriver
}
