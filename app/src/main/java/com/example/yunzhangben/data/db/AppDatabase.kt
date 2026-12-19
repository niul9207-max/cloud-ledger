package com.example.yunzhangben.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.model.Budget
import com.example.yunzhangben.data.model.Category
import com.example.yunzhangben.data.model.DefaultCategories

@Database(
    entities = [Bill::class, Category::class, Budget::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun billDao(): BillDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        const val NAME = "yunzhangben.db"

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, NAME)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        seedCategories(db)
                    }
                })
                .build()

        fun seedCategories(db: SupportSQLiteDatabase) {
            DefaultCategories.list.forEach { c ->
                db.execSQL(
                    "INSERT INTO category (id, name, icon, type) VALUES (?, ?, ?, ?)",
                    arrayOf(c.id, c.name, c.icon, c.type)
                )
            }
        }
    }
}
