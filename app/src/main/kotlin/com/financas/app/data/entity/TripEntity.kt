package com.financas.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val emoji: String = "✈️",
    val startEpochDay: Long? = null,
    val endEpochDay: Long? = null,
    val budgetCents: Long? = null,
    val archived: Boolean = false,
    val createdEpochDay: Long
)
