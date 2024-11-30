package com.example.billing.domain

fun <T> BillingResult<T>.valueOrThrow(notFoundMessage: String): T =
    when (this) {
        is BillingResult.Success -> value
        is BillingResult.Invalid -> throw IllegalArgumentException(reasons.joinToString("; "))
        BillingResult.NotFound -> throw NoSuchElementException(notFoundMessage)
        BillingResult.Deleted -> throw IllegalStateException("Opération inattendue : ressource supprimée.")
    }

fun BillingResult<Unit>.ensureDeletedOrThrow(notFoundMessage: String) {
    when (this) {
        BillingResult.Deleted -> return
        BillingResult.NotFound -> throw NoSuchElementException(notFoundMessage)
        is BillingResult.Invalid -> throw IllegalArgumentException(reasons.joinToString("; "))
        is BillingResult.Success -> return
    }
}

suspend fun BillingService.getClientOrThrow(id: String): Client =
    getClient(id).valueOrThrow("Client $id introuvable.")

suspend fun BillingService.saveClientOrThrow(client: Client): Client =
    saveClient(client).valueOrThrow("Client ${client.id.ifBlank { "(nouveau)" }} invalide.")

suspend fun BillingService.removeClientOrThrow(id: String) {
    removeClient(id).ensureDeletedOrThrow("Client $id introuvable.")
}

suspend fun BillingService.getProductOrThrow(id: String): Product =
    getProduct(id).valueOrThrow("Produit $id introuvable.")

suspend fun BillingService.saveProductOrThrow(product: Product): Product =
    saveProduct(product).valueOrThrow("Produit ${product.id.ifBlank { "(nouveau)" }} invalide.")

suspend fun BillingService.removeProductOrThrow(id: String) {
    removeProduct(id).ensureDeletedOrThrow("Produit $id introuvable.")
}

suspend fun BillingService.getInvoiceOrThrow(id: String): InvoiceWithClient =
    getInvoice(id).valueOrThrow("Facture $id introuvable.")

suspend fun BillingService.saveInvoiceOrThrow(invoice: Invoice): InvoiceWithClient =
    saveInvoice(invoice).valueOrThrow("Facture ${invoice.id.ifBlank { "(nouvelle)" }} invalide.")

suspend fun BillingService.updateInvoiceStatusOrThrow(id: String, change: InvoiceStatusChange): InvoiceWithClient =
    updateInvoiceStatus(id, change).valueOrThrow("Facture $id introuvable ou transition invalide.")

suspend fun BillingService.removeInvoiceOrThrow(id: String) {
    removeInvoice(id).ensureDeletedOrThrow("Facture $id introuvable.")
}

suspend fun BillingService.getDetailOrThrow(id: String): InvoiceDetail =
    getDetail(id).valueOrThrow("Ligne $id introuvable.")

suspend fun BillingService.saveDetailOrThrow(detail: InvoiceDetail): InvoiceDetail =
    saveDetail(detail).valueOrThrow("Ligne ${detail.lineId.ifBlank { "(nouvelle)" }} invalide.")

suspend fun BillingService.removeDetailOrThrow(id: String) {
    removeDetail(id).ensureDeletedOrThrow("Ligne $id introuvable.")
}
