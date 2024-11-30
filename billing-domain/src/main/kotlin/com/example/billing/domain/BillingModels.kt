package com.example.billing.domain

import kotlinx.serialization.Serializable
import kotlin.math.round

@Serializable
data class Client(
    val id: String,
    val fullName: String,
    val email: String,
    val address: String? = null,
    val phone: String? = null,
    val notes: String? = null
)

@Serializable
data class Product(
    val id: String,
    val name: String,
    val unitPrice: Double,
    val currency: String = "EUR",
    val vatRate: Double = 0.2,
    val description: String? = null,
    val isActive: Boolean = true
)

@Serializable
data class InvoiceDetail(
    val lineId: String,
    val invoiceId: String,
    val productId: String,
    val quantity: Int,
    val unitPrice: Double,
    val discount: Double = 0.0,
    val vatRate: Double = 0.2,
    val lineTotalExcludingVat: Double = roundAmount(quantity * unitPrice * (1 - discount)),
    val lineTotalVat: Double = roundAmount(lineTotalExcludingVat * vatRate),
    val lineTotalIncludingVat: Double = roundAmount(lineTotalExcludingVat + lineTotalVat)
)

@Serializable
data class Invoice(
    val id: String,
    val clientId: String,
    val issuedOn: String,
    val dueOn: String,
    val currency: String = "EUR",
    val status: InvoiceStatus = InvoiceStatus.DRAFT,
    val details: List<InvoiceDetail> = emptyList(),
    val totalExcludingVat: Double = roundAmount(details.sumOf { it.lineTotalExcludingVat }),
    val totalVat: Double = roundAmount(details.sumOf { it.lineTotalVat }),
    val totalIncludingVat: Double = roundAmount(details.sumOf { it.lineTotalIncludingVat }),
    val notes: String? = null
)

@Serializable
enum class InvoiceStatus {
    DRAFT,
    SENT,
    PAID,
    OVERDUE,
    CANCELLED
}

@Serializable
data class InvoiceStatusChange(
    val status: InvoiceStatus,
    val note: String? = null
)

@Serializable
data class InvoiceWithClient(
    val invoice: Invoice,
    val client: Client
)

@Serializable
data class InvoiceSummary(
    val status: InvoiceStatus,
    val count: Int,
    val totalIncludingVat: Double
)

@Serializable
data class BillingSnapshot(
    val clients: List<Client>,
    val products: List<Product>,
    val invoices: List<Invoice>,
    val details: List<InvoiceDetail>
)

internal fun roundAmount(value: Double): Double = round(value * 100) / 100.0
