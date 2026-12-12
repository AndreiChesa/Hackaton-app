package com.example.wellness_phone.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "interests")
data class InterestEntity(
    @PrimaryKey val id: String,
    val name: String,
    val enabled: Boolean,
    val sortOrder: Int,
)

@Entity(tableName = "onboarding_state")
data class OnboardingStateEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val completed: Boolean,
) {
    companion object {
        const val SINGLETON_ID = 0
    }
}
