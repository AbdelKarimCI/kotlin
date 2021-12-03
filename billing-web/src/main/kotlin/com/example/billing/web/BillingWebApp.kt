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
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLDivElement
import org.w3c.dom.HTMLInputElement

private val scope = MainScope()

fun main() {
    renderShell()
}

private fun renderShell() {
    val root = document.getElementById("app") ?: error("Element #app introuvable")
    val savedBaseUrl = window.localStorage.getItem("billingApiBase") ?: "http://localhost:8080"

    root.append {
        h2 { +"Facturation Kotlin – Web (Kotlin/JS)" }
        p {
            +"Cette interface appelle l'API Kotlin (Ktor) et illustre l'utilisation de fetch/DOM depuis Kotlin/JS."
        }
        div {
            span { +"Base API :" }
            input(InputType.text, name = "baseUrl") {
                id = "base-url-input"
                value = savedBaseUrl
            }
            button("Tester la connexion", "test-connection") {
                onClickFunction = {
                    testConnection()
                }
            }
        }
        hr {}
        div {
            button("Charger les clients", "load-clients") { onClickFunction = { loadClients() } }
            button("Charger les produits", "load-products") { onClickFunction = { loadProducts() } }
            button("Charger les factures", "load-invoices") { onClickFunction = { loadInvoices() } }
        }
        hr {}
        h3 { +"Clients" }
        div { id = "clients-container" }
        h3 { +"Produits" }
        div { id = "products-container" }
        h3 { +"Factures" }
        div { id = "invoices-container" }
        hr {}
        p {
            +"Astuce : lancez d'abord l'API avec `./gradlew :billing-api:run` puis cette interface via `./gradlew :billing-web:browserDevelopmentRun`."
        }
    }
}

private fun FlowContent.button(text: String, buttonId: String, block: (DOMAttributes<HTMLButtonElement>.() -> Unit)? = null) {
    button {
        type = ButtonType.button
        id = buttonId
        +text
        if (block != null) {
            block()
        }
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
            val result = fetchJson("${baseUrl()}/health")
            renderStatus("Connexion OK : ${(result["status"] as? String) ?: "inconnue"}")
        } catch (ex: dynamic) {
            renderStatus("Echec connexion : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun loadClients() {
    scope.launch {
        renderStatus("Chargement des clients…")
        try {
            val data = fetchJson("${baseUrl()}/api/clients")
            val clients = data.unsafeCast<Array<dynamic>>()
            renderList("clients-container", clients.map {
                "${it.fullName} • ${it.email} (${it.address ?: "adresse inconnue"})"
            })
            renderStatus("Clients chargés (${clients.size}).")
        } catch (ex: dynamic) {
            renderStatus("Impossible de charger les clients : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun loadProducts() {
    scope.launch {
        renderStatus("Chargement des produits…")
        try {
            val data = fetchJson("${baseUrl()}/api/products")
            val products = data.unsafeCast<Array<dynamic>>()
            renderList("products-container", products.map {
                "${it.name} • ${it.unitPrice} ${it.currency} (TVA ${(it.vatRate as Double) * 100} %)"
            })
            renderStatus("Produits chargés (${products.size}).")
        } catch (ex: dynamic) {
            renderStatus("Impossible de charger les produits : ${ex.message ?: ex.toString()}")
        }
    }
}

private fun loadInvoices() {
    scope.launch {
        renderStatus("Chargement des factures…")
        try {
            val data = fetchJson("${baseUrl()}/api/invoices")
            val invoices = data.unsafeCast<Array<dynamic>>()
            renderList("invoices-container", invoices.map { item ->
                val invoice = item.invoice
                val client = item.client
                val details = invoice.details.unsafeCast<Array<dynamic>>().joinToString { detail ->
                    val productId = detail.productId as String
                    val quantity = detail.quantity as Int
                    "$productId x$quantity -> ${detail.lineTotalIncludingVat}"
                }
                "${invoice.id} • ${client.fullName} • ${invoice.totalIncludingVat} ${invoice.currency} • ${invoice.status} | $details"
            })
            renderStatus("Factures chargées (${invoices.size}).")
        } catch (ex: dynamic) {
            renderStatus("Impossible de charger les factures : ${ex.message ?: ex.toString()}")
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

private suspend fun fetchJson(url: String): dynamic {
    val response = window.fetch(url).await()
    if (!response.ok) {
        val errorText = response.text().await()
        throw RuntimeException("HTTP ${response.status}: $errorText")
    }
    return response.json().await()
}
