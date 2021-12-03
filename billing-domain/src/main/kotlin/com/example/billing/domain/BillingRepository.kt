package com.example.billing.domain

import kotlinx.coroutines.flow.Flow

interface BillingRepository {
    suspend fun listClients(): List<Client>
    suspend fun getClient(id: String): Client?
    suspend fun upsertClient(client: Client): Client
    suspend fun deleteClient(id: String): Boolean

    suspend fun listProducts(): List<Product>
    suspend fun getProduct(id: String): Product?
    suspend fun upsertProduct(product: Product): Product
    suspend fun deleteProduct(id: String): Boolean

    suspend fun listInvoices(): List<Invoice>
    suspend fun getInvoice(id: String): Invoice?
    suspend fun upsertInvoice(invoice: Invoice): Invoice
    suspend fun deleteInvoice(id: String): Boolean

    suspend fun listInvoiceDetails(invoiceId: String? = null): List<InvoiceDetail>
    suspend fun getInvoiceDetail(lineId: String): InvoiceDetail?
    suspend fun upsertInvoiceDetail(detail: InvoiceDetail): InvoiceDetail
    suspend fun deleteInvoiceDetail(lineId: String): Boolean

    fun observeInvoices(): Flow<List<Invoice>>
    fun snapshot(): BillingSnapshot
}
