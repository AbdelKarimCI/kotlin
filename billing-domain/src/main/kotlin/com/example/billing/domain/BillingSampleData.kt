package com.example.billing.domain

import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import java.util.UUID

object BillingSampleData {

    fun snapshot(): BillingSnapshot {
        val clients = sampleClients()
        val products = sampleProducts()
        val repository = InMemoryBillingRepository(
            BillingSnapshot(clients, products, emptyList(), emptyList())
        )
        val service = BillingService(repository)

        runBlocking {
            with(service) {
                issueInvoice(clients[0].id) {
                    status = InvoiceStatus.SENT
                    note("Renouvellement annuel")
                    issuedOn = sevenDaysAgo()
                    dueOn = thirtyDaysAfter(issuedOn)
                    line(productId = products[0].id, quantity = 2)
                    line(productId = products[1].id, quantity = 1, discount = 0.1)
                }
                    .onInvalid { error("Jeu de données invalide: ${it.reasons.joinToString()}") }
                    .onNotFound { error("Client ${clients[0].id} manquant dans les données d'exemple.") }

                issueInvoice(clients[1].id) {
                    status = InvoiceStatus.PAID
                    note("Formation realisee le mois dernier")
                    issuedOn = fourteenDaysAgo()
                    dueOn = thirtyDaysAfter(issuedOn)
                    line(productId = products[2].id, quantity = 1)
                }
                    .onInvalid { error("Jeu de données invalide: ${it.reasons.joinToString()}") }
                    .onNotFound { error("Client ${clients[1].id} manquant dans les données d'exemple.") }
            }
        }

        return repository.snapshot()
    }

    private fun sampleClients(): List<Client> = listOf(
        Client(
            id = UUID.randomUUID().toString(),
            fullName = "Alice Martin",
            email = "alice.martin@example.com",
            address = "10 rue des Lilas, 75000 Paris",
            phone = "+33 6 12 34 56 78"
        ),
        Client(
            id = UUID.randomUUID().toString(),
            fullName = "Bruno Lefevre",
            email = "bruno.lefevre@example.com",
            address = "5 avenue de Lyon, 69000 Lyon"
        ),
        Client(
            id = UUID.randomUUID().toString(),
            fullName = "Carla Lambert",
            email = "carla.lambert@example.com",
            address = "42 boulevard Saint-Germain, 75005 Paris"
        )
    )

    private fun sampleProducts(): List<Product> = listOf(
        Product(
            id = UUID.randomUUID().toString(),
            name = "Abonnement SaaS",
            unitPrice = 89.0,
            description = "Souscription mensuelle au service cloud"
        ),
        Product(
            id = UUID.randomUUID().toString(),
            name = "Pack d'intégration",
            unitPrice = 450.0,
            description = "Accompagnement de demarrage et paramétrage"
        ),
        Product(
            id = UUID.randomUUID().toString(),
            name = "Formation sur site",
            unitPrice = 950.0,
            description = "Journée de formation pour 5 personnes",
            vatRate = 0.1
        )
    )

    private fun sevenDaysAgo(): String = daysAgo(7)

    private fun fourteenDaysAgo(): String = daysAgo(14)

    private fun thirtyDaysAfter(start: String): String =
        start.asLocalDate().plus(30, DateTimeUnit.DAY).toString()

    private fun daysAgo(count: Int): String =
        Clock.System.now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date
            .minus(count, DateTimeUnit.DAY)
            .toString()

    private fun String.asLocalDate() = kotlinx.datetime.LocalDate.parse(this)
}
