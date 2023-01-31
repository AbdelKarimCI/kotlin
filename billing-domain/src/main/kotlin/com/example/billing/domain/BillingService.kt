package com.example.billing.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class BillingService(
    private val repository: BillingRepository = InMemoryBillingRepository()
) {

    suspend fun listClients(): List<Client> = repository.listClients()

    suspend fun getClient(id: String): Client? = repository.getClient(id)

    suspend fun saveClient(client: Client): Client = repository.upsertClient(client)

    suspend fun removeClient(id: String): Boolean = repository.deleteClient(id)

    suspend fun listProducts(): List<Product> = repository.listProducts()

    suspend fun getProduct(id: String): Product? = repository.getProduct(id)

    suspend fun saveProduct(product: Product): Product = repository.upsertProduct(product)

    suspend fun removeProduct(id: String): Boolean = repository.deleteProduct(id)

    suspend fun listInvoices(): List<InvoiceWithClient> =
        repository.listInvoices().map { invoiceWithClient(it) }

    suspend fun getInvoice(id: String): InvoiceWithClient? =
        repository.getInvoice(id)?.let { invoiceWithClient(it) }

    suspend fun saveInvoice(invoice: Invoice): InvoiceWithClient =
        invoiceWithClient(repository.upsertInvoice(invoice))

    suspend fun removeInvoice(id: String): Boolean = repository.deleteInvoice(id)

    suspend fun listDetails(invoiceId: String? = null): List<InvoiceDetail> =
        repository.listInvoiceDetails(invoiceId)

    suspend fun saveDetail(detail: InvoiceDetail): InvoiceDetail =
        repository.upsertInvoiceDetail(detail)

    suspend fun getDetail(lineId: String): InvoiceDetail? =
        repository.getInvoiceDetail(lineId)

    suspend fun removeDetail(lineId: String): Boolean = repository.deleteInvoiceDetail(lineId)

    fun observeInvoices(): Flow<List<InvoiceWithClient>> =
        repository.observeInvoices().map { invoices -> invoices.map { invoiceWithClient(it) } }

    fun snapshot(): BillingSnapshot = repository.snapshot()

    suspend fun createInvoice(
        clientId: String,
        lines: List<NewInvoiceLine>,
        issuedOn: String,
        dueOn: String,
        currency: String = "EUR",
        status: InvoiceStatus = InvoiceStatus.DRAFT,
        notes: String? = null
    ): InvoiceWithClient {
        val details = lines.map { line ->
            val product = requireNotNull(repository.getProduct(line.productId)) {
                "Unknown product ${line.productId}"
            }
            InvoiceDetail(
                lineId = UUID.randomUUID().toString(),
                invoiceId = "",
                productId = product.id,
                quantity = line.quantity,
                unitPrice = product.unitPrice,
                discount = line.discount,
                vatRate = product.vatRate
            )
        }

        val invoice = Invoice(
            id = "",
            clientId = clientId,
            issuedOn = issuedOn,
            dueOn = dueOn,
            currency = currency,
            status = status,
            details = details,
            notes = notes
        )
        return saveInvoice(invoice)
    }

    suspend fun createInvoice(draft: InvoiceDraft): InvoiceWithClient =
        createInvoice(
            clientId = draft.clientId,
            lines = draft.lines,
            issuedOn = draft.issuedOn,
            dueOn = draft.dueOn,
            currency = draft.currency,
            status = draft.status,
            notes = draft.notes
        )

    suspend fun invoiceSummary(): List<InvoiceSummary> =
        repository.listInvoices()
            .groupBy { it.status }
            .map { (status, invoices) ->
                InvoiceSummary(
                    status = status,
                    count = invoices.size,
                    totalIncludingVat = roundAmount(invoices.sumOf { it.totalIncludingVat })
                )
            }
            .sortedBy { it.status.name }

    private suspend fun invoiceWithClient(invoice: Invoice): InvoiceWithClient {
        val client = repository.getClient(invoice.clientId)
            ?: error("Client ${invoice.clientId} introuvable")
        return InvoiceWithClient(invoice, client)
    }
}

data class NewInvoiceLine(
    val productId: String,
    val quantity: Int,
    val discount: Double = 0.0
)
