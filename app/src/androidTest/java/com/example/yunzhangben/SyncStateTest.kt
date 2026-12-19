package com.example.yunzhangben

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.yunzhangben.data.db.AppDatabase
import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.model.DefaultCategories
import com.example.yunzhangben.data.model.SyncState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SyncStateTest {

    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        runBlocking { db.categoryDao().insertAll(DefaultCategories.list) }
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun failedBillStaysInRetryQueue() = runBlocking {
        val dao = db.billDao()
        val id = dao.insert(Bill(amount = 100, categoryId = 1, date = "2026-12-02"))
        dao.updateSyncState(id, SyncState.FAILED)

        assertEquals(1, dao.listForUpload().size)
        assertEquals(1, dao.countUnsynced())

        dao.markSynced(id, "cloud-1", 1L)
        assertEquals(0, dao.listForUpload().size)
        assertEquals(0, dao.countUnsynced())
    }

    @Test
    fun softDeleteBecomesTombstone() = runBlocking {
        val dao = db.billDao()
        val id = dao.insert(Bill(amount = 100, categoryId = 1, date = "2026-12-02"))
        dao.markSynced(id, "cloud-1")

        dao.deleteSoft(id, 1L)
        assertEquals(1, dao.listPendingTombstones().size)
        assertTrue(dao.listForUpload().isEmpty())
        assertEquals(0, dao.countUnsynced())
    }
}
