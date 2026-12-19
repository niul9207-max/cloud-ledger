package com.example.yunzhangben

import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.yunzhangben.data.db.AppDatabase
import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.model.DefaultCategories
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PagingTest {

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
    fun thousandBillsPaginateInBatches() = runBlocking {
        val dao = db.billDao()
        repeat(1000) { i ->
            dao.insert(Bill(amount = i.toLong() + 1, categoryId = 1, date = "2026-12-01"))
        }

        val source = dao.pagingByMonth("2026-12%", null, null)
        val started = System.nanoTime()
        val first = source.load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
        val costMs = (System.nanoTime() - started) / 1_000_000

        assertEquals(20, first.data.size)
        assertTrue("first page took " + costMs + "ms", costMs < 1500)

        val second = source.load(
            PagingSource.LoadParams.Append(
                key = first.nextKey!!, loadSize = 20, placeholdersEnabled = false
            )
        ) as PagingSource.LoadResult.Page
        assertEquals(20, second.data.size)
    }
}
