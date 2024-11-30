package com.example.billing.console

import com.example.billing.domain.BillingResult
import com.example.billing.domain.BillingService
import com.example.billing.domain.Client
import com.example.billing.domain.Invoice
import com.example.billing.domain.InvoiceDetail
import com.example.billing.domain.InvoiceStatus
import com.example.billing.domain.InvoiceStatusChange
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

private fun printValidationErrors(errors: List<String>) {
    println("Erreurs :")
    errors.forEach { println(" - $it") }
}

private inline fun <T> BillingResult<T>.showCliOutcome(
    notFoundMessage: String,
    crossinline onSuccess: (T) -> Unit = {},
    noinline onDeleted: (() -> Unit)? = null
) {
    when (this) {
        is BillingResult.Success -> onSuccess(value)
        is BillingResult.Invalid -> printValidationErrors(reasons)
        BillingResult.NotFound -> println(notFoundMessage)
        BillingResult.Deleted -> onDeleted?.invoke() ?: println("Opération effectuée.")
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
                service.saveClient(
                    Client(
                        id = id.orEmpty(),
                        fullName = name,
                        email = mail,
                        address = address,
                        phone = phone,
                        notes = notes
                    )
                ).showCliOutcome("Impossible de créer le client.") { saved ->
                    println("Client créé : ${saved.id} (${saved.fullName})")
                }
            }
            ClientAction.UPDATE -> {
                val clientId = id ?: error("Identifiant requis (--id) pour la mise à jour.")
                var current: Client? = null
                service.getClient(clientId).showCliOutcome("Client $clientId introuvable.") { existing ->
                    current = existing
                }
                val base = current ?: return@runBlocking
                val updated = base.copy(
                    fullName = fullName ?: base.fullName,
                    email = email ?: base.email,
                    address = address ?: base.address,
                    phone = phone ?: base.phone,
                    notes = notes ?: base.notes
                )
                service.saveClient(updated).showCliOutcome("Client $clientId introuvable.") {
                    println("Client mis à jour : ${updated.id} (${updated.fullName})")
                }
            }
            ClientAction.DELETE -> {
                val clientId = id ?: error("Identifiant requis (--id) pour la suppression.")
                service.removeClient(clientId).showCliOutcome(
                    notFoundMessage = "Client $clientId introuvable.",
                    onDeleted = { println("Client $clientId supprimé.") }
                )
            }
            ClientAction.SHOW -> {
                val clientId = id ?: error("Identifiant requis (--id).")
                service.getClient(clientId).showCliOutcome("Client $clientId introuvable.") { client ->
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
                service.saveProduct(
                    Product(
                        id = id.orEmpty(),
                        name = productName,
                        unitPrice = unitPrice,
                        currency = currencyOption ?: "EUR",
                        vatRate = vatRateOption ?: 0.2,
                        description = description,
                        isActive = activeOption ?: true
                    )
                ).showCliOutcome("Impossible de créer le produit.") { saved ->
                    println("Produit créé : ${saved.id} (${saved.name})")
                }
            }
            ProductAction.UPDATE -> {
                val productId = id ?: error("Identifiant requis (--id) pour la mise à jour.")
                var current: Product? = null
                service.getProduct(productId).showCliOutcome("Produit $productId introuvable.") { existing ->
                    current = existing
                }
                val base = current ?: return@runBlocking
                val updated = base.copy(
                    name = name ?: base.name,
                    unitPrice = price ?: base.unitPrice,
                    currency = currencyOption ?: base.currency,
                    vatRate = vatRateOption ?: base.vatRate,
                    description = description ?: base.description,
                    isActive = activeOption ?: base.isActive
                )
                service.saveProduct(updated).showCliOutcome("Produit $productId introuvable.") {
                    println("Produit mis à jour : ${updated.id} (${updated.name})")
                }
            }
            ProductAction.DELETE -> {
                val productId = id ?: error("Identifiant requis (--id) pour la suppression.")
                service.removeProduct(productId).showCliOutcome(
                    notFoundMessage = "Produit $productId introuvable.",
                    onDeleted = { println("Produit $productId supprimé.") }
                )
            }
            ProductAction.SHOW -> {
                val productId = id ?: error("Identifiant requis (--id).")
                service.getProduct(productId).showCliOutcome("Produit $productId introuvable.") { product ->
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
        var current: Invoice? = null
        service.getInvoice(id).showCliOutcome("Facture $id introuvable.") { invoiceWithClient ->
            current = invoiceWithClient.invoice
        }
        val base = current ?: return@runBlocking
        val targetStatus = status
        if (targetStatus != null && currency == null && issuedOn == null && dueOn == null) {
            service.updateInvoiceStatus(id, InvoiceStatusChange(targetStatus, notes)).showCliOutcome(
                notFoundMessage = "Facture $id introuvable.",
                onSuccess = { saved ->
                    val noteSuffix = saved.invoice.notes?.let { " (note: $it)" }.orEmpty()
                    println("Facture ${saved.invoice.id} mise � jour: statut ${saved.invoice.status}$noteSuffix")
                }
            )
            return@runBlocking
        }
        val updated = base.copy(
            status = targetStatus ?: base.status,
            currency = currency ?: base.currency,
            issuedOn = issuedOn ?: base.issuedOn,
            dueOn = dueOn ?: base.dueOn,
            notes = notes ?: base.notes
        )
        service.saveInvoice(updated).showCliOutcome("Facture $id introuvable.") { saved ->
            println("Facture ${saved.invoice.id} mise à jour : statut ${saved.invoice.status}, devise ${saved.invoice.currency}")
        }
    }
}

private class InvoiceDeleteCommand(
    private val service: BillingService
) : kotlinx.cli.Subcommand("invoice-delete", "Supprime une facture et ses détails") {

    private val id by option(ArgType.String, fullName = "id", description = "Identifiant de la facture").required()

    override fun execute() = runBlocking {
        service.removeInvoice(id).showCliOutcome(
            notFoundMessage = "Facture $id introuvable.",
            onDeleted = { println("Facture $id supprimée.") }
        )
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
                service.saveDetail(
                    InvoiceDetail(
                        lineId = lineId.orEmpty(),
                        invoiceId = invoice,
                        productId = product,
                        quantity = qty,
                        unitPrice = unitPrice ?: 0.0,
                        discount = discount ?: 0.0,
                        vatRate = vatRate ?: 0.0
                    )
                ).showCliOutcome("Impossible de créer la ligne.") { saved ->
                    println("Ligne créée : ${saved.lineId} -> total ${saved.lineTotalIncludingVat}")
                }
            }
            DetailAction.UPDATE -> {
                val id = lineId ?: error("Identifiant de ligne requis (--line).")
                var current: InvoiceDetail? = null
                service.getDetail(id).showCliOutcome("Ligne $id introuvable.") { existing ->
                    current = existing
                }
                val base = current ?: return@runBlocking
                val newProductId = productId ?: base.productId
                val updated = base.copy(
                    invoiceId = invoiceId ?: base.invoiceId,
                    productId = newProductId,
                    quantity = quantity ?: base.quantity,
                    unitPrice = unitPrice ?: if (newProductId != base.productId) 0.0 else base.unitPrice,
                    discount = discount ?: base.discount,
                    vatRate = vatRate ?: if (newProductId != base.productId) 0.0 else base.vatRate
                )
                service.saveDetail(updated).showCliOutcome("Ligne $id introuvable.") { saved ->
                    println("Ligne mise à jour : ${saved.lineId} -> total ${saved.lineTotalIncludingVat}")
                }
            }
            DetailAction.DELETE -> {
                val id = lineId ?: error("Identifiant de ligne requis (--line).")
                service.removeDetail(id).showCliOutcome(
                    notFoundMessage = "Ligne $id introuvable.",
                    onDeleted = { println("Ligne $id supprimée.") }
                )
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

        val result = with(service) {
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

        result.showCliOutcome("Client $clientId introuvable.") { invoice ->
            println("Facture créée : ${invoice.invoice.id}")
            println(" Client : ${invoice.client.fullName}")
            println(" Statut : ${invoice.invoice.status}")
            println(" Émise le : ${invoice.invoice.issuedOn}")
            println(" Échéance : ${invoice.invoice.dueOn}")
            println(" Total TTC : ${invoice.invoice.totalIncludingVat} ${invoice.invoice.currency}")
            invoice.invoice.details.forEach { detail ->
                println("   - ${detail.productId} x${detail.quantity} -> ${detail.lineTotalIncludingVat} ${invoice.invoice.currency}")
            }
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
