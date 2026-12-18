package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "active_life")
data class ActiveLifeEntity(
    @PrimaryKey val slotId: Int = 1,
    val lifeId: String,
    val stateJson: String,
    val updatedAtMs: Long
)

@Entity(
    tableName = "time_snapshots",
    primaryKeys = ["lifeId", "ageMonths"]
)
data class TimeSnapshotEntity(
    val lifeId: String,
    val ageMonths: Int,
    val ageLabel: String,
    val netWorth: Double,
    val careerTitle: String,
    val health: Int,
    val happiness: Int,
    val stateJson: String
)

@Entity(tableName = "legacy_hall")
data class LegacyEntity(
    @PrimaryKey val lifeId: String,
    val summaryJson: String,
    val createdAtMs: Long
)
