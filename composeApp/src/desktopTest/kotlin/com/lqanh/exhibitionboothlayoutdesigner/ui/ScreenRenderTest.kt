package com.lqanh.exhibitionboothlayoutdesigner.ui

import com.lqanh.exhibitionboothlayoutdesigner.ui.Screenshots.shot
import kotlin.test.Test

/** Not assertions — renders screens to build/screenshots for manual review. */
class ScreenRenderTest {
    @Test fun setupScreen() = shot("setup", width = 480, height = 1000) {
        BoothSetupScreen(NewBoothDefaults, isNew = true, onBack = {}, onSave = {})
    }

    @Test fun setupScreenError() = shot("setup-error") {
        BoothSetupScreen(NewBoothDefaults.copy(entranceOffset = 11), isNew = true, onBack = {}, onSave = {})
    }
}
