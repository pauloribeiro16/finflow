package com.financas.app.data.seed

import com.financas.app.data.db.TransactionDao
import com.financas.app.data.db.TripDao
import com.financas.app.data.entity.TransactionEntity
import com.financas.app.data.entity.TripEntity
import com.financas.app.data.prefs.UserProfileStore
import java.time.LocalDate

object DemoTripSeeder {
    private const val ID_PREFIX = "demo-trip-"
    private val MARKED = setOf("PT", "ES", "GB", "MX", "AU")

    private class Plan(
        val key: String,
        val name: String,
        val flags: String,
        val startOffset: Long,
        val days: Int,
        val budgetEuros: Long?,
        val flightEuros: Long,
        val hotelEuros: Long,
        val mealEuros: Long,
        val activities: List<Pair<String, Long>>
    ) {
        val flightName = "Voo para $name"
    }

    private val plans = listOf(
        Plan("viena", "Viena e Budapeste", "🇦🇹🇭🇺", -3, 7, 950, 168, 392, 26, listOf("Concerto de valsas" to 48, "Termas de Budapeste" to 32, "Mercado de Natal" to 21)),
        Plan("japao", "Tóquio e Quioto", "🇯🇵", 95, 14, 3200, 890, 1040, 28, emptyList()),
        Plan("nova-iorque", "Nova Iorque", "🇺🇸", -75, 7, 2200, 540, 980, 42, listOf("Miradouro" to 41, "Musical" to 118, "Museu de arte" to 28, "Passeio de barco" to 32)),
        Plan("islandia", "Volta à Islândia", "🇮🇸", -190, 8, 1900, 310, 820, 38, listOf("Lagoa termal" to 74, "Caminhada no glaciar" to 105, "Aluguer de carro" to 360)),
        Plan("marrocos", "Marraquexe", "🇲🇦", -260, 5, 600, 96, 210, 17, listOf("Noite no deserto" to 85, "Jardins" to 15, "Aula de cozinha" to 38)),
        Plan("rio", "Rio de Janeiro", "🇧🇷", -330, 10, 2000, 720, 610, 24, listOf("Teleférico" to 34, "Aula de surf" to 40, "Roda de samba" to 18, "Trilho guiado" to 29)),
        Plan("roma", "Roma", "🇮🇹", -420, 4, 550, 88, 264, 31, listOf("Coliseu" to 24, "Museus" to 27)),
        Plan("cabo-verde", "Ilha do Sal", "🇨🇻", -500, 7, 900, 285, 420, 19, listOf("Mergulho" to 65, "Volta à ilha" to 35)),
        Plan("grecia", "Atenas e ilhas", "🇬🇷", -580, 9, 1300, 175, 540, 27, listOf("Barco entre ilhas" to 78, "Acrópole" to 20, "Aluguer de mota" to 55)),
        Plan("tailandia", "Tailândia", "🇹🇭", -700, 15, 2100, 760, 480, 14, listOf("Aula de cozinha" to 28, "Passeio às ilhas" to 45, "Massagem" to 12, "Comboio noturno" to 31))
    )

    suspend fun seedIfMissing(tripDao: TripDao, transactionDao: TransactionDao, userProfileStore: UserProfileStore? = null, today: LocalDate = LocalDate.now()) {
        val flightNames = plans.map { it.flightName }.toSet()
        if (tripDao.getAllSync().any { it.id.startsWith(ID_PREFIX) }) return
        if (transactionDao.getAllSync().any { it.merchant in flightNames }) return
        userProfileStore?.setVisitedCountries(MARKED)
        plans.forEach { plan ->
            val start = today.plusDays(plan.startOffset)
            tripDao.upsert(
                TripEntity(
                    id = ID_PREFIX + plan.key,
                    name = plan.name,
                    emoji = plan.flags,
                    startEpochDay = start.toEpochDay(),
                    endEpochDay = start.plusDays(plan.days - 1L).toEpochDay(),
                    budgetCents = plan.budgetEuros?.let { it * 100 },
                    createdEpochDay = today.toEpochDay()
                )
            )
        }
        transactionDao.insertAll(plans.flatMap { expensesOf(it, today) })
    }

    suspend fun reset(tripDao: TripDao, transactionDao: TransactionDao, userProfileStore: UserProfileStore? = null, today: LocalDate = LocalDate.now()) {
        tripDao.getAllSync().forEach { tripDao.deleteTrip(it.id) }
        seedIfMissing(tripDao, transactionDao, userProfileStore, today)
    }

    private fun expensesOf(plan: Plan, today: LocalDate): List<TransactionEntity> {
        val start = today.plusDays(plan.startOffset)
        fun expense(day: LocalDate, category: String, merchant: String, cents: Long) = TransactionEntity(
            type = "EXPENSE",
            amountCents = cents,
            yearMonth = day.year * 100 + day.monthValue,
            epochDay = day.toEpochDay(),
            categoryId = category,
            contextTag = "FERIAS",
            merchant = merchant,
            paymentMethod = "CARD",
            tripId = ID_PREFIX + plan.key
        )
        val booked = minOf(start.minusDays(45), today.minusDays(6))
        val prepaid = listOf(
            expense(booked, "exp_travel_flights", plan.flightName, plan.flightEuros * 100),
            expense(booked.plusDays(5), "exp_travel_lodging", "Alojamento, ${plan.name}", plan.hotelEuros * 100)
        )
        val daily = (0 until plan.days).flatMap { index ->
            val day = start.plusDays(index.toLong())
            val swing = 80L + (index * 37L) % 55L
            listOfNotNull(
                expense(day, "exp_food_restaurant", "Jantar, ${plan.name}", plan.mealEuros * swing),
                expense(day, "exp_food_cafe", "Café Central", 320L + (index * 90L) % 400L),
                if (index % 2 == 0) expense(day, "exp_transport_public", "Transportes locais", 450L + index * 60L) else null,
                plan.activities.getOrNull(index / 2)?.takeIf { index % 2 == 1 }?.let { (name, euros) -> expense(day, "exp_travel_activities", name, euros * 100) }
            )
        }
        val souvenirs = expense(start.plusDays(plan.days - 1L), "exp_shopping_gifts", "Lembranças", 1800L + plan.days * 150L)
        return (prepaid + daily + souvenirs).filter { it.epochDay <= today.toEpochDay() }
    }
}
