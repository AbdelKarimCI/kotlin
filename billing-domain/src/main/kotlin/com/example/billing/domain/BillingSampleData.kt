package com.example.billing.domain

import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking

object BillingSampleData {

    fun snapshot(): BillingSnapshot {
        val clients = sampleClients()
        val products = sampleProducts()
        val invoices = sampleInvoices(clients, products)
        val details = invoices.flatMap { it.details }
        return BillingSnapshot(clients, products, invoices, details)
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

    private fun sampleInvoices(clients: List<Client>, products: List<Product>): List<Invoice> {
        val issueDate = LocalDate.now().minusDays(7)
        val dueDate = issueDate.plusDays(30)
        val firstClient = clients[0]
        val secondClient = clients[1]

        val invoice1Details = listOf(
            InvoiceDetail(
                lineId = UUID.randomUUID().toString(),
                invoiceId = "",
                productId = products[0].id,
                quantity = 2,
                unitPrice = products[0].unitPrice,
                discount = 0.0,
                vatRate = products[0].vatRate
            ),
            InvoiceDetail(
                lineId = UUID.randomUUID().toString(),
                invoiceId = "",
                productId = products[1].id,
                quantity = 1,
                unitPrice = products[1].unitPrice,
                discount = 0.1,
                vatRate = products[1].vatRate
            )
        )

        val invoice2Details = listOf(
            InvoiceDetail(
                lineId = UUID.randomUUID().toString(),
                invoiceId = "",
                productId = products[2].id,
                quantity = 1,
                unitPrice = products[2].unitPrice,
                discount = 0.0,
                vatRate = products[2].vatRate
            )
        )

        val invoice1 = Invoice(
            id = UUID.randomUUID().toString(),
            clientId = firstClient.id,
            issuedOn = issueDate.toString(),
            dueOn = dueDate.toString(),
            status = InvoiceStatus.SENT,
            details = invoice1Details,
            notes = "Renouvellement annuel"
        )

        val invoice2 = Invoice(
            id = UUID.randomUUID().toString(),
            clientId = secondClient.id,
            issuedOn = issueDate.minusDays(14).toString(),
            dueOn = dueDate.minusDays(14).toString(),
            status = InvoiceStatus.PAID,
            details = invoice2Details,
            notes = "Formation réalisée le mois dernier"
        )

        val repository = InMemoryBillingRepository(
            BillingSnapshot(clients, products, emptyList(), emptyList())
        )

        // Normalise totals using repository logic
        return listOf(
            repository.run { kotlinx.coroutines.runBlocking { upsertInvoice(invoice1) } },
            repository.run { kotlinx.coroutines.runBlocking { upsertInvoice(invoice2) } }
        )
    }
}
