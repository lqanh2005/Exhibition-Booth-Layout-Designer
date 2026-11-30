package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.runtime.Composable
import com.lqanh.exhibitionboothlayoutdesigner.domain.PlacedItem
import com.lqanh.exhibitionboothlayoutdesigner.domain.buildChecklist
import com.lqanh.exhibitionboothlayoutdesigner.domain.defaultCatalog
import com.lqanh.exhibitionboothlayoutdesigner.domain.itemLabels
import com.lqanh.exhibitionboothlayoutdesigner.domain.remainingStock
import com.lqanh.exhibitionboothlayoutdesigner.domain.validate
import com.lqanh.exhibitionboothlayoutdesigner.ui.Screenshots.shot
import com.lqanh.exhibitionboothlayoutdesigner.ui.editor.EditorScreen
import kotlin.test.Test

/** Not assertions — renders screens to build/screenshots for manual review. */
class ScreenRenderTest {

    /** Demo catalog: prices on a few types and a custom colour on the display board. */
    private fun demoTypes() = defaultCatalog(1).mapIndexed { i, t -> t.copy(id = i + 1L) }.map {
        when (it.id) {
            1L -> it.copy(unitCost = 150); 2L -> it.copy(unitCost = 20)
            3L -> it.copy(unitCost = 80, colorHex = "#D81B60"); 5L -> it.copy(unitCost = 300); else -> it
        }
    }
    @Test fun setupScreen() = shot("setup", width = 480, height = 1000) {
        BoothSetupScreen(NewBoothDefaults, isNew = true, onBack = {}, onSave = {})
    }

    @Test fun catalogScreen() = shot("catalog", width = 480, height = 800) {
        val types = demoTypes()
        CatalogScreen(types, mapOf(1L to 5, 2L to 2), onBack = {}, onSave = {}, onDelete = {})
    }

    private fun state(items: List<PlacedItem>, installed: Map<Long, Int> = mapOf(1L to 2)): BoothUiState {
        val booth = NewBoothDefaults.copy(id = 1, name = "Robotics Club Booth")
        val types = demoTypes()
        return BoothUiState(
            loaded = true, booth = booth, types = types, items = items,
            issues = validate(booth, types, items) + com.lqanh.exhibitionboothlayoutdesigner.domain.layoutWarnings(booth, types, items), stock = remainingStock(types, items),
            checklist = buildChecklist(types, items, installed), labels = itemLabels(types, items),
        )
    }

    private val blockedItems = listOf(
        PlacedItem(1, 1, 1, 5, 6, 0), PlacedItem(2, 1, 1, 0, 0, 0), PlacedItem(3, 1, 2, 1, 2, 0),
        PlacedItem(4, 1, 4, 8, 0, 0), PlacedItem(5, 1, 5, 9, 3, 90),
    )

    private val fixedItems = blockedItems.map { if (it.id == 1L) it.copy(x = 3, y = 0) else it }

    @Composable private fun editor(items: List<PlacedItem>, selected: Long? = null) =
        EditorScreen(state(items), {}, {}, { _, _ -> }, { _, _, _ -> }, {}, {}, {}, initialSelected = selected)

    @Test fun editorBlockedWide() = shot("editor-blocked-wide") { editor(blockedItems, selected = 1) }
    @Test fun editorBlockedPhone() = shot("editor-blocked-phone", width = 480, height = 900) { editor(blockedItems) }
    @Test fun editorUndoAvailable() = shot("editor-undo-redo", width = 480, height = 900) {
        EditorScreen(state(fixedItems), {}, {}, { _, _ -> }, { _, _, _ -> }, {}, {}, {}, initialSelected = 2,
            canUndo = true, canRedo = false)
    }
    @Test fun editorLockedAndRenamed() = shot("editor-lock-note") {
        val items = fixedItems.map {
            when (it.id) { 2L -> it.copy(locked = true); 5L -> it.copy(note = "Info desk"); else -> it }
        }
        EditorScreen(state(items), {}, {}, { _, _ -> }, { _, _, _ -> }, {}, {}, {}, initialSelected = 2)
    }
    @Test fun editorWarnings() = shot("editor-warnings") {
        val items = listOf(
            PlacedItem(1, 1, 1, 0, 0, 0), PlacedItem(2, 1, 1, 4, 0, 0),                       // tables 50 cm apart
            PlacedItem(3, 1, 2, 9, 4, 0), PlacedItem(4, 1, 2, 9, 3, 0), PlacedItem(5, 1, 2, 8, 4, 0),
            PlacedItem(6, 1, 2, 10, 4, 0), PlacedItem(7, 1, 2, 9, 5, 0),                      // chair boxed in by chairs
        )
        EditorScreen(state(items), {}, {}, { _, _ -> }, { _, _, _ -> }, {}, {}, {})
    }
    @Test fun editorFixedPhone() = shot("editor-fixed-phone", width = 480, height = 900) { editor(fixedItems) }

    // Essay scenario 2: 3 tables, 2 installed → add a 4th table
    private val threeTables = fixedItems + PlacedItem(6, 1, 1, 0, 5, 0)
    private val fourTables = threeTables + PlacedItem(7, 1, 1, 6, 2, 0)

    @Composable private fun checklist(items: List<PlacedItem>, installed: Map<Long, Int>) =
        state(items, installed).let { ChecklistScreen(it.checklist, it.issues, {}, { _, _ -> }) }

    @Test fun checklistBefore() = shot("checklist-3-tables", 480, 900) { checklist(threeTables, mapOf(1L to 2, 2L to 1)) }
    @Test fun checklistAfter() = shot("checklist-4-tables", 480, 900) { checklist(fourTables, mapOf(1L to 2, 2L to 1)) }
    @Test fun checklistSurplus() = shot("checklist-surplus", 480, 900) { checklist(fixedItems, mapOf(1L to 3, 4L to 1, 5L to 1)) }

    @Test fun versionsScreen() = shot("versions", 480, 700) {
        val s = state(fixedItems)
        val booth = s.booth!!
        val versions = listOf(
            com.lqanh.exhibitionboothlayoutdesigner.domain.LayoutVersion(2, 1, "After fixing the entrance", 1_764_400_000_000,
                com.lqanh.exhibitionboothlayoutdesigner.domain.LayoutSnapshot(booth, fixedItems)),
            com.lqanh.exhibitionboothlayoutdesigner.domain.LayoutVersion(1, 1, "First draft", 1_764_390_000_000,
                com.lqanh.exhibitionboothlayoutdesigner.domain.LayoutSnapshot(booth, blockedItems)),
        )
        VersionsScreen(versions, s.types, {}, {}, {}, currentBooth = booth, currentItems = fixedItems + PlacedItem(6, 1, 1, 0, 5, 0))
    }

    @Test fun compareDialog() = shot("versions-compare", 700, 760) {
        val s = state(fixedItems)
        val v = com.lqanh.exhibitionboothlayoutdesigner.domain.LayoutVersion(1, 1, "First draft", 1_764_390_000_000,
            com.lqanh.exhibitionboothlayoutdesigner.domain.LayoutSnapshot(s.booth!!, blockedItems))
        CompareDialog(v, s.booth!!, fixedItems + PlacedItem(6, 1, 1, 0, 5, 0), s.types, {}, {})
    }

    @Test fun setupScreenError() = shot("setup-error") {
        BoothSetupScreen(NewBoothDefaults.copy(entranceOffset = 11), isNew = true, onBack = {}, onSave = {})
    }

    @Test fun boothListScreen() {
        val repo = Screenshots.memoryRepo()
        kotlinx.coroutines.runBlocking {
            repo.createBooth(NewBoothDefaults.copy(name = "Robotics Club Booth"))
            repo.createBooth(NewBoothDefaults.copy(name = "Job Fair Booth", widthCm = 800, depthCm = 500, entranceSide = com.lqanh.exhibitionboothlayoutdesigner.domain.EntranceSide.LEFT, entranceOffset = 3))
        }
        shot("booth-list", 480, 900) { BoothListScreen(repo, onOpen = {}, onNew = {}) }
    }
}
