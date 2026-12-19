package com.example.yunzhangben.data.model

import androidx.room.Embedded

data class CategorySum(
    val categoryId: Long,
    val name: String,
    val icon: String,
    val total: Long
)

data class DailySum(
    val date: String,
    val total: Long
)

data class MonthSummary(
    val expense: Long,
    val income: Long
)

data class BillRow(
    @Embedded val bill: Bill,
    val categoryName: String,
    val categoryIcon: String,
    val categoryType: Int
)
