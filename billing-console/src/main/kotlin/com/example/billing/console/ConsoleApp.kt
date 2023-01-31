package com.example.billing.console

import com.example.billing.domain.BillingService
import com.example.billing.domain.Client
import com.example.billing.domain.Invoice
import com.example.billing.domain.InvoiceDetail
import com.example.billing.domain.InvoiceStatus
import com.example.billing.domain.NewInvoiceLine
import com.example.billing.domain.Product
import com.example.billing.domain.issueInvoice
import kotlinx.cli.ArgParser
import kotlinx.cli.ArgType
import kotlinx.cli.default
import kotlinx.cli.multiple
import kotlinx.cli.option
import kotlinx.cli.required
import kotlinx.cli.subcommands
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.enums.enumEntries

fun main(args: Array<String>) {
    val parser = ArgParser("billing-cli")
    val service = BillingService()

    parser.subcommands(
        ClientsCommand(service),
        ClientCrudCommand(service),
        ProductsCommand(service),
        ProductCrudCommand(service),
        InvoicesCommand(service),
        CreateInvoiceCommand(service),
        InvoiceUpdateCommand(service),
        InvoiceDeleteCommand(service),
        InvoiceDetailsCommand(service),
        InvoiceDetailCrudCommand(service),
        SummaryCommand(service)
    )

    if (args.isEmpty()) {
        println(
            """
            |Billing CLI - exemples :
            |  ./gradlew :billing-console:run --args="clients"
            |  ./gradlew :billing-console:run --args="products"
            |  ./gradlew :billing-console:run --args="create-invoice --client <ID> --line <productId>:<qty> --issue 2022-06-01 --due 2022-06-30"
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

private enum class ClientAction { CREATE, UPDATE, DELETE, SHOW }

private class ClientCrudCommand(
    private val service: BillingService
) : kotlinx.cli.Subcommand("client-crud", "Opérations CRUD sur un client") {

    private val action by option(
        ArgType.Choice(enumEntries<ClientAction>().toList()),
        fullName = "action",
        description = "Action à effectuer (${ClientAction.entries.joinToString { it.name.lowercase() }})"
    ).required()
    private val id by option(ArgType.String, fullName = "id", description = "Identifiant client")
    private val fullName by option(ArgType.String, fullName = "name", description = "Nom complet")
    private val email by option(ArgType.String, fullName = "email", description = "Adresse email")
    private val address by option(ArgType.String, fullName = "address", description = "Adresse postale")
    private val phone by option(ArgType.String, fullName = "phone", description = "Téléphone")
    private val notes by option(ArgType.String, fullName = "notes", description = "Notes internes")

    override fun execute() = runBlocking {
        when (action) {
            ClientAction.CREATE -> {
                val name = fullName ?: error("Nom complet requis (--name).")
                val mail = email ?: error("Email requis (--email).")
                val saved = service.saveClient(
                    Client(
                        id = id.orEmpty(),
                        fullName = name,
                        email = mail,
                        address = address,
                        phone = phone,
                        notes = notes
                    )
                )
                println("Client créé : ${saved.id} (${saved.fullName})")
            }
            ClientAction.UPDATE -> {
                val clientId = id ?: error("Identifiant requis (--id) pour la mise à jour.")
                val existing = service.getClient(clientId)
                    ?: error("Client $clientId introuvable.")
                val updated = existing.copy(
                    fullName = fullName ?: existing.fullName,
                    email = email ?: existing.email,
                    address = address ?: existing.address,
                    phone = phone ?: existing.phone,
                    notes = notes ?: existing.notes
                )
                service.saveClient(updated)
                println("Client mis à jour : ${updated.id} (${updated.fullName})")
            }
            ClientAction.DELETE -> {
                val clientId = id ?: error("Identifiant requis (--id) pour la suppression.")
                val deleted = service.removeClient(clientId)
                println(
                    if (deleted) "Client $clientId supprimé."
                    else "Client $clientId introuvable."
                )
            }
            ClientAction.SHOW -> {
                val clientId = id ?: error("Identifiant requis (--id).")
                val client = service.getClient(clientId)
                    ?: error("Client $clientId introuvable.")
                println(
                    """
                    |Client ${client.id}
                    | Nom    : ${client.fullName}
                    | Email  : ${client.email}
                    | Adresse: ${client.address ?: "-"}
                    | Téléphone: ${client.phone ?: "-"}
                    | Notes  : ${client.notes ?: "-"}
                    """.trimMargin()
                )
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

private enum class ProductAction { CREATE, UPDATE, DELETE, SHOW }

private class ProductCrudCommand(
    private val service: BillingService
) : kotlinx.cli.Subcommand("product-crud", "Opérations CRUD sur un produit") {

    private val action by option(
        ArgType.Choice(enumEntries<ProductAction>().toList()),
        fullName = "action",
        description = "Action (${ProductAction.entries.joinToString { it.name.lowercase() }})"
    ).required()
    private val id by option(ArgType.String, fullName = "id", description = "Identifiant produit")
    private val name by option(ArgType.String, fullName = "name", description = "Nom du produit")
    private val price by option(ArgType.Double, fullName = "price", description = "Prix unitaire")
    private val currencyOption by option(ArgType.String, fullName = "currency", description = "Devise")
    private val vatRateOption by option(ArgType.Double, fullName = "vat", description = "Taux de TVA")
    private val description by option(ArgType.String, fullName = "description", description = "Description")
    private val activeOption by option(ArgType.Boolean, fullName = "active", description = "Actif (true/false)")

    override fun execute() = runBlocking {
        when (action) {
            ProductAction.CREATE -> {
                val productName = name ?: error("Nom requis (--name).")
                val unitPrice = price ?: error("Prix requis (--price).")
                val saved = service.saveProduct(
                    Product(
                        id = id.orEmpty(),
                        name = productName,
                        unitPrice = unitPrice,
                        currency = currencyOption ?: "EUR",
                        vatRate = vatRateOption ?: 0.2,
                        description = description,
                        isActive = activeOption ?: true
                    )
                )
                println("Produit créé : ${saved.id} (${saved.name})")
            }
            ProductAction.UPDATE -> {
                val productId = id ?: error("Identifiant requis (--id) pour la mise à jour.")
                val existing = service.getProduct(productId)
                    ?: error("Produit $productId introuvable.")
                val updated = existing.copy(
                    name = name ?: existing.name,
                    unitPrice = price ?: existing.unitPrice,
                    currency = currencyOption ?: existing.currency,
                    vatRate = vatRateOption ?: existing.vatRate,
                    description = description ?: existing.description,
                    isActive = activeOption ?: existing.isActive
                )
                service.saveProduct(updated)
                println("Produit mis à jour : ${updated.id} (${updated.name})")
            }
            ProductAction.DELETE -> {
                val productId = id ?: error("Identifiant requis (--id) pour la suppression.")
                val deleted = service.removeProduct(productId)
                println(
                    if (deleted) "Produit $productId supprimé."
                    else "Produit $productId introuvable."
                )
            }
            ProductAction.SHOW -> {
                val productId = id ?: error("Identifiant requis (--id).")
                val product = service.getProduct(productId)
                    ?: error("Produit $productId introuvable.")
                println(
                    """
                    |Produit ${product.id}
                    | Nom     : ${product.name}
                    | Prix    : ${product.unitPrice} ${product.currency}
                    | TVA     : ${product.vatRate}
                    | Actif   : ${product.isActive}
                    | Description : ${product.description ?: "-"}
                    """.trimMargin()
                )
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

private class InvoiceUpdateCommand(
    private val service: BillingService
) : kotlinx.cli.Subcommand("invoice-update", "Met à jour les métadonnées d'une facture existante") {

    private val id by option(ArgType.String, fullName = "id", description = "Identifiant de la facture").required()
    private val status by option(
        ArgType.Choice(InvoiceStatus.entries.toList()),
        fullName = "status",
        description = "Nouveau statut (${InvoiceStatus.entries.joinToString { it.name }})"
    )
    private val currency by option(ArgType.String, fullName = "currency", description = "Nouvelle devise")
    private val issuedOn by option(ArgType.String, fullName = "issue", description = "Date d'émission (YYYY-MM-DD)")
    private val dueOn by option(ArgType.String, fullName = "due", description = "Date d'échéance (YYYY-MM-DD)")
    private val notes by option(ArgType.String, fullName = "notes", description = "Notes libres")

    override fun execute() = runBlocking {
        val existing = service.getInvoice(id)?.invoice ?: error("Facture $id introuvable.")
        val updated = existing.copy(
            status = status ?: existing.status,
            currency = currency ?: existing.currency,
            issuedOn = issuedOn ?: existing.issuedOn,
            dueOn = dueOn ?: existing.dueOn,
            notes = notes ?: existing.notes
        )
        val saved = service.saveInvoice(updated)
        println("Facture ${saved.invoice.id} mise à jour : statut ${saved.invoice.status}, devise ${saved.invoice.currency}")
    }
}

private class InvoiceDeleteCommand(
    private val service: BillingService
) : kotlinx.cli.Subcommand("invoice-delete", "Supprime une facture et ses détails") {

    private val id by option(ArgType.String, fullName = "id", description = "Identifiant de la facture").required()

    override fun execute() = runBlocking {
        val deleted = service.removeInvoice(id)
        println(if (deleted) "Facture $id supprimée." else "Facture $id introuvable.")
    }
}

private class InvoiceDetailsCommand(
    private val service: BillingService
) : kotlinx.cli.Subcommand("invoice-details", "Liste les détails de facture") {

    private val invoiceId by option(ArgType.String, fullName = "invoice", description = "Filtre par facture")

    override fun execute() = runBlocking {
        val details = service.listDetails(invoiceId)
        if (details.isEmpty()) {
            println("Aucune ligne trouvée.")
        } else {
            println("Détails :")
            details.forEach { detail ->
                println(
                    " - ${detail.lineId} | facture=${detail.invoiceId} | produit=${detail.productId} | qty=${detail.quantity} | total=${detail.lineTotalIncludingVat}"
                )
            }
        }
    }
}

private enum class DetailAction { CREATE, UPDATE, DELETE }

private class InvoiceDetailCrudCommand(
    private val service: BillingService
) : kotlinx.cli.Subcommand("detail-crud", "Opérations CRUD sur une ligne de facture") {

    private val action by option(
        ArgType.Choice(enumEntries<DetailAction>().toList()),
        fullName = "action",
        description = "Action (${DetailAction.entries.joinToString { it.name.lowercase() }})"
    ).required()
    private val lineId by option(ArgType.String, fullName = "line", description = "Identifiant de la ligne")
    private val invoiceId by option(ArgType.String, fullName = "invoice", description = "Identifiant de la facture")
    private val productId by option(ArgType.String, fullName = "product", description = "Produit concerné")
    private val quantity by option(ArgType.Int, fullName = "qty", description = "Quantité")
    private val unitPrice by option(ArgType.Double, fullName = "price", description = "Prix unitaire")
    private val discount by option(ArgType.Double, fullName = "discount", description = "Remise")
    private val vatRate by option(ArgType.Double, fullName = "vat", description = "TVA")

    override fun execute() = runBlocking {
        when (action) {
            DetailAction.CREATE -> {
                val invoice = invoiceId ?: error("Identifiant facture requis (--invoice).")
                val product = productId ?: error("Produit requis (--product).")
                val qty = quantity ?: error("Quantité requise (--qty).")
                val productRef = service.getProduct(product)
                    ?: error("Produit $product introuvable.")
                service.getInvoice(invoice) ?: error("Facture $invoice introuvable.")
                val saved = service.saveDetail(
                    InvoiceDetail(
                        lineId = lineId.orEmpty(),
                        invoiceId = invoice,
                        productId = product,
                        quantity = qty,
                        unitPrice = unitPrice ?: productRef.unitPrice,
                        discount = discount ?: 0.0,
                        vatRate = vatRate ?: productRef.vatRate
                    )
                )
                println("Ligne créée : ${saved.lineId} -> total ${saved.lineTotalIncludingVat}")
            }
            DetailAction.UPDATE -> {
                val id = lineId ?: error("Identifiant de ligne requis (--line).")
                val existing = service.getDetail(id) ?: error("Ligne $id introuvable.")
                val newProductId = productId ?: existing.productId
                val productRef = if (newProductId != existing.productId || unitPrice == null || vatRate == null) {
                    service.getProduct(newProductId) ?: error("Produit $newProductId introuvable.")
                } else {
                    null
                }
                val saved = service.saveDetail(
                    existing.copy(
                        invoiceId = invoiceId ?: existing.invoiceId,
                        productId = newProductId,
                        quantity = quantity ?: existing.quantity,
                        unitPrice = unitPrice ?: productRef?.unitPrice ?: existing.unitPrice,
                        discount = discount ?: existing.discount,
                        vatRate = vatRate ?: productRef?.vatRate ?: existing.vatRate
                    )
                )
                println("Ligne mise à jour : ${saved.lineId} -> total ${saved.lineTotalIncludingVat}")
            }
            DetailAction.DELETE -> {
                val id = lineId ?: error("Identifiant de ligne requis (--line).")
                val deleted = service.removeDetail(id)
                println(if (deleted) "Ligne $id supprimée." else "Ligne $id introuvable.")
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
) : kotlinx.cli.Subcommand("create-invoice", "Crée une facture pour un client") {

    private val clientId by option(ArgType.String, fullName = "client", description = "Identifiant client").required()
    private val status by option(
        ArgType.Choice(InvoiceStatus.entries.toList()),
        fullName = "status",
        description = "Statut de la facture"
    ).default(InvoiceStatus.DRAFT)
    private val currency by option(ArgType.String, fullName = "currency", description = "Code devise (ex: EUR)")
        .default("EUR")
    private val issueDate by option(ArgType.String, fullName = "issue", description = "Date d'émission (YYYY-MM-DD)")
        .default(today())
    private val dueDate by option(ArgType.String, fullName = "due", description = "Date d'échéance (YYYY-MM-DD)")
        .default(defaultDueDate())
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

        val invoice = with(service) {
            issueInvoice(clientId, currency = currency) {
                this.status = this@CreateInvoiceCommand.status
                issuedOn = issueDate
                dueOn = dueDate
                notes?.let(::note)
                selectedLines.forEach { entry ->
                    line(entry.productId, entry.quantity, entry.discount)
                }
            }
        }

        println("Facture cree : ${invoice.invoice.id}")
        println(" Client : ${invoice.client.fullName}")
        println(" Statut : ${invoice.invoice.status}")
        println(" Emise le : ${invoice.invoice.issuedOn}")
        println(" Echeance : ${invoice.invoice.dueOn}")
        println(" Total TTC : ${invoice.invoice.totalIncludingVat} ${invoice.invoice.currency}")
        invoice.invoice.details.forEach { detail ->
            println("   - ${detail.productId} x${detail.quantity} -> ${detail.lineTotalIncludingVat} ${invoice.invoice.currency}")
        }
    }

    private fun parseLine(raw: String): NewInvoiceLine {
        val tokens = raw.split(":")
        require(tokens.size in 2..3) {
            "Format de ligne invalide ($raw). Utiliser produitId:quantite[:remise]"
        }
        val productId = tokens[0]
        val quantity = tokens[1].toIntOrNull()?.takeIf { it > 0 }
            ?: error("Quantite invalide pour $raw")
        val discount = if (tokens.size == 3) tokens[2].toDoubleOrNull() ?: 0.0 else 0.0
        return NewInvoiceLine(productId = productId, quantity = quantity, discount = discount)
    }
}

private fun today(): String =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()

private fun defaultDueDate(): String =
    Clock.System.now()
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .date
        .plus(30, DateTimeUnit.DAY)
        .toString()
