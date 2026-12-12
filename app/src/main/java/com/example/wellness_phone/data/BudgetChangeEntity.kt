package com.example.wellness_phone.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class BudgetChangeStatus { PROPOSED, ACCEPTED, DECLINED }

// previousMinutes is null when no budget was set yet. decidedAtMillis stays null while PROPOSED.
@Entity(tableName = "budget_changes")
data class BudgetChangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "previous_minutes") val previousMinutes: Int?,
    @ColumnInfo(name = "proposed_minutes") val proposedMinutes: Int,
    val status: BudgetChangeStatus = BudgetChangeStatus.PROPOSED,
    @ColumnInfo(name = "proposed_at_millis") val proposedAtMillis: Long,
    @ColumnInfo(name = "decided_at_millis") val decidedAtMillis: Long? = null,
)
