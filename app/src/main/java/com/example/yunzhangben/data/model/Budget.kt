package com.example.yunzhangben.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "budget")
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val month: String,
    val totalAmount: Long,
    val categoryId: Long? = null
)
