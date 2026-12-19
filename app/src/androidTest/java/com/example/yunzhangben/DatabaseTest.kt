package com.example.yunzhangben

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.yunzhangben.data.db.AppDatabase
import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.model.DefaultCategories
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseTest {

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
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertAndQuery() = runBlocking {
        db.billDao().insert(Bill(amount = 1250L, categoryId = 1, date = "2026-12-01"))
        val list = db.billDao().observeRecent("2026-12%").first()
        assertEquals(1, list.size)
        assertEquals(1250L, list[0].bill.amount)
        assertEquals("餐饮", list[0].categoryName)
    }

    @Test
    fun monthSummarySplitsIncomeAndExpense() = runBlocking {
        val dao = db.billDao()
        dao.insert(Bill(amount = 3000L, categoryId = 1, date = "2026-12-01"))
        dao.insert(Bill(amount = 800000L, categoryId = 9, date = "2026-12-05"))
        val summary = dao.observeMonthSummary("2026-12%").first()
        assertEquals(3000L, summary.expense)
        assertEquals(800000L, summary.income)
    }
}
