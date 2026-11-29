package com.lqanh.exhibitionboothlayoutdesigner.ui

import com.lqanh.exhibitionboothlayoutdesigner.ui.Screenshots.shot
import kotlin.test.Test

/** Not assertions — renders screens to build/screenshots for manual review. */
class ScreenRenderTest {
    @Test fun setupScreen() = shot("setup", width = 480, height = 1000) {
        BoothSetupScreen(NewBoothDefaults, isNew = true, onBack = {}, onSave = {})
    }

    @Test fun catalogScreen() = shot("catalog", width = 480, height = 800) {
        val types = com.lqanh.exhibitionboothlayoutdesigner.domain.defaultCatalog(1)
            .mapIndexed { i, t -> t.copy(id = i + 1L) }
        CatalogScreen(types, mapOf(1L to 5, 2L to 2), onBack = {}, onSave = {}, onDelete = {})
    }

    @Test fun setupScreenError()= shot("setup-error") {
        BoothSetupScreen(NewBoothDefaults.copy(entranceOffset = 11), isNew = true, onBack = {}, onSave = {})
    }
}
