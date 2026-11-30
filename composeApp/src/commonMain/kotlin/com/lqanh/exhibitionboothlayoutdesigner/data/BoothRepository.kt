package com.lqanh.exhibitionboothlayoutdesigner.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.lqanh.exhibitionboothlayoutdesigner.db.AppDatabase
import com.lqanh.exhibitionboothlayoutdesigner.db.Booth as BoothRow
import com.lqanh.exhibitionboothlayoutdesigner.db.Equipment_type
import com.lqanh.exhibitionboothlayoutdesigner.db.Layout_version
import com.lqanh.exhibitionboothlayoutdesigner.db.Placed_item
import com.lqanh.exhibitionboothlayoutdesigner.domain.Booth
import com.lqanh.exhibitionboothlayoutdesigner.domain.Category
import com.lqanh.exhibitionboothlayoutdesigner.domain.EntranceSide
import com.lqanh.exhibitionboothlayoutdesigner.domain.EquipmentType
import com.lqanh.exhibitionboothlayoutdesigner.domain.LayoutSnapshot
import com.lqanh.exhibitionboothlayoutdesigner.domain.LayoutVersion
import com.lqanh.exhibitionboothlayoutdesigner.domain.PlacedItem
import com.lqanh.exhibitionboothlayoutdesigner.domain.decodeSnapshot
import com.lqanh.exhibitionboothlayoutdesigner.domain.defaultCatalog
import com.lqanh.exhibitionboothlayoutdesigner.domain.encode
import com.lqanh.exhibitionboothlayoutdesigner.domain.nextRotation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class BoothRepository(
    db: AppDatabase,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val q = db.appDatabaseQueries

    // ---- booth ----
    fun booths(): Flow<List<Booth>> = q.selectBooths().asFlow().mapToList(io).map { it.map(::toBooth) }

    fun booth(id: Long): Flow<Booth?> = q.selectBooth(id).asFlow().mapToOneOrNull(io).map { it?.let(::toBooth) }

    suspend fun createBooth(b: Booth): Long = withContext(io) {
        q.transactionWithResult {
            q.insertBooth(b.name, b.widthCm.toLong(), b.depthCm.toLong(), b.gridCm.toLong(), b.entranceSide.name,
                b.entranceOffset.toLong(), b.entranceWidth.toLong(), b.clearDepth.toLong())
            val id = q.lastInsertId().executeAsOne()
            defaultCatalog(id).forEach { insertType(it) }
            id
        }
    }

    suspend fun updateBooth(b: Booth) = withContext(io) { updateBoothRow(b) }

    suspend fun deleteBooth(id: Long) = withContext(io) { q.deleteBooth(id) }

    // ---- equipment types ----
    fun types(boothId: Long): Flow<List<EquipmentType>> =
        q.selectTypes(boothId).asFlow().mapToList(io).map { it.map(::toType) }

    suspend fun saveType(t: EquipmentType): Long = withContext(io) {
        if (t.id == 0L) {
            q.transactionWithResult { insertType(t); q.lastInsertId().executeAsOne() }
        } else {
            q.updateType(t.name, t.category.name, t.widthCm.toLong(), t.depthCm.toLong(), t.availableQty.toLong(), t.unitCost, t.colorHex, t.id)
            t.id
        }
    }

    suspend fun deleteType(id: Long) = withContext(io) { q.deleteType(id) }

    // ---- placed items ----
    fun items(boothId: Long): Flow<List<PlacedItem>> =
        q.selectItems(boothId).asFlow().mapToList(io).map { it.map(::toItem) }

    suspend fun addItem(boothId: Long, typeId: Long, x: Int, y: Int): Long = withContext(io) {
        q.transactionWithResult {
            q.insertItem(boothId, typeId, x.toLong(), y.toLong(), 0)
            q.lastInsertId().executeAsOne()
        }
    }

    /** Replaces the booth's whole layout, keeping item ids (used by undo/redo). Items of deleted types are skipped. */
    suspend fun replaceItems(boothId: Long, items: List<PlacedItem>) = withContext(io) {
        q.transaction {
            val types = q.selectTypes(boothId).executeAsList().map { it.id }.toSet()
            q.deleteItemsOfBooth(boothId)
            items.filter { it.typeId in types }.forEach {
                q.insertItemWithId(it.id, boothId, it.typeId, it.x.toLong(), it.y.toLong(), it.rotation.toLong(), if (it.locked) 1 else 0, it.note)
            }
        }
    }

    /** The layout as stored right now (not waiting for the Flow to emit). */
    suspend fun currentItems(boothId: Long): List<PlacedItem> = withContext(io) { q.selectItems(boothId).executeAsList().map(::toItem) }

    /** Adds a copy of an existing item (same type, rotation and note) at (x, y); returns the new id. */
    suspend fun duplicateItem(source: PlacedItem, x: Int, y: Int): Long = withContext(io) {
        q.transactionWithResult {
            q.insertItemFull(source.boothId, source.typeId, x.toLong(), y.toLong(), source.rotation.toLong(), 0, source.note)
            q.lastInsertId().executeAsOne()
        }
    }

    suspend fun setLocked(id: Long, locked: Boolean) = withContext(io) { q.setLocked(if (locked) 1 else 0, id) }

    suspend fun setNote(id: Long, note: String) = withContext(io) { q.setNote(note.trim().take(40), id) }

    suspend fun moveItem(id: Long, x: Int, y: Int) = withContext(io) { q.moveItem(x.toLong(), y.toLong(), id) }

    suspend fun rotateItem(id: Long) = withContext(io) {
        q.transaction {
            val item = q.selectItem(id).executeAsOneOrNull() ?: return@transaction
            q.setRotation(nextRotation(item.rotation.toInt()).toLong(), id)
        }
    }

    suspend fun removeItem(id: Long) = withContext(io) { q.deleteItem(id) }

    // ---- install progress ----
    fun installed(boothId: Long): Flow<Map<Long, Int>> =
        q.selectInstalled(boothId).asFlow().mapToList(io)
            .map { rows -> rows.associate { it.typeId to it.installedQty.toInt() } }

    suspend fun setInstalled(boothId: Long, typeId: Long, qty: Int) = withContext(io) {
        q.upsertInstalled(boothId, typeId, maxOf(qty, 0).toLong())
    }

    // ---- versions ----
    fun versions(boothId: Long): Flow<List<LayoutVersion>> =
        q.selectVersions(boothId).asFlow().mapToList(io).map { rows -> rows.mapNotNull { runCatching { toVersion(it) }.getOrNull() } }

    suspend fun saveVersion(boothId: Long, label: String, now: Long): Long = withContext(io) {
        q.transactionWithResult {
            val booth = toBooth(q.selectBooth(boothId).executeAsOne())
            val items = q.selectItems(boothId).executeAsList().map(::toItem)
            q.insertVersion(boothId, label, now, LayoutSnapshot(booth, items).encode())
            q.lastInsertId().executeAsOne()
        }
    }

    /** Replaces booth config and layout with the snapshot; install progress is untouched. */
    suspend fun restoreVersion(versionId: Long) = withContext(io) {
        q.transaction {
            val v = q.selectVersion(versionId).executeAsOneOrNull() ?: return@transaction
            val snap = decodeSnapshot(v.snapshot)
            updateBoothRow(snap.booth.copy(id = v.boothId))
            val existingTypes = q.selectTypes(v.boothId).executeAsList().map { it.id }.toSet()
            q.deleteItemsOfBooth(v.boothId)
            snap.items.filter { it.typeId in existingTypes }.forEach {
                q.insertItemFull(v.boothId, it.typeId, it.x.toLong(), it.y.toLong(), it.rotation.toLong(), if (it.locked) 1 else 0, it.note)
            }
        }
    }

    // ---- helpers ----
    private fun insertType(t: EquipmentType) =
        q.insertType(t.boothId, t.name, t.category.name, t.widthCm.toLong(), t.depthCm.toLong(), t.availableQty.toLong(), t.unitCost, t.colorHex)

    private fun updateBoothRow(b: Booth) =
        q.updateBooth(b.name, b.widthCm.toLong(), b.depthCm.toLong(), b.gridCm.toLong(), b.entranceSide.name,
            b.entranceOffset.toLong(), b.entranceWidth.toLong(), b.clearDepth.toLong(), b.id)

    private fun toBooth(r: BoothRow) = Booth(
        r.id, r.name, r.widthCm.toInt(), r.depthCm.toInt(), r.gridCm.toInt(), EntranceSide.valueOf(r.entranceSide),
        r.entranceOffset.toInt(), r.entranceWidth.toInt(), r.clearDepth.toInt(),
    )

    private fun toType(r: Equipment_type) = EquipmentType(
        r.id, r.boothId, r.name, Category.valueOf(r.category), r.widthCm.toInt(), r.depthCm.toInt(), r.availableQty.toInt(),
        r.unitCost, r.colorHex,
    )

    private fun toItem(r: Placed_item) =
        PlacedItem(r.id, r.boothId, r.typeId, r.x.toInt(), r.y.toInt(), r.rotation.toInt(), r.locked != 0L, r.note)

    private fun toVersion(r: Layout_version) =
        LayoutVersion(r.id, r.boothId, r.label, r.createdAt, decodeSnapshot(r.snapshot))
}
