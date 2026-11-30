package com.lqanh.exhibitionboothlayoutdesigner.ui

import com.lqanh.exhibitionboothlayoutdesigner.domain.layoutWarnings

import com.lqanh.exhibitionboothlayoutdesigner.domain.UndoHistory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lqanh.exhibitionboothlayoutdesigner.data.BoothRepository
import com.lqanh.exhibitionboothlayoutdesigner.domain.Booth
import com.lqanh.exhibitionboothlayoutdesigner.domain.ChecklistRow
import com.lqanh.exhibitionboothlayoutdesigner.domain.EquipmentType
import com.lqanh.exhibitionboothlayoutdesigner.domain.Issue
import com.lqanh.exhibitionboothlayoutdesigner.domain.LayoutVersion
import com.lqanh.exhibitionboothlayoutdesigner.domain.PlacedItem
import com.lqanh.exhibitionboothlayoutdesigner.domain.buildChecklist
import com.lqanh.exhibitionboothlayoutdesigner.domain.firstFreeCell
import com.lqanh.exhibitionboothlayoutdesigner.domain.itemLabels
import com.lqanh.exhibitionboothlayoutdesigner.domain.remainingStock
import com.lqanh.exhibitionboothlayoutdesigner.domain.validate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BoothUiState(
    val loaded: Boolean = false,
    val booth: Booth? = null,
    val types: List<EquipmentType> = emptyList(),
    val items: List<PlacedItem> = emptyList(),
    val issues: List<Issue> = emptyList(),
    val stock: Map<Long, Int> = emptyMap(),
    val checklist: List<ChecklistRow> = emptyList(),
    val versions: List<LayoutVersion> = emptyList(),
    val labels: Map<Long, String> = emptyMap(),
)

class BoothViewModel(private val repo: BoothRepository, val boothId: Long) : ViewModel() {

    val state: StateFlow<BoothUiState> = combine(
        repo.booth(boothId), repo.types(boothId), repo.items(boothId), repo.installed(boothId), repo.versions(boothId),
    ) { booth, types, items, installed, versions ->
        BoothUiState(
            loaded = true,
            booth = booth,
            types = types,
            items = items,
            issues = booth?.let { validate(it, types, items) + layoutWarnings(it, types, items) } ?: emptyList(),
            stock = remainingStock(types, items),
            checklist = buildChecklist(types, items, installed),
            versions = versions,
            labels = itemLabels(types, items),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BoothUiState())

    fun updateBooth(b: Booth) = launch { repo.updateBooth(b.copy(id = boothId)) }
    fun saveType(t: EquipmentType) = launch { repo.saveType(t.copy(boothId = boothId)) }
    fun deleteType(id: Long) = launch { repo.deleteType(id) }

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error
    fun clearError() { _error.value = null }

    private val history = UndoHistory()
    private val _canUndo = MutableStateFlow(false)
    private val _canRedo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo
    val canRedo: StateFlow<Boolean> = _canRedo

    private fun syncHistory() { _canUndo.value = history.canUndo; _canRedo.value = history.canRedo }

    /** Records the layout before a change so it can be undone. */
    /** Records the layout as it is in the database right now (state may lag behind quick taps). */
    private suspend fun recordUndo() { history.record(repo.currentItems(boothId)); syncHistory() }

    fun undo() = launch("Could not undo") {
        history.undo(repo.currentItems(boothId))?.let { repo.replaceItems(boothId, it) }; syncHistory()
    }
    fun redo() = launch("Could not redo") {
        history.redo(repo.currentItems(boothId))?.let { repo.replaceItems(boothId, it) }; syncHistory()
    }

    fun addItem(typeId: Long, onAdded: (Long) -> Unit = {}) = launch("Could not add the item") {
        val s = state.value
        val booth = s.booth ?: return@launch
        val type = s.types.firstOrNull { it.id == typeId } ?: return@launch
        val (x, y) = firstFreeCell(booth, s.types.associateBy { it.id }, repo.currentItems(boothId), type)
        recordUndo()
        onAdded(repo.addItem(boothId, typeId, x, y))
    }

    fun moveItem(id: Long, x: Int, y: Int) = launch { if (isLocked(id)) return@launch; recordUndo(); repo.moveItem(id, x, y) }

    /** Moves an item that ended up outside the booth (e.g. after shrinking it) to the first free cell. */
    fun moveInside(id: Long) = launch {
        val s = state.value
        val booth = s.booth ?: return@launch
        val current = repo.currentItems(boothId)
        val item = current.firstOrNull { it.id == id } ?: return@launch
        val type = s.types.firstOrNull { it.id == item.typeId } ?: return@launch
        val (x, y) = firstFreeCell(booth, s.types.associateBy { it.id }, current.filter { it.id != id }, type)
        recordUndo()
        repo.moveItem(id, x, y)
        if (item.rotation != 0) repeat((360 - item.rotation) / 90) { repo.rotateItem(id) }
    }
    fun rotateItem(id: Long) = launch { if (isLocked(id)) return@launch; recordUndo(); repo.rotateItem(id) }
    fun removeItem(id: Long) = launch { if (isLocked(id)) return@launch; recordUndo(); repo.removeItem(id) }

    private suspend fun isLocked(id: Long) = repo.currentItems(boothId).firstOrNull { it.id == id }?.locked == true

    /** Copies an item (type, rotation, note) to the first free cell. */
    fun duplicateItem(id: Long, onAdded: (Long) -> Unit = {}) = launch("Could not duplicate the item") {
        val s = state.value
        val booth = s.booth ?: return@launch
        val current = repo.currentItems(boothId)
        val source = current.firstOrNull { it.id == id } ?: return@launch
        val type = s.types.firstOrNull { it.id == source.typeId } ?: return@launch
        val (x, y) = firstFreeCell(booth, s.types.associateBy { it.id }, current, type, source.rotation)
        recordUndo()
        onAdded(repo.duplicateItem(source, x, y))
    }

    fun setLocked(id: Long, locked: Boolean) = launch { recordUndo(); repo.setLocked(id, locked) }
    fun setNote(id: Long, note: String) = launch { recordUndo(); repo.setNote(id, note) }
    fun setInstalled(typeId: Long, qty: Int) = launch { repo.setInstalled(boothId, typeId, qty) }
    fun saveVersion(label: String, now: Long) = launch("Could not save the version") { repo.saveVersion(boothId, label, now) }
    fun restoreVersion(versionId: Long) = launch("Could not restore this version") { recordUndo(); repo.restoreVersion(versionId) }

    /** All writes run one at a time, so a fast double tap never races itself; failures become a message. */
    private val writes = Mutex()

    private fun launch(failure: String = "Could not save the change", block: suspend () -> Unit) {
        viewModelScope.launch {
            writes.withLock {
                try { block() } catch (e: CancellationException) { throw e } catch (e: Exception) {
                    _error.value = "$failure. ${e.message ?: e::class.simpleName ?: ""}".trim()
                }
            }
        }
    }
}
