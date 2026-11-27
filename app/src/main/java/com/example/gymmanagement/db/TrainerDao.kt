package com.example.gymmanagement.db

import androidx.room.*

@Dao
interface TrainerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(trainer: TrainerEntity): Long // Create

    @Query("SELECT * FROM trainers")
    fun getAllTrainers(): List<TrainerEntity> // Read

    @Query("SELECT * FROM trainers WHERE name = :name LIMIT 1")
    fun findByName(name: String): TrainerEntity? // Read по имени

    @Update
    fun update(trainer: TrainerEntity)

    @Delete
    fun delete(trainer: TrainerEntity)
}