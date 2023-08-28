package com.example.billing.domain

import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

@DslMarker
annotation class InvoiceDsl

@InvoiceDsl
class InvoiceDraftBuilder(
    private val clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
    private val defaultCurrency: String = "EUR"
) {
    var issuedOn: String = clock.now().toLocalDateTime(timeZone).date.toString()
    var dueOn: String = clock.now()
        .toLocalDateTime(timeZone)
        .date
        .plus(30, DateTimeUnit.DAY)
        .toString()
    var currency: String = defaultCurrency
    var status: InvoiceStatus = InvoiceStatus.DRAFT
    var notes: String? = null

    private val lines = mutableListOf<NewInvoiceLine>()

    fun line(productId: String, quantity: Int, discount: Double = 0.0) {
        require(quantity > 0) { "La quantite doit etre positive." }
        require(discount in 0.0..0.95) { "La remise doit etre comprise entre 0 et 0.95." }
        lines += NewInvoiceLine(
            productId = productId,
            quantity = quantity,
            discount = discount
        )
    }

    fun dueInDays(days: Int) {
        require(days > 0) { "Le delai doit etre superieur a 0." }
        dueOn = clock.now()
            .toLocalDateTime(timeZone)
            .date
            .plus(days, DateTimeUnit.DAY)
            .toString()
    }

    fun note(text: String) {
        notes = text
    }

    internal fun build(clientId: String): InvoiceDraft = InvoiceDraft(
        clientId = clientId,
        issuedOn = issuedOn,
        dueOn = dueOn,
        currency = currency,
        status = status,
        notes = notes,
        lines = lines.toList()
    )
}

data class InvoiceDraft(
    val clientId: String,
    val issuedOn: String,
    val dueOn: String,
    val currency: String,
    val status: InvoiceStatus,
    val notes: String?,
    val lines: List<NewInvoiceLine>
)

context(BillingService)
suspend fun issueInvoice(
    clientId: String,
    currency: String = "EUR",
    builder: InvoiceDraftBuilder.() -> Unit
): BillingResult<InvoiceWithClient> {
    val draft = InvoiceDraftBuilder(defaultCurrency = currency).apply(builder).build(clientId)
    return createInvoice(
        clientId = draft.clientId,
        lines = draft.lines,
        issuedOn = draft.issuedOn,
        dueOn = draft.dueOn,
        currency = draft.currency,
        status = draft.status,
        notes = draft.notes
    )
}
