package com.example.yunzhangben.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "category")
data class Category(
    @PrimaryKey val id: Long,
    val name: String,
    val icon: String,
    val type: Int
)

object CategoryType {
    const val EXPENSE = 0
    const val INCOME = 1
}

object DefaultCategories {
    val list = listOf(
        Category(1, "餐饮", "🍜", CategoryType.EXPENSE),
        Category(2, "交通", "🚌", CategoryType.EXPENSE),
        Category(3, "购物", "🛍", CategoryType.EXPENSE),
        Category(4, "居住", "🏠", CategoryType.EXPENSE),
        Category(5, "娱乐", "🎮", CategoryType.EXPENSE),
        Category(6, "医疗", "💊", CategoryType.EXPENSE),
        Category(7, "学习", "📚", CategoryType.EXPENSE),
        Category(8, "其他", "📦", CategoryType.EXPENSE),
        Category(9, "工资", "💰", CategoryType.INCOME),
        Category(10, "奖金", "🎁", CategoryType.INCOME),
        Category(11, "理财", "📈", CategoryType.INCOME)
    )
}
