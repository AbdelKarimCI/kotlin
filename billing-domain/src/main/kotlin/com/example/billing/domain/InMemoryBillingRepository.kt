package com.example.billing.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.plus
import java.util.UUID

class InMemoryBillingRepository(
    seed: BillingSnapshot = BillingSampleData.snapshot(),
    private val clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault()
) : BillingRepository {

    private val mutex = Mutex()
    private val clients = seed.clients.associateBy { it.id }.toMutableMap()
    private val products = seed.products.associateBy { it.id }.toMutableMap()
    private val invoiceDetails = seed.details.associateBy { it.lineId }.toMutableMap()
    private val invoices = seed.invoices.associateBy { it.id }.toMutableMap()

    private val invoiceFlow = MutableStateFlow(seed.invoices)

    override suspend fun listClients(): List<Client> = mutex.withLock {
        clients.values.sortedBy { it.fullName }
    }

    override suspend fun getClient(id: String): Client? = mutex.withLock { clients[id] }

    override suspend fun upsertClient(client: Client): Client = mutex.withLock {
        val entity = if (client.id.isBlank()) {
            client.copy(id = UUID.randomUUID().toString())
        } else client
        clients[entity.id] = entity
        entity
    }

    override suspend fun deleteClient(id: String): Boolean = mutex.withLock {
        val removed = clients.remove(id) != null
        if (removed) {
            invoices.values.removeAll { it.clientId == id }
            invoiceDetails.values.removeAll { it.invoiceId == id }
            publishInvoices()
        }
        removed
    }

    override suspend fun listProducts(): List<Product> = mutex.withLock {
        products.values.sortedBy { it.name }
    }

    override suspend fun getProduct(id: String): Product? = mutex.withLock { products[id] }

    override suspend fun upsertProduct(product: Product): Product = mutex.withLock {
        val entity = if (product.id.isBlank()) {
            product.copy(id = UUID.randomUUID().toString())
        } else product
        products[entity.id] = entity
        entity
    }

    override suspend fun deleteProduct(id: String): Boolean = mutex.withLock {
        val removed = products.remove(id) != null
        if (removed) {
            val toUpdate = invoiceDetails.values.filter { it.productId == id }.map { it.lineId }
            toUpdate.forEach { invoiceDetails.remove(it) }
            publishInvoices()
        }
        removed
    }

    override suspend fun listInvoices(): List<Invoice> = mutex.withLock {
        invoices.values.sortedBy { it.issuedOn }
    }

    override suspend fun getInvoice(id: String): Invoice? = mutex.withLock { invoices[id] }

    override suspend fun upsertInvoice(invoice: Invoice): Invoice = mutex.withLock {
        val invoiceId = invoice.id.ifBlank { UUID.randomUUID().toString() }
        val normalizedDetails = invoice.details.map { normalizeDetail(it, invoiceId) }

        normalizedDetails.forEach { detail -> invoiceDetails[detail.lineId] = detail }

        val normalized = invoice.copy(
            id = invoiceId,
            details = normalizedDetails,
            issuedOn = invoice.issuedOn.ifBlank { todayAsString() },
            dueOn = invoice.dueOn.ifBlank { todayPlusDays(30) },
            totalExcludingVat = roundAmount(normalizedDetails.sumOf { it.lineTotalExcludingVat }),
            totalVat = roundAmount(normalizedDetails.sumOf { it.lineTotalVat }),
            totalIncludingVat = roundAmount(normalizedDetails.sumOf { it.lineTotalIncludingVat })
        )
        invoices[invoiceId] = normalized
        publishInvoices()
        normalized
    }

    override suspend fun deleteInvoice(id: String): Boolean = mutex.withLock {
        val removed = invoices.remove(id) != null
        if (removed) {
            invoiceDetails.values.removeAll { it.invoiceId == id }
            publishInvoices()
        }
        removed
    }

    override suspend fun listInvoiceDetails(invoiceId: String?): List<InvoiceDetail> = mutex.withLock {
        invoiceDetails.values
            .filter { invoiceId == null || it.invoiceId == invoiceId }
            .sortedBy { it.lineId }
    }

    override suspend fun getInvoiceDetail(lineId: String): InvoiceDetail? = mutex.withLock {
        invoiceDetails[lineId]
    }

    override suspend fun upsertInvoiceDetail(detail: InvoiceDetail): InvoiceDetail = mutex.withLock {
        val normalized = normalizeDetail(detail)
        invoiceDetails[normalized.lineId] = normalized
        updateInvoiceTotals(normalized.invoiceId)
        normalized
    }

    override suspend fun deleteInvoiceDetail(lineId: String): Boolean = mutex.withLock {
        val detail = invoiceDetails.remove(lineId)
        if (detail != null) {
            updateInvoiceTotals(detail.invoiceId)
            true
        } else {
            false
        }
    }

    override fun observeInvoices(): Flow<List<Invoice>> = invoiceFlow.asStateFlow()

    override fun snapshot(): BillingSnapshot = BillingSnapshot(
        clients = clients.values.sortedBy { it.fullName },
        products = products.values.sortedBy { it.name },
        invoices = invoices.values.sortedBy { it.issuedOn },
        details = invoiceDetails.values.sortedBy { it.lineId }
    )

    private suspend fun updateInvoiceTotals(invoiceId: String) {
        val invoice = invoices[invoiceId] ?: return
        val details = invoiceDetails.values.filter { it.invoiceId == invoiceId }
        invoices[invoiceId] = invoice.copy(
            details = details,
            totalExcludingVat = roundAmount(details.sumOf { it.lineTotalExcludingVat }),
            totalVat = roundAmount(details.sumOf { it.lineTotalVat }),
            totalIncludingVat = roundAmount(details.sumOf { it.lineTotalIncludingVat })
        )
        publishInvoices()
    }

    private fun publishInvoices() {
        invoiceFlow.update { invoices.values.sortedBy { it.issuedOn } }
    }

    private fun normalizeDetail(detail: InvoiceDetail, forcedInvoiceId: String = detail.invoiceId): InvoiceDetail {
        val lineId = detail.lineId.ifBlank { UUID.randomUUID().toString() }
        val exVat = roundAmount(detail.quantity * detail.unitPrice * (1 - detail.discount))
        val vat = roundAmount(exVat * detail.vatRate)
        val incVat = roundAmount(exVat + vat)
        return detail.copy(
            invoiceId = forcedInvoiceId,
            lineId = lineId,
            lineTotalExcludingVat = exVat,
            lineTotalVat = vat,
            lineTotalIncludingVat = incVat
        )
    }

    private fun todayAsString(): String =
        clock.now().toLocalDateTime(timeZone).date.toString()

    private fun todayPlusDays(days: Int): String =
        clock.now()
            .toLocalDateTime(timeZone)
            .date
            .plus(days, DateTimeUnit.DAY)
            .toString()
}
