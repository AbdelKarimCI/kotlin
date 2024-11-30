package com.example.billing.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class BillingServiceStatusTest {

    private fun service(): BillingService = BillingService(InMemoryBillingRepository())

    @Test
    fun `updateInvoiceStatus applies valid transition`() = runBlocking {
        val sut = service()
        val initial = sut.listInvoices().first()
        val result = sut.updateInvoiceStatus(initial.invoice.id, InvoiceStatusChange(InvoiceStatus.SENT, note = "Envoyee"))
        assertIs<BillingResult.Success<InvoiceWithClient>>(result)
        val updated = result.value.invoice
        assertEquals(InvoiceStatus.SENT, updated.status)
        assertEquals("Envoyee", updated.notes)
    }

    @Test
    fun `updateInvoiceStatus rejects invalid transition from PAID`() = runBlocking {
        val sut = service()
        val base = sut.listInvoices().first()
        sut.updateInvoiceStatus(base.invoice.id, InvoiceStatusChange(InvoiceStatus.PAID))
        val invalid = sut.updateInvoiceStatus(base.invoice.id, InvoiceStatusChange(InvoiceStatus.DRAFT))
        assertIs<BillingResult.Invalid>(invalid)
        assertTrue(invalid.reasons.single().contains("Transition"))
    }
}
