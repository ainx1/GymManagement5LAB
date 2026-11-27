package com.example.gymmanagement.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "members",
    foreignKeys = [
        ForeignKey(
            entity = TrainerEntity::class,
            parentColumns = ["id"],
            childColumns = ["trainerId"],
            onDelete = ForeignKey.Companion.SET_NULL // Если тренера удалят
        )
    ],
    indices = [Index(value = ["trainerId"])]
    // при удалении тренера чтоб бд не искала всех клиентов в бд, а по индексу
)

data class GymMemberEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fullName: String,
    val age: Int,
    val phone: String,
    val durationMonths: Int,
    val category: String,
    val discountPercent: Int,
    val totalPrice: Double,
    val branch: String,
    val trainerId: Long? = null
)