package com.example.gymmanagement.db

import androidx.room.*

@Dao
interface MemberDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(member: GymMemberEntity): Long // Create

    @Transaction
    @Query("SELECT * FROM members")
    fun getAllMembersWithTrainer(): List<MemberWithTrainer> // Read со связью тренера

    @Update
    fun update(member: GymMemberEntity) // Update

    @Query("DELETE FROM members WHERE id = :memberId")
    fun deleteById(memberId: Long)

    @Query("DELETE FROM members")
    fun clearAll()
}