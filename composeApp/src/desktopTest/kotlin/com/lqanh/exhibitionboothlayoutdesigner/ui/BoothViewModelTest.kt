package com.lqanh.exhibitionboothlayoutdesigner.ui

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.lqanh.exhibitionboothlayoutdesigner.data.BoothRepository
import com.lqanh.exhibitionboothlayoutdesigner.db.AppDatabase
import com.lqanh.exhibitionboothlayoutdesigner.domain.Category
import com.lqanh.exhibitionboothlayoutdesigner.domain.IssueType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BoothViewModelTest {
    @BeforeTest fun main() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun reset() = Dispatchers.resetMain()

    private val db = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties().apply { put("foreign_keys", "true") })
        .also { AppDatabase.Schema.create(it) }.let { AppDatabase(it) }
    private val repo = BoothRepository(db)

    private fun until(what: String, check: () -> Boolean) = runBlocking {
        val ok = withTimeoutOrNull(5_000) { while (!check()) delay(10); true } ?: false
        assertTrue(ok, "timed out waiting for: $what")
    }

    private fun loadedVm(): Pair<BoothViewModel, Long> {
        val id = runBlocking { repo.createBooth(NewBoothDefaults) }
        val vm = BoothViewModel(repo, id)
        until("loaded") { vm.state.value.types.isNotEmpty() }
        return vm to id
    }

    @Test fun twoQuickAddsLandOnDifferentCells() {
        val (vm, id) = loadedVm()
        val table = vm.state.value.types.first { it.category == Category.TABLE }.id
        vm.addItem(table)
        vm.addItem(table) // before the first add has shown up in state
        until("two items") { runBlocking { repo.items(id).first().size } == 2 }
        val items = runBlocking { repo.items(id).first() }
        assertTrue(items[0].x != items[1].x || items[0].y != items[1].y, "same cell: $items")
        until("state caught up") { vm.state.value.items.size == 2 }
        assertTrue(vm.state.value.issues.none { it.type == IssueType.OVERLAP })
    }

    @Test fun failedRestoreIsReportedInsteadOfCrashing() {
        val (vm, id) = loadedVm()
        db.appDatabaseQueries.insertVersion(id, "Broken", 0, "not json")
        val versionId = db.appDatabaseQueries.lastInsertId().executeAsOne()
        vm.restoreVersion(versionId)
        until("error shown") { vm.error.value != null }
        assertNotNull(vm.error.value)
        vm.clearError()
        assertEquals(null, vm.error.value)
    }

    @Test fun brokenSavedVersionIsSkippedNotFatal() {
        val (vm, id) = loadedVm()
        runBlocking { repo.saveVersion(id, "Good", 1) }
        db.appDatabaseQueries.insertVersion(id, "Broken", 2, "not json")
        until("versions listed") { vm.state.value.versions.isNotEmpty() }
        assertEquals(listOf("Good"), runBlocking { repo.versions(id).first() }.map { it.label })
    }

    private fun BoothViewModel.tableId() = state.value.types.first { it.category == Category.TABLE }.id

    @Test fun duplicateCopiesTypeAndRotationToAFreeCell() {
        val (vm, id) = loadedVm()
        var first = 0L
        vm.addItem(vm.tableId()) { first = it }
        until("added") { first != 0L }
        vm.rotateItem(first)
        until("rotated") { runBlocking { repo.currentItems(id) }.single().rotation == 90 }
        var copy = 0L
        vm.duplicateItem(first) { copy = it }
        until("copied") { copy != 0L }
        val items = runBlocking { repo.currentItems(id) }
        val a = items.first { it.id == first }
        val b = items.first { it.id == copy }
        assertEquals(a.typeId, b.typeId)
        assertEquals(90, b.rotation)
        assertTrue(a.x != b.x || a.y != b.y)
    }

    @Test fun lockedItemCannotBeMovedRotatedOrDeleted() {
        val (vm, id) = loadedVm()
        var item = 0L
        vm.addItem(vm.tableId()) { item = it }
        until("added") { item != 0L }
        vm.setLocked(item, true)
        until("locked") { runBlocking { repo.currentItems(id) }.single().locked }
        vm.moveItem(item, 5, 5); vm.rotateItem(item); vm.removeItem(item)
        val before = runBlocking { repo.currentItems(id) }.single()
        runBlocking { delay(300) }
        val after = runBlocking { repo.currentItems(id) }.single()
        assertEquals(before, after)
        assertEquals(0 to 0, after.x to after.y)
        assertEquals(0, after.rotation)
        vm.setLocked(item, false)
        vm.moveItem(item, 5, 5)
        until("moved after unlock") { runBlocking { repo.currentItems(id) }.single().x == 5 }
    }

    @Test fun renamingAnItemChangesItsLabel() {
        val (vm, _) = loadedVm()
        var item = 0L
        vm.addItem(vm.tableId()) { item = it }
        until("added") { item != 0L }
        vm.setNote(item, "  Demo table  ")
        until("renamed") { vm.state.value.labels[item] == "Demo table" }
    }
}
