package com.lqanh.exhibitionboothlayoutdesigner.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.lqanh.exhibitionboothlayoutdesigner.db.AppDatabase
import com.lqanh.exhibitionboothlayoutdesigner.domain.Booth
import com.lqanh.exhibitionboothlayoutdesigner.domain.Category
import com.lqanh.exhibitionboothlayoutdesigner.domain.EntranceSide
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoothRepositoryTest {
    private val booth = Booth(
        name = "T", widthCm = 600, depthCm = 400, gridCm = 50,
        entranceSide = EntranceSide.BOTTOM, entranceOffset = 5, entranceWidth = 2, clearDepth = 2,
    )

    private fun repo(): BoothRepository {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties().apply { put("foreign_keys", "true") })
        AppDatabase.Schema.create(driver)
        return BoothRepository(AppDatabase(driver))
    }

    private suspend fun BoothRepository.typeId(boothId: Long, c: Category) =
        types(boothId).first().first { it.category == c }.id

    @Test fun createBoothSeedsCatalog() = runTest {
        val r = repo()
        val id = r.createBooth(booth)
        assertEquals(5, r.types(id).first().size)
        assertEquals("T", r.booth(id).first()!!.name)
    }

    @Test fun itemsPersistAndMove() = runTest {
        val r = repo()
        val b = r.createBooth(booth)
        val item = r.addItem(b, r.typeId(b, Category.TABLE), 0, 0)
        r.moveItem(item, 4, 2)
        r.rotateItem(item)
        val placed = r.items(b).first().single()
        assertEquals(4, placed.x); assertEquals(2, placed.y); assertEquals(90, placed.rotation)
    }

    @Test fun deleteTypeCascades() = runTest {
        val r = repo()
        val b = r.createBooth(booth)
        val table = r.typeId(b, Category.TABLE)
        r.addItem(b, table, 0, 0)
        r.setInstalled(b, table, 1)
        r.deleteType(table)
        assertTrue(r.items(b).first().isEmpty())
        assertTrue(r.installed(b).first().isEmpty())
    }

    @Test fun negativeInstalledClamped() = runTest {
        val r = repo()
        val b = r.createBooth(booth)
        val t = r.typeId(b, Category.TABLE)
        r.setInstalled(b, t, -3)
        assertEquals(0, r.installed(b).first()[t])
    }

    @Test fun restoreReplacesLayoutKeepsProgress() = runTest {
        val r = repo()
        val b = r.createBooth(booth)
        val t = r.typeId(b, Category.TABLE)
        r.addItem(b, t, 0, 0); r.addItem(b, t, 3, 0)
        r.setInstalled(b, t, 2)
        val v = r.saveVersion(b, "V1", 1000L)
        r.addItem(b, t, 6, 0)
        r.restoreVersion(v)
        assertEquals(2, r.items(b).first().size)
        assertEquals(2, r.installed(b).first()[t])
        assertEquals("V1", r.versions(b).first().single().label)
    }

    @Test fun restoreSkipsDeletedType() = runTest {
        val r = repo()
        val b = r.createBooth(booth)
        val table = r.typeId(b, Category.TABLE)
        val chair = r.typeId(b, Category.CHAIR)
        r.addItem(b, table, 0, 0); r.addItem(b, chair, 4, 0)
        val v = r.saveVersion(b, "V1", 1000L)
        r.deleteType(chair)
        r.restoreVersion(v)
        assertEquals(table, r.items(b).first().single().typeId)
    }

    @Test fun restoreRestoresBoothConfig() = runTest {
        val r = repo()
        val b = r.createBooth(booth)
        val v = r.saveVersion(b, "V1", 1000L)
        r.updateBooth(r.booth(b).first()!!.copy(widthCm = 800))
        r.restoreVersion(v)
        assertEquals(600, r.booth(b).first()!!.widthCm)
    }

    @Test fun deleteBoothCascades() = runTest {
        val r = repo()
        val b = r.createBooth(booth)
        r.addItem(b, r.typeId(b, Category.TABLE), 0, 0)
        r.deleteBooth(b)
        assertTrue(r.booths().first().isEmpty())
        assertTrue(r.items(b).first().isEmpty())
    }

    @Test fun replaceItemsRestoresLayoutWithSameIds() = runTest {
        val r = repo()
        val b = r.createBooth(booth)
        val t = r.typeId(b, Category.TABLE)
        val first = r.addItem(b, t, 0, 0)
        val before = r.items(b).first()
        r.moveItem(first, 4, 4)
        r.addItem(b, t, 2, 2)
        r.replaceItems(b, before)
        assertEquals(before, r.items(b).first())
        // a later add must not reuse an id that undo may bring back
        val next = r.addItem(b, t, 6, 0)
        assertTrue(next > first)
    }
}
