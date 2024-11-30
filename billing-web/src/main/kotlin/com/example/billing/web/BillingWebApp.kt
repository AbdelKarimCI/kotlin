package com.example.billing.web

import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.await
import kotlinx.coroutines.launch
import kotlinx.html.ButtonType
import kotlinx.html.DOMAttributes
import kotlinx.html.FlowContent
import kotlinx.html.InputType
import kotlinx.html.button
import kotlinx.html.div
import kotlinx.html.dom.append
import kotlinx.html.h2
import kotlinx.html.h3
import kotlinx.html.h4
import kotlinx.html.hr
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.li
import kotlinx.html.p
import kotlinx.html.select
import kotlinx.html.span
import kotlinx.html.type
import kotlinx.html.ul
import kotlinx.html.js.onClickFunction
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlin.js.Date
import kotlin.js.json
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLDivElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLSelectElement

private val scope = MainScope()
private val json = Json {
    ignoreUnknownKeys = true
    prettyPrint = false
}
private val invoiceStatuses = listOf("DRAFT", "SENT", "PAID", "OVERDUE", "CANCELLED")

fun main() {
    renderShell()
}

private fun renderShell() {
    val root = document.getElementById("app") ?: error("Element #app introuvable")
    val savedBaseUrl = window.localStorage.getItem("billingApiBase") ?: "http://localhost:8080"

    root.append {
        h2 { +"Facturation Kotlin - Web (Kotlin/JS)" }
        p {
            +"Cette interface consomme l'API Kotlin (Ktor 2.3) en Kotlin 1.9 avec kotlinx.serialization 1.5 et coroutines 1.7, tout en illustrant les réponses BillingResult."
        }
        div {
            span { +"Base API :" }
            input(InputType.text, name = "baseUrl") {
                id = "base-url-input"
                value = savedBaseUrl
            }
            button("Tester la connexion", "test-connection") {
                onClickFunction = { testConnection() }
            }
        }
        hr {}
        div {
            button("Clients", "load-clients") { onClickFunction = { loadClients() } }
            button("Produits", "load-products") { onClickFunction = { loadProducts() } }
            button("Factures", "load-invoices") { onClickFunction = { loadInvoices() } }
            button("Resume factures", "load-summary") { onClickFunction = { loadSummary() } }
            button("Swagger UI", "open-swagger") { onClickFunction = { openSwagger() } }
        }
        hr {}
        h3 { +"Clients" }
        div { id = "clients-container" }
        div {
            id = "client-form"
            h4 { +"Client (CRUD)" }
            input(InputType.text) {
                id = "client-id"
                attributes["placeholder"] = "ID (laisser vide pour créer)"
            }
            input(InputType.text) {
                id = "client-name"
                attributes["placeholder"] = "Nom complet"
            }
            input(InputType.email) {
                id = "client-email"
                attributes["placeholder"] = "Email"
            }
            input(InputType.text) {
                id = "client-address"
                attributes["placeholder"] = "Adresse"
            }
            input(InputType.text) {
                id = "client-phone"
                attributes["placeholder"] = "Téléphone"
            }
            input(InputType.text) {
                id = "client-notes"
                attributes["placeholder"] = "Notes"
            }
            button("Enregistrer client", "save-client") {
                onClickFunction = { saveClientFromForm() }
            }
            button("Supprimer client", "delete-client") {
                onClickFunction = { deleteClientFromForm() }
            }
        }
        h3 { +"Produits" }
        div { id = "products-container" }
        div {
            id = "product-form"
            h4 { +"Produit (CRUD)" }
            input(InputType.text) {
                id = "product-id"
                attributes["placeholder"] = "ID (laisser vide pour créer)"
            }
            input(InputType.text) {
                id = "product-name"
                attributes["placeholder"] = "Nom du produit"
            }
            input(InputType.number) {
                id = "product-price"
                value = "0.0"
                attributes["step"] = "0.5"
            }
            input(InputType.text) {
                id = "product-currency"
                value = "EUR"
            }
            input(InputType.number) {
                id = "product-vat"
                value = "0.2"
                attributes["min"] = "0.0"
                attributes["max"] = "1.0"
                attributes["step"] = "0.01"
            }
            input(InputType.text) {
                id = "product-description"
                attributes["placeholder"] = "Description"
            }
            input(InputType.checkBox) {
                id = "product-active"
                attributes["checked"] = "checked"
            }
            span { +" Actif" }
            button("Enregistrer produit", "save-product") {
                onClickFunction = { saveProductFromForm() }
            }
            button("Supprimer produit", "delete-product") {
                onClickFunction = { deleteProductFromForm() }
            }
        }
        h3 { +"Factures" }
        div { id = "invoices-container" }
        div {
            id = "invoice-form"
            h4 { +"Facture (création / mise à jour)" }
            input(InputType.text) {
                id = "invoice-id"
                attributes["placeholder"] = "ID facture (vide = création)"
            }
            input(InputType.text) {
                id = "invoice-client"
                attributes["placeholder"] = "ID client"
            }
            input(InputType.date) {
                id = "invoice-issued"
                value = todayIso()
            }
            input(InputType.date) {
                id = "invoice-due"
                value = defaultDueDate()
            }
            input(InputType.text) {
                id = "invoice-currency"
                value = "EUR"
            }
            select {
                id = "invoice-status"
                invoiceStatuses.forEach { status ->
                    option {
                        value = status
                        +status
                    }
                }
            }
            input(InputType.text) {
                id = "invoice-notes"
                attributes["placeholder"] = "Notes"
            }
            input(InputType.text) {
                id = "invoice-product"
                attributes["placeholder"] = "Produit pour la ligne principale"
            }
            input(InputType.number) {
                id = "invoice-qty"
                value = "1"
                attributes["min"] = "1"
            }
            input(InputType.number) {
                id = "invoice-discount"
                value = "0.0"
                attributes["step"] = "0.05"
            }
            input(InputType.number) {
                id = "invoice-unit-price"
                value = ""
                attributes["placeholder"] = "Prix (optionnel)"
            }
            input(InputType.number) {
                id = "invoice-vat"
                value = ""
                attributes["placeholder"] = "TVA (optionnel)"
            }
            button("Enregistrer facture", "save-invoice") {
                onClickFunction = { createInvoiceFromForm() }
            }
            button("Mettre a jour statut", "update-invoice-status") {
                onClickFunction = { updateInvoiceStatusFromForm() }
            }
        }
        div {
            id = "detail-form"
            h4 { +"Détail de facture (CRUD)" }
            input(InputType.text) {
                id = "detail-line-id"
                attributes["placeholder"] = "ID ligne (vide = création)"
            }
            input(InputType.text) {
                id = "detail-invoice"
                attributes["placeholder"] = "ID facture"
            }
            input(InputType.text) {
                id = "detail-product"
                attributes["placeholder"] = "ID produit"
            }
            input(InputType.number) {
                id = "detail-qty"
                value = "1"
                attributes["min"] = "1"
            }
            input(InputType.number) {
                id = "detail-price"
                value = "0.0"
                attributes["step"] = "0.5"
            }
            input(InputType.number) {
                id = "detail-discount"
                value = "0.0"
                attributes["step"] = "0.05"
            }
            input(InputType.number) {
                id = "detail-vat"
                value = "0.2"
                attributes["step"] = "0.01"
            }
            button("Enregistrer détail", "save-detail") {
                onClickFunction = { saveDetailFromForm() }
            }
            button("Supprimer détail", "delete-detail") {
                onClickFunction = { deleteDetailFromForm() }
            }
        }
        h3 { +"Resume" }
        div { id = "summary-container" }
        hr {}
        p {
            +"Astuce : lancez l API via ./gradlew :billing-api:run puis cette interface avec ./gradlew :billing-web:browserDevelopmentRun."
        }
    }
}

private fun FlowContent.button(text: String, buttonId: String, block: (DOMAttributes<HTMLButtonElement>.() -> Unit)? = null) {
    button {
        type = ButtonType.button
        id = buttonId
        +text
        block?.invoke(this)
    }
}

private fun baseUrl(): String {
    val input = document.getElementById("base-url-input") as? HTMLInputElement
        ?: error("Champ base URL introuvable")
    val value = input.value.trim()
    window.localStorage.setItem("billingApiBase", value)
    return value
}

private fun openSwagger() {
    val prefix = baseUrl().trimEnd('/')
    window.open("$prefix/swagger", "_blank")
}

private fun inputValue(id: String): String =
    (document.getElementById(id) as? HTMLInputElement)?.value?.trim().orEmpty()

private fun checkboxValue(id: String): Boolean =
    (document.getElementById(id) as? HTMLInputElement)?.checked ?: false

private fun selectValue(id: String): String =
    (document.getElementById(id) as? HTMLSelectElement)?.value?.trim().orEmpty()

private fun todayIso(): String = Date().toISOString().substring(0, 10)

private fun defaultDueDate(offsetDays: Int = 30): String {
    val date = Date()
    date.setDate(date.getDate() + offsetDays)
    return date.toISOString().substring(0, 10)
}

private fun testConnection() {
    scope.launch {
        try {
            val health = getJson<Map<String, String>>("/health")
            renderStatus("Connexion OK : ${health["status"] ?: "inconnue"}")
        } catch (ex: dynamic) {
            renderStatus("Echec connexion : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun loadClients() {
    scope.launch {
        renderStatus("Chargement des clients...")
        try {
            val clients = getJson<List<ClientDto>>("/api/clients")
            renderList(
                "clients-container",
                clients.map { "${it.fullName} | ${it.email} (${it.address ?: "adresse inconnue"})" }
            )
            renderStatus("Clients charges (${clients.size}).")
        } catch (ex: dynamic) {
            renderStatus("Impossible de charger les clients : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun loadProducts() {
    scope.launch {
        renderStatus("Chargement des produits...")
        try {
            val products = getJson<List<ProductDto>>("/api/products")
            renderList(
                "products-container",
                products.map { "${it.name} | ${it.unitPrice} ${it.currency} (TVA ${it.vatRate * 100} %)" }
            )
            renderStatus("Produits charges (${products.size}).")
        } catch (ex: dynamic) {
            renderStatus("Impossible de charger les produits : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun loadInvoices() {
    scope.launch {
        renderStatus("Chargement des factures...")
        try {
            val invoices = getJson<List<InvoiceWithClientDto>>("/api/invoices")
            renderList(
                "invoices-container",
                invoices.map { entry ->
                    val details = entry.invoice.details.joinToString { detail ->
                        "${detail.productId} x${detail.quantity} -> ${detail.lineTotalIncludingVat}"
                    }
                    "${entry.invoice.id} | ${entry.client.fullName} | ${entry.invoice.totalIncludingVat} ${entry.invoice.currency} | ${entry.invoice.status} | $details"
                }
            )
            renderStatus("Factures charges (${invoices.size}).")
        } catch (ex: dynamic) {
            renderStatus("Impossible de charger les factures : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun loadSummary() {
    scope.launch {
        renderStatus("Chargement du resume...")
        try {
            val summary = getJson<List<InvoiceSummaryDto>>("/api/invoices/summary/status")
            renderList(
                "summary-container",
                summary.map { "${it.status} | ${it.count} facture(s) | ${it.totalIncludingVat} EUR" }
            )
            renderStatus("Resume mis a jour.")
        } catch (ex: dynamic) {
            renderStatus("Impossible de charger le resume : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun saveClientFromForm() {
    scope.launch {
        renderStatus("Enregistrement du client...")
        try {
            val id = inputValue("client-id").takeIf { it.isNotEmpty() }
            val name = inputValue("client-name")
            val email = inputValue("client-email")
            if (name.isEmpty() || email.isEmpty()) {
                renderStatus("Nom et email sont requis.")
                return@launch
            }
            val payload = ClientDto(
                id = id,
                fullName = name,
                email = email,
                address = inputValue("client-address").takeUnless { it.isEmpty() },
                phone = inputValue("client-phone").takeUnless { it.isEmpty() },
                notes = inputValue("client-notes").takeUnless { it.isEmpty() }
            )
            val method = if (id == null) "POST" else "PUT"
            val path = if (id == null) "/api/clients" else "/api/clients/$id"
            sendJson(method, path, payload)
            renderStatus("Client enregistré.")
            loadClients()
        } catch (ex: dynamic) {
            renderStatus("Erreur client : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun deleteClientFromForm() {
    scope.launch {
        val id = inputValue("client-id")
        if (id.isEmpty()) {
            renderStatus("ID client requis pour la suppression.")
            return@launch
        }
        try {
            sendRequest("DELETE", "/api/clients/$id")
            renderStatus("Client supprimé.")
            loadClients()
        } catch (ex: dynamic) {
            renderStatus("Suppression impossible : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun saveProductFromForm() {
    scope.launch {
        renderStatus("Enregistrement du produit...")
        try {
            val id = inputValue("product-id").takeIf { it.isNotEmpty() }
            val name = inputValue("product-name")
            if (name.isEmpty()) {
                renderStatus("Nom du produit requis.")
                return@launch
            }
            val price = inputValue("product-price").toDoubleOrNull()
            if (price == null) {
                renderStatus("Prix invalide.")
                return@launch
            }
            val payload = ProductDto(
                id = id,
                name = name,
                unitPrice = price,
                currency = inputValue("product-currency").ifEmpty { "EUR" },
                vatRate = inputValue("product-vat").toDoubleOrNull() ?: 0.2,
                description = inputValue("product-description").takeUnless { it.isEmpty() },
                active = checkboxValue("product-active")
            )
            val method = if (id == null) "POST" else "PUT"
            val path = if (id == null) "/api/products" else "/api/products/$id"
            sendJson(method, path, payload)
            renderStatus("Produit enregistré.")
            loadProducts()
        } catch (ex: dynamic) {
            renderStatus("Erreur produit : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun deleteProductFromForm() {
    scope.launch {
        val id = inputValue("product-id")
        if (id.isEmpty()) {
            renderStatus("ID produit requis pour supprimer.")
            return@launch
        }
        try {
            sendRequest("DELETE", "/api/products/$id")
            renderStatus("Produit supprimé.")
            loadProducts()
        } catch (ex: dynamic) {
            renderStatus("Suppression impossible : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun createInvoiceFromForm() {
    scope.launch {
        renderStatus("Enregistrement de la facture...")
        try {
            val clientId = inputValue("invoice-client")
            if (clientId.isEmpty()) {
                renderStatus("Client requis pour la facture.")
                return@launch
            }
            val productId = inputValue("invoice-product")
            if (productId.isEmpty()) {
                renderStatus("Produit requis pour la facture.")
                return@launch
            }
            val quantity = inputValue("invoice-qty").toIntOrNull()
            if (quantity == null || quantity <= 0) {
                renderStatus("Quantité invalide.")
                return@launch
            }
            val payload = InvoiceDraftRequest(
                id = inputValue("invoice-id").takeUnless { it.isEmpty() },
                clientId = clientId,
                issuedOn = inputValue("invoice-issued").ifEmpty { todayIso() },
                dueOn = inputValue("invoice-due").ifEmpty { defaultDueDate() },
                currency = inputValue("invoice-currency").ifEmpty { "EUR" },
                status = selectValue("invoice-status"),
                notes = inputValue("invoice-notes").takeUnless { it.isEmpty() },
                lines = listOf(
                    InvoiceDraftLineRequest(
                        lineId = null,
                        productId = productId,
                        quantity = quantity,
                        discount = inputValue("invoice-discount").toDoubleOrNull() ?: 0.0,
                        unitPrice = inputValue("invoice-unit-price").toDoubleOrNull(),
                        vatRate = inputValue("invoice-vat").toDoubleOrNull()
                    )
                )
            )
            val method = if (payload.id == null) "POST" else "PUT"
            val path = if (payload.id == null) "/api/invoices" else "/api/invoices/${payload.id}"
            sendJson(method, path, payload)
            renderStatus("Facture enregistrée.")
            loadInvoices()
            loadSummary()
        } catch (ex: dynamic) {
            renderStatus("Erreur facture : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun updateInvoiceStatusFromForm() {
    scope.launch {
        val invoiceId = inputValue("invoice-id")
        if (invoiceId.isEmpty()) {
            renderStatus("ID facture requis pour la mise a jour du statut.")
            return@launch
        }
        val status = selectValue("invoice-status")
        val note = inputValue("invoice-notes").takeUnless { it.isEmpty() }
        try {
            sendJson(
                "PATCH",
                "/api/invoices/$invoiceId/status",
                InvoiceStatusChangeRequest(status = status, note = note)
            )
            renderStatus("Statut de la facture mis a jour.")
            loadInvoices()
        } catch (ex: dynamic) {
            renderStatus("Erreur statut : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun saveDetailFromForm() {
    scope.launch {
        renderStatus("Enregistrement du détail...")
        try {
            val invoiceId = inputValue("detail-invoice")
            val productId = inputValue("detail-product")
            if (invoiceId.isEmpty() || productId.isEmpty()) {
                renderStatus("Facture et produit requis.")
                return@launch
            }
            val quantity = inputValue("detail-qty").toIntOrNull()
            if (quantity == null || quantity <= 0) {
                renderStatus("Quantité invalide.")
                return@launch
            }
            val price = inputValue("detail-price").toDoubleOrNull()
            if (price == null) {
                renderStatus("Prix invalide.")
                return@launch
            }
            val payload = InvoiceDetailRequest(
                lineId = inputValue("detail-line-id").takeUnless { it.isEmpty() },
                invoiceId = invoiceId,
                productId = productId,
                quantity = quantity,
                unitPrice = price,
                discount = inputValue("detail-discount").toDoubleOrNull() ?: 0.0,
                vatRate = inputValue("detail-vat").toDoubleOrNull() ?: 0.2
            )
            val method = if (payload.lineId == null) "POST" else "PUT"
            val path = if (payload.lineId == null) "/api/details" else "/api/details/${payload.lineId}"
            sendJson(method, path, payload)
            renderStatus("Détail enregistré.")
            loadInvoices()
        } catch (ex: dynamic) {
            renderStatus("Erreur détail : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun deleteDetailFromForm() {
    scope.launch {
        val lineId = inputValue("detail-line-id")
        if (lineId.isEmpty()) {
            renderStatus("ID de ligne requis.")
            return@launch
        }
        try {
            sendRequest("DELETE", "/api/details/$lineId")
            renderStatus("Détail supprimé.")
            loadInvoices()
        } catch (ex: dynamic) {
            renderStatus("Suppression impossible : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun renderList(containerId: String, elements: List<String>) {
    val container = document.getElementById(containerId) as? HTMLDivElement ?: return
    container.innerHTML = ""
    container.append {
        if (elements.isEmpty()) {
            p { +"Aucune donnée." }
        } else {
            ul {
                elements.forEach { item ->
                    li { +item }
                }
            }
        }
    }
}

private fun renderStatus(message: String) {
    val id = "status-container"
    val existing = document.getElementById(id)
    if (existing != null) {
        existing.textContent = message
    } else {
        document.body?.append {
            div {
                this.id = id
                +message
            }
        }
    }
}

private suspend inline fun <reified T> getJson(path: String): T {
    val response = window.fetch("${baseUrl()}$path").await()
    val payload = response.text().await()
    if (!response.ok) {
        throw RuntimeException("HTTP ${response.status}: ${payload.toReadableError()}")
    }
    return json.decodeFromString(payload)
}

private suspend fun sendRequest(method: String, path: String, payload: String? = null): String {
    val headers = if (payload != null) {
        json("Accept" to "application/json", "Content-Type" to "application/json")
    } else {
        json("Accept" to "application/json")
    }
    val init = json(
        "method" to method,
        "headers" to headers
    )
    if (payload != null) {
        init["body"] = payload
    }
    val response = window.fetch("${baseUrl()}$path", init).await()
    val text = response.text().await()
    if (!response.ok) {
        throw RuntimeException("HTTP ${response.status}: ${text.toReadableError()}")
    }
    return text
}

private suspend inline fun <reified T> sendJson(method: String, path: String, payload: T? = null): String {
    val body = payload?.let { json.encodeToString(it) }
    return sendRequest(method, path, body)
}

@Serializable
private data class ErrorResponse(val errors: List<String> = emptyList())

private fun String.toReadableError(): String =
    runCatching { json.decodeFromString<ErrorResponse>(this) }
        .getOrNull()
        ?.errors
        ?.takeIf { it.isNotEmpty() }
        ?.joinToString("\n")
        ?: if (isBlank()) "Erreur inconnue" else this

@Serializable
private data class ClientDto(
    val id: String,
    val fullName: String,
    val email: String,
    val address: String? = null
)

@Serializable
private data class ProductDto(
    val id: String,
    val name: String,
    val unitPrice: Double,
    val currency: String,
    val vatRate: Double
)

@Serializable
private data class InvoiceDraftLineRequest(
    val lineId: String? = null,
    val productId: String,
    val quantity: Int,
    val discount: Double = 0.0,
    val unitPrice: Double? = null,
    val vatRate: Double? = null
)

@Serializable
private data class InvoiceStatusChangeRequest(
    val status: String,
    val note: String? = null
)

@Serializable
private data class InvoiceDraftRequest(
    val id: String? = null,
    val clientId: String,
    val issuedOn: String,
    val dueOn: String,
    val currency: String,
    val status: String,
    val notes: String? = null,
    val lines: List<InvoiceDraftLineRequest>
)

@Serializable
private data class InvoiceDetailRequest(
    val lineId: String? = null,
    val invoiceId: String,
    val productId: String,
    val quantity: Int,
    val unitPrice: Double,
    val discount: Double = 0.0,
    val vatRate: Double = 0.2
)

@Serializable
private data class InvoiceDetailDto(
    val lineId: String,
    val productId: String,
    val quantity: Int,
    val lineTotalIncludingVat: Double
)

@Serializable
private data class InvoiceDto(
    val id: String,
    val issuedOn: String,
    val dueOn: String,
    val currency: String,
    val status: String,
    val totalIncludingVat: Double,
    val details: List<InvoiceDetailDto>
)

@Serializable
private data class InvoiceWithClientDto(
    val invoice: InvoiceDto,
    val client: ClientDto
)

@Serializable
private data class InvoiceSummaryDto(
    val status: String,
    val count: Int,
    val totalIncludingVat: Double
)
