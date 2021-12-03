package com.example.billing.console

import com.example.billing.domain.BillingService
import com.example.billing.domain.InvoiceStatus
import com.example.billing.domain.NewInvoiceLine
import kotlinx.cli.ArgParser
import kotlinx.cli.ArgType
import kotlinx.cli.default
import kotlinx.cli.multiple
import kotlinx.cli.option
import kotlinx.cli.required
import kotlinx.cli.subcommands
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun main(args: Array<String>) {
    val parser = ArgParser("billing-cli")
    val service = BillingService()

    parser.subcommands(
        ClientsCommand(service),
        ProductsCommand(service),
        InvoicesCommand(service),
        CreateInvoiceCommand(service),
        SummaryCommand(service)
    )

    if (args.isEmpty()) {
        println(
            """
            |Billing CLI - exemples :
            |  ./gradlew :billing-console:run --args="clients"
            |  ./gradlew :billing-console:run --args="products"
            |  ./gradlew :billing-console:run --args="create-invoice --client <ID> --line <productId>:<qty> --issue 2021-12-02 --due 2021-12-31"
            """.trimMargin()
        )
    } else {
        parser.parse(args)
    }
}

private class ClientsCommand(
    private val service: BillingService
) : kotlinx.cli.Subcommand("clients", "Liste les clients disponibles") {
    override fun execute() = runBlocking {
        val clients = service.listClients()
        if (clients.isEmpty()) {
            println("Aucun client.")
        } else {
            println("Clients :")
            clients.forEach { client ->
                println(" - ${client.id} | ${client.fullName} | ${client.email}")
            }
        }
    }
}

private class ProductsCommand(
    private val service: BillingService
) : kotlinx.cli.Subcommand("products", "Liste les produits disponibles") {
    override fun execute() = runBlocking {
        val products = service.listProducts()
        if (products.isEmpty()) {
            println("Aucun produit.")
        } else {
            println("Produits :")
            products.forEach { product ->
                println(" - ${product.id} | ${product.name} | ${product.unitPrice} ${product.currency}")
            }
        }
    }
}

private class InvoicesCommand(
    private val service: BillingService
) : kotlinx.cli.Subcommand("invoices", "Liste les factures avec leur client") {
    override fun execute() = runBlocking {
        val invoices = service.listInvoices()
        if (invoices.isEmpty()) {
            println("Aucune facture.")
        } else {
            println("Factures :")
            invoices.forEach { (invoice, client) ->
                println(" - ${invoice.id} | client=${client.fullName} | total=${invoice.totalIncludingVat} ${invoice.currency} | statut=${invoice.status}")
            }
        }
    }
}

private class SummaryCommand(
    private val service: BillingService
) : kotlinx.cli.Subcommand("summary", "Affiche le nombre de factures par statut") {
    override fun execute() = runBlocking {
        val summary = service.invoiceSummary()
        if (summary.isEmpty()) {
            println("Pas de factures à résumer.")
        } else {
            println("Résumé par statut :")
            summary.forEach { item ->
                println(" - ${item.status}: ${item.count} factures pour ${item.totalIncludingVat} EUR")
            }
        }
    }
}

private class CreateInvoiceCommand(
    private val service: BillingService
) : kotlinx.cli.Subcommand("create-invoice", "Crée une facture simple pour un client") {

    private val clientId by option(ArgType.String, fullName = "client", description = "Identifiant client").required()
    private val status by option(
        ArgType.Choice(enumValues<InvoiceStatus>().toList()),
        fullName = "status",
        description = "Statut de la facture"
    ).default(InvoiceStatus.DRAFT)
    private val issueDate by option(ArgType.String, fullName = "issue", description = "Date d'émission (YYYY-MM-DD)")
        .default(LocalDate.now().toString())
    private val dueDate by option(ArgType.String, fullName = "due", description = "Date d'échéance (YYYY-MM-DD)")
        .default(LocalDate.now().plusDays(30).toString())
    private val notes by option(ArgType.String, fullName = "notes", description = "Notes libres")
    private val line by option(
        ArgType.String,
        shortName = "l",
        fullName = "line",
        description = "Ligne au format produitId:quantite[:remise]"
    ).multiple()

    override fun execute() = runBlocking {
        val selectedLines = if (line.isEmpty()) {
            println("Aucune ligne fournie. Exemple: --line produitId:2:0.1")
            return@runBlocking
        } else {
            line.map { parseLine(it) }
        }

        val invoice = service.createInvoice(
            clientId = clientId,
            lines = selectedLines,
            issuedOn = issueDate,
            dueOn = dueDate,
            status = status,
            notes = notes
        )

        val formatter = DateTimeFormatter.ISO_DATE
        println("Facture créée : ${invoice.invoice.id}")
        println(" Client : ${invoice.client.fullName}")
        println(" Statut : ${invoice.invoice.status}")
        println(" Emise le : ${LocalDate.parse(invoice.invoice.issuedOn, formatter)}")
        println(" Total TTC : ${invoice.invoice.totalIncludingVat} ${invoice.invoice.currency}")
        invoice.invoice.details.forEach { detail ->
            println("   - ${detail.productId} x${detail.quantity} -> ${detail.lineTotalIncludingVat} ${invoice.invoice.currency}")
        }
    }

    private suspend fun parseLine(raw: String): NewInvoiceLine {
        val tokens = raw.split(":")
        require(tokens.size in 2..3) {
            "Format de ligne invalide ($raw). Utiliser produitId:quantite[:remise]"
        }
        val productId = tokens[0]
        val quantity = tokens[1].toIntOrNull()?.takeIf { it > 0 }
            ?: error("Quantité invalide pour $raw")
        val discount = if (tokens.size == 3) tokens[2].toDoubleOrNull() ?: 0.0 else 0.0
        return NewInvoiceLine(productId = productId, quantity = quantity, discount = discount)
    }
}
