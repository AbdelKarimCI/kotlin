package com.example.billing.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class BillingService(
    private val repository: BillingRepository = InMemoryBillingRepository()
) {

    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")
    private val currencyRegex = Regex("^[A-Z]{3}$")
    private val finalStatuses = setOf(InvoiceStatus.PAID, InvoiceStatus.CANCELLED)

    suspend fun listClients(): List<Client> = repository.listClients()

    suspend fun getClient(id: String): BillingResult<Client> =
        repository.getClient(id)?.let { BillingResult.Success(it) } ?: BillingResult.NotFound

    suspend fun saveClient(client: Client): BillingResult<Client> =
        validateClient(client).ifValid {
            BillingResult.Success(repository.upsertClient(client))
        }

    suspend fun removeClient(id: String): BillingResult<Unit> =
        if (repository.deleteClient(id)) BillingResult.Deleted else BillingResult.NotFound

    suspend fun listProducts(): List<Product> = repository.listProducts()

    suspend fun getProduct(id: String): BillingResult<Product> =
        repository.getProduct(id)?.let { BillingResult.Success(it) } ?: BillingResult.NotFound

    suspend fun saveProduct(product: Product): BillingResult<Product> =
        validateProduct(product).ifValid {
            BillingResult.Success(repository.upsertProduct(product))
        }

    suspend fun removeProduct(id: String): BillingResult<Unit> =
        if (repository.deleteProduct(id)) BillingResult.Deleted else BillingResult.NotFound

    suspend fun listInvoices(): List<InvoiceWithClient> =
        repository.listInvoices().mapNotNull { invoice ->
            invoiceWithClient(invoice).getOrNull()
        }

    suspend fun getInvoice(id: String): BillingResult<InvoiceWithClient> =
        repository.getInvoice(id)?.let { invoiceWithClient(it) } ?: BillingResult.NotFound

    suspend fun saveInvoice(invoice: Invoice): BillingResult<InvoiceWithClient> =
        validateInvoice(invoice).ifValid {
            val client = repository.getClient(invoice.clientId)
                ?: return BillingResult.Invalid(listOf("Client ${invoice.clientId} introuvable"))
            invoiceWithClient(repository.upsertInvoice(invoice.copy(clientId = client.id)))
        }

    suspend fun removeInvoice(id: String): BillingResult<Unit> =
        if (repository.deleteInvoice(id)) BillingResult.Deleted else BillingResult.NotFound

    suspend fun updateInvoiceStatus(id: String, change: InvoiceStatusChange): BillingResult<InvoiceWithClient> {
        val invoice = repository.getInvoice(id) ?: return BillingResult.NotFound
        if (!canTransition(invoice.status, change.status)) {
            return BillingResult.Invalid(
                listOf("Transition de statut ${invoice.status} vers ${change.status} interdite.")
            )
        }
        val updated = invoice.copy(
            status = change.status,
            notes = change.note ?: invoice.notes
        )
        return saveInvoice(updated)
    }

    suspend fun listDetails(invoiceId: String? = null): List<InvoiceDetail> =
        repository.listInvoiceDetails(invoiceId)

    suspend fun saveDetail(detail: InvoiceDetail): BillingResult<InvoiceDetail> =
        withInvoice(detail.invoiceId) {
            withProduct(detail.productId) { product ->
                val normalized = detail.normalizedWith(product)
                validateDetail(normalized).ifValid {
                    BillingResult.Success(repository.upsertInvoiceDetail(normalized))
                }
            }
        }

    suspend fun getDetail(lineId: String): BillingResult<InvoiceDetail> =
        repository.getInvoiceDetail(lineId)?.let { BillingResult.Success(it) } ?: BillingResult.NotFound

    suspend fun removeDetail(lineId: String): BillingResult<Unit> =
        if (repository.deleteInvoiceDetail(lineId)) BillingResult.Deleted else BillingResult.NotFound

    fun observeInvoices(): Flow<List<InvoiceWithClient>> =
        repository.observeInvoices().map { invoices ->
            invoices.mapNotNull { invoiceWithClient(it).getOrNull() }
        }

    fun snapshot(): BillingSnapshot = repository.snapshot()

    suspend fun createInvoice(
        clientId: String,
        lines: List<NewInvoiceLine>,
        issuedOn: String,
        dueOn: String,
        currency: String = "EUR",
        status: InvoiceStatus = InvoiceStatus.DRAFT,
        notes: String? = null
    ): BillingResult<InvoiceWithClient> {
        val client = repository.getClient(clientId)
            ?: return BillingResult.Invalid(listOf("Client $clientId introuvable"))

        val normalizedLines = mutableListOf<InvoiceDetail>()
        val errors = mutableListOf<String>()

        lines.forEach { line ->
            val product = repository.getProduct(line.productId)
            if (product == null) {
                errors += "Produit ${line.productId} introuvable"
            } else {
                val detail = InvoiceDetail(
                    lineId = "",
                    invoiceId = "",
                    productId = product.id,
                    quantity = line.quantity,
                    unitPrice = product.unitPrice,
                    discount = line.discount,
                    vatRate = product.vatRate
                )
                when (val validation = validateDetail(detail)) {
                    ValidationResult.Valid -> normalizedLines += detail
                    is ValidationResult.Invalid -> errors += validation.reasons
                }
            }
        }

        if (errors.isNotEmpty()) {
            return BillingResult.Invalid(errors)
        }

        val invoice = Invoice(
            id = "",
            clientId = client.id,
            issuedOn = issuedOn,
            dueOn = dueOn,
            currency = currency,
            status = status,
            details = normalizedLines,
            notes = notes
        )
        return saveInvoice(invoice)
    }

    suspend fun createInvoice(draft: InvoiceDraft): BillingResult<InvoiceWithClient> =
        createInvoice(
            clientId = draft.clientId,
            lines = draft.lines,
            issuedOn = draft.issuedOn,
            dueOn = draft.dueOn,
            currency = draft.currency,
            status = draft.status,
            notes = draft.notes
        )

    suspend fun invoiceSummary(): List<InvoiceSummary> {
        val invoicesByStatus = repository.listInvoices().groupBy { it.status }
        return InvoiceStatus.entries.map { status ->
            val invoices = invoicesByStatus[status].orEmpty()
            InvoiceSummary(
                status = status,
                count = invoices.size,
                totalIncludingVat = roundAmount(invoices.sumOf { it.totalIncludingVat })
            )
        }
    }

    private suspend fun invoiceWithClient(invoice: Invoice): BillingResult<InvoiceWithClient> =
        repository.getClient(invoice.clientId)
            ?.let { client -> BillingResult.Success(InvoiceWithClient(invoice, client)) }
            ?: BillingResult.Invalid(listOf("Client ${invoice.clientId} introuvable"))

    private fun validateClient(client: Client): ValidationResult = validate {
        client.fullName.mustNotBlank("Nom complet")
        client.email.mustMatch(emailRegex, "Email", "Adresse email invalide.")
        client.address?.let { address ->
            check(address.length <= 250) { "L'adresse ne doit pas dépasser 250 caractères." }
        }
        client.notes?.let { note ->
            check(note.length <= 500) { "Les notes ne doivent pas dépasser 500 caractères." }
        }
    }

    private fun validateProduct(product: Product): ValidationResult = validate {
        product.name.mustNotBlank("Nom du produit")
        product.currency.mustMatch(currencyRegex, "Devise", "La devise doit comporter 3 lettres majuscules.")
        product.unitPrice.mustBePositive("Prix unitaire")
        check(product.vatRate in 0.0..1.0) { "La TVA doit être comprise entre 0.0 et 1.0." }
    }

    private fun validateInvoice(invoice: Invoice): ValidationResult = validate {
        invoice.clientId.mustNotBlank("Client")
        invoice.currency.mustMatch(currencyRegex, "Devise", "La devise doit comporter 3 lettres majuscules.")
        check(invoice.details.isNotEmpty()) { "Une facture doit contenir au moins une ligne." }
    }

    private fun validateDetail(detail: InvoiceDetail): ValidationResult = validate {
        detail.productId.mustNotBlank("Identifiant produit")
        detail.quantity.mustBePositive("Quantité")
        detail.unitPrice.mustBePositive("Prix unitaire")
        check(detail.discount in 0.0..0.95) { "La remise doit être comprise entre 0.0 et 0.95." }
        check(detail.vatRate in 0.0..1.0) { "La TVA doit être comprise entre 0.0 et 1.0." }
    }

    private suspend fun <T> withInvoice(
        invoiceId: String,
        block: suspend (Invoice) -> BillingResult<T>
    ): BillingResult<T> {
        val invoice = repository.getInvoice(invoiceId)
            ?: return BillingResult.Invalid(listOf("Facture $invoiceId introuvable"))
        return block(invoice)
    }

    private suspend fun <T> withProduct(
        productId: String,
        block: suspend (Product) -> BillingResult<T>
    ): BillingResult<T> {
        val product = repository.getProduct(productId)
            ?: return BillingResult.Invalid(listOf("Produit $productId introuvable"))
        return block(product)
    }

    private fun InvoiceDetail.normalizedWith(product: Product): InvoiceDetail =
        copy(
            unitPrice = if (unitPrice <= 0.0) product.unitPrice else unitPrice,
            vatRate = if (vatRate <= 0.0) product.vatRate else vatRate
        )

    private fun canTransition(current: InvoiceStatus, target: InvoiceStatus): Boolean =
        current == target || current !in finalStatuses || target == current
}

data class NewInvoiceLine(
    val productId: String,
    val quantity: Int,
    val discount: Double = 0.0
)
