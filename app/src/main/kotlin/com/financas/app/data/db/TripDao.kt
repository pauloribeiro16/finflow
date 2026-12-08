package com.financas.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.financas.app.data.entity.TripEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {

    @Query("SELECT * FROM trips ORDER BY COALESCE(startEpochDay, createdEpochDay) DESC, name ASC")
    fun getAll(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips ORDER BY COALESCE(startEpochDay, createdEpochDay) DESC, name ASC")
    suspend fun getAllSync(): List<TripEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(trip: TripEntity)

    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun deleteRow(id: String)

    @Query("UPDATE transactions SET tripId = NULL WHERE tripId = :tripId")
    suspend fun unlinkAllFrom(tripId: String)

    @Query("UPDATE transactions SET tripId = :tripId WHERE id IN (:transactionIds)")
    suspend fun linkTransactions(tripId: String, transactionIds: List<Long>)

    @Query("UPDATE transactions SET tripId = NULL WHERE tripId = :tripId AND id IN (:transactionIds)")
    suspend fun unlinkTransactions(tripId: String, transactionIds: List<Long>)

    @Transaction
    suspend fun deleteTrip(id: String) {
        unlinkAllFrom(id)
        deleteRow(id)
    }

    @Transaction
    suspend fun setTripTransactions(tripId: String, add: List<Long>, remove: List<Long>) {
        if (remove.isNotEmpty()) unlinkTransactions(tripId, remove)
        if (add.isNotEmpty()) linkTransactions(tripId, add)
    }
}
