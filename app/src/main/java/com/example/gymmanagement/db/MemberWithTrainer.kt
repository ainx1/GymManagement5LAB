package com.example.gymmanagement.db

import androidx.room.Embedded
import androidx.room.Relation
import com.example.gymmanagement.GymMember
// класс для склейки чтоб не было просто trainerId 1
data class MemberWithTrainer(
    @Embedded val member: GymMemberEntity,
    @Relation(
        parentColumn = "trainerId",
        entityColumn = "id"
    )
    val trainer: TrainerEntity?
) {
    fun toGymMember(): GymMember {
        val trainerName = if (trainer != null) "${trainer.name} (${trainer.specialization})" else "Не назначен"
        return GymMember(
            id = member.id,
            fullName = member.fullName,
            age = member.age,
            phone = member.phone,
            durationMonths = member.durationMonths,
            category = member.category,
            discountPercent = member.discountPercent,
            totalPrice = member.totalPrice,
            trainer = trainerName,
            branch = member.branch,
            trainerId = member.trainerId
        )
    }
}