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
import kotlinx.html.hr
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.li
import kotlinx.html.p
import kotlinx.html.span
import kotlinx.html.type
import kotlinx.html.ul
import kotlinx.html.js.onClickFunction
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLDivElement
import org.w3c.dom.HTMLInputElement

private val scope = MainScope()
private val json = Json {
    ignoreUnknownKeys = true
    prettyPrint = false
}

fun main() {
    renderShell()
}

private fun renderShell() {
    val root = document.getElementById("app") ?: error("Element #app introuvable")
    val savedBaseUrl = window.localStorage.getItem("billingApiBase") ?: "http://localhost:8080"

    root.append {
        h2 { +"Facturation Kotlin - Web (Kotlin/JS)" }
        p {
            +"Cette interface consomme l'API Kotlin (Ktor 2.0) en utilisant kotlinx.serialization (1.3) et coroutines."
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
        }
        hr {}
        h3 { +"Clients" }
        div { id = "clients-container" }
        h3 { +"Produits" }
        div { id = "products-container" }
        h3 { +"Factures" }
        div { id = "invoices-container" }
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
    if (!response.ok) {
        val errorText = response.text().await()
        throw RuntimeException("HTTP ${response.status}: $errorText")
    }
    val payload = response.text().await()
    return json.decodeFromString(payload)
}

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
