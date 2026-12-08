package com.financas.app.data.repository

import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.ui.fakes.FakeCategoryDao
import com.financas.app.ui.fakes.FakeTransactionDao
import com.financas.app.ui.fakes.FakeTripDao
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripBackupTest {

    private val serializer = BackupSerializer()

    private val tripA = TripEntity(
        id = "trip-a", name = "Viagem A", emoji = "✈️", startEpochDay = 20_680, endEpochDay = 20_686,
        budgetCents = 150_000, createdEpochDay = 20_700
    )

    private fun tx(id: Long, merchant: String, cents: Long, day: Long, trip: String? = null) = TransactionEntity(
        id = id, type = "EXPENSE", amountCents = cents, yearMonth = 202608, epochDay = day,
        categoryId = "exp_travel_food", contextTag = "FERIAS", merchant = merchant, paymentMethod = "CARD", tripId = trip
    )

    @Test
    fun export_thenImport_keepsTripsAndLinks() {
        val json = serializer.exportToJson(
            categories = emptyList(),
            transactions = listOf(tx(1, "Bilhete museu", 4_000, 20_681, "trip-a"), tx(2, "Gasóleo", 3_000, 20_690)),
            trips = listOf(tripA)
        )

        val data = serializer.importFromJson(json)

        assertEquals(listOf(tripA), data.trips)
        assertEquals("trip-a", data.transactions.single { it.id == 1L }.tripId)
        assertNull(data.transactions.single { it.id == 2L }.tripId)
    }

    @Test
    fun oldBackupWithoutTrips_stillImports() {
        val json = serializer.exportToJson(categories = emptyList(), transactions = listOf(tx(1, "Café", 120, 20_600)))
            .replace(Regex(",\\s*\"trips\": \\[\\s*\\]"), "")

        val data = serializer.importFromJson(json)

        assertTrue(data.trips.isEmpty())
        assertNull(data.transactions.single().tripId)
    }

    @Test
    fun restore_linksExistingDuplicates_withoutCreatingCopies() = runTest {
        val existing = tx(10, "Bilhete museu", 4_000, 20_681)
        val alreadyElsewhere = tx(11, "Bilhete comboio", 1_200, 20_681, trip = "trip-other")
        val transactionDao = FakeTransactionDao(listOf(existing, alreadyElsewhere))
        val tripDao = FakeTripDao(transactionDao)
        val incoming = listOf(
            existing.copy(tripId = "trip-a"),
            alreadyElsewhere.copy(tripId = "trip-a"),
            tx(0, "Almoço", 2_000, 20_684, "trip-a")
        )

        val result = serializer.restoreBackup(
            BackupData(version = 3, categories = emptyList(), transactions = incoming, trips = listOf(tripA)),
            FakeCategoryDao(), transactionDao, tripDao = tripDao
        )

        val all = transactionDao.getAllSync()
        assertEquals(1, result.tripsImported)
        assertEquals(1, result.tripLinksRestored)
        assertEquals(1, result.transactionsImported)
        assertEquals(2, result.transactionsSkipped)
        assertEquals(3, all.size)
        assertEquals("trip-a", all.single { it.id == 10L }.tripId)
        assertEquals("trip-other", all.single { it.id == 11L }.tripId)
        assertEquals("trip-a", all.single { it.merchant == "Almoço" }.tripId)
        assertEquals(listOf(tripA), tripDao.getAllSync())
    }

    @Test
    fun restore_dropsLinksToUnknownTrips() = runTest {
        val existing = tx(10, "Museu", 4_000, 20_681)
        val transactionDao = FakeTransactionDao(listOf(existing))
        val tripDao = FakeTripDao(transactionDao)

        val result = serializer.restoreBackup(
            BackupData(
                version = 3, categories = emptyList(),
                transactions = listOf(existing.copy(tripId = "ghost"), tx(0, "Novo", 100, 20_682, "ghost"))
            ),
            FakeCategoryDao(), transactionDao, tripDao = tripDao
        )

        assertEquals(0, result.tripLinksRestored)
        assertTrue(transactionDao.getAllSync().all { it.tripId == null })
    }

    @Test
    fun restore_withoutTripDao_ignoresTripData() = runTest {
        val transactionDao = FakeTransactionDao()

        val result = serializer.restoreBackup(
            BackupData(version = 3, categories = emptyList(), transactions = listOf(tx(0, "Novo", 100, 20_682, "trip-a")), trips = listOf(tripA)),
            FakeCategoryDao(), transactionDao
        )

        assertEquals(0, result.tripsImported)
        assertNull(transactionDao.getAllSync().single().tripId)
    }

    @Test
    fun sanitizer_rejectsBadTripsAndBadTripIds() {
        val bad = listOf(
            tripA.copy(id = " "),
            tripA.copy(id = "a", startEpochDay = 200, endEpochDay = 100),
            tripA.copy(id = "b", budgetCents = -1),
            tripA.copy(id = "c", startEpochDay = -5),
            tripA.copy(id = "d", createdEpochDay = 999_999)
        )
        val good = tripA.copy(id = "ok", name = "   ", emoji = "")
        val data = BackupData(
            version = 3, categories = emptyList(),
            transactions = listOf(tx(1, "x", 100, 20_000, "x".repeat(200))),
            trips = bad + good
        )

        val sanitized = BackupSanitizer.sanitize(data)

        assertEquals(listOf("ok"), sanitized.data.trips.map { it.id })
        assertEquals("Viagem", sanitized.data.trips.single().name)
        assertEquals("✈️", sanitized.data.trips.single().emoji)
        assertNull(sanitized.data.transactions.single().tripId)
        assertEquals(5, sanitized.droppedRecords)
    }

    @Test
    fun deleteTrip_unlinksButKeepsTransactions() = runTest {
        val transactionDao = FakeTransactionDao(listOf(tx(1, "Museu", 4_000, 20_681, "trip-a"), tx(2, "Bus", 2_700, 20_682, "trip-a")))
        val tripDao = FakeTripDao(transactionDao, listOf(tripA))

        tripDao.setTripTransactions("trip-a", add = emptyList(), remove = listOf(2L))
        assertNull(transactionDao.getAllSync().single { it.id == 2L }.tripId)

        tripDao.deleteTrip("trip-a")

        assertTrue(tripDao.getAllSync().isEmpty())
        assertEquals(2, transactionDao.getAllSync().size)
        assertTrue(transactionDao.getAllSync().all { it.tripId == null })
    }
}
