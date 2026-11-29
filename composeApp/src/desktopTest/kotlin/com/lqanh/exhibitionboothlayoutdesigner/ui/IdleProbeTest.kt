package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.lqanh.exhibitionboothlayoutdesigner.domain.PlacedItem
import com.lqanh.exhibitionboothlayoutdesigner.domain.defaultCatalog
import com.lqanh.exhibitionboothlayoutdesigner.domain.itemLabels
import com.lqanh.exhibitionboothlayoutdesigner.domain.remainingStock
import com.lqanh.exhibitionboothlayoutdesigner.domain.validate
import com.lqanh.exhibitionboothlayoutdesigner.ui.editor.EditorScreen
import kotlin.test.Test
import kotlin.test.assertFalse

/** Screens must settle: no recomposition loops (a loop hangs UI tests and burns battery). */
class IdleProbeTest {
    @Test fun editorSettles() = onEdt {
        val booth = NewBoothDefaults.copy(id = 1)
        val types = defaultCatalog(1).mapIndexed { i, t -> t.copy(id = i + 1L) }
        val items = listOf(PlacedItem(1, 1, 1, 0, 0, 0))
        val s = BoothUiState(true, booth, types, items, validate(booth, types, items), remainingStock(types, items),
            labels = itemLabels(types, items))
        ImageComposeScene(800, 600, Density(1f)) { AppTheme { EditorScreen(s, {}, {}, { _, _ -> }, { _, _, _ -> }, {}, {}, {}) } }.use { scene ->
            repeat(10) { scene.render(it * 16_000_000L) }
            assertFalse(scene.hasInvalidations(), "EditorScreen keeps invalidating itself")
        }
    }
}
