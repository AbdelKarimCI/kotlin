package com.example.billing.api

import com.example.billing.domain.BillingService
import com.example.billing.domain.Client
import com.example.billing.domain.Invoice
import com.example.billing.domain.InvoiceDetail
import com.example.billing.domain.InvoiceStatus
import com.example.billing.domain.InvoiceWithClient
import com.example.billing.domain.Product
import io.ktor.application.Application
import io.ktor.application.call
import io.ktor.application.ApplicationCall
import io.ktor.application.install
import io.ktor.features.CORS
import io.ktor.features.CallLogging
import io.ktor.features.ContentNegotiation
import io.ktor.features.StatusPages
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.HttpStatusCode.Companion.NotFound
import io.ktor.http.HttpStatusCode.Companion.NoContent
import io.ktor.http.HttpStatusCode.Companion.UnprocessableEntity
import io.ktor.request.receive
import io.ktor.response.respond
import io.ktor.response.respondText
import io.ktor.routing.delete
import io.ktor.routing.get
import io.ktor.routing.post
import io.ktor.routing.put
import io.ktor.routing.route
import io.ktor.routing.routing
import io.ktor.serialization.json
import io.ktor.server.netty.EngineMain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() {
    val service = BillingService()

    install(CallLogging)
    install(CORS) {
        anyHost()
    }
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                prettyPrint = true
                encodeDefaults = true
            }
        )
    }
    install(StatusPages) {
        exception<IllegalArgumentException> { cause ->
            call.respond(UnprocessableEntity, mapOf("error" to cause.message))
        }
        exception<NoSuchElementException> { cause ->
            call.respond(NotFound, mapOf("error" to cause.message))
        }
        exception<Throwable> { cause ->
            environment.log.error("Unhandled error", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                mapOf("error" to (cause.message ?: "Erreur interne"))
            )
        }
    }

    routing {
        get("/") {
            call.respondText("Billing API (Ktor 1.6)", ContentType.Text.Plain)
        }

        get("/health") {
            call.respond(mapOf("status" to "ok", "modules" to listOf("clients", "products", "invoices")))
        }

        route("/api/clients") {
            get {
                call.respond(service.listClients())
            }
            get("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                val client = service.getClient(id) ?: throw NoSuchElementException("Client $id introuvable")
                call.respond(client)
            }
            post {
                val payload = call.receiveValidated<ClientPayload>()
                val saved = service.saveClient(payload.toClient())
                call.respond(HttpStatusCode.Created, saved)
            }
            put("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                val payload = call.receiveValidated<ClientPayload>()
                val saved = service.saveClient(payload.toClient(id))
                call.respond(saved)
            }
            delete("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                val deleted = service.removeClient(id)
                call.respond(if (deleted) NoContent else NotFound)
            }
        }

        route("/api/products") {
            get {
                call.respond(service.listProducts())
            }
            get("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                val product = service.getProduct(id) ?: throw NoSuchElementException("Produit $id introuvable")
                call.respond(product)
            }
            post {
                val payload = call.receiveValidated<ProductPayload>()
                val saved = service.saveProduct(payload.toProduct())
                call.respond(HttpStatusCode.Created, saved)
            }
            put("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                val payload = call.receiveValidated<ProductPayload>()
                val saved = service.saveProduct(payload.toProduct(id))
                call.respond(saved)
            }
            delete("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                val deleted = service.removeProduct(id)
                call.respond(if (deleted) NoContent else NotFound)
            }
        }

        route("/api/invoices") {
            get {
                call.respond(service.listInvoices())
            }
            get("/summary/status") {
                call.respond(service.invoiceSummary())
            }
            get("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                val invoice = service.getInvoice(id) ?: throw NoSuchElementException("Facture $id introuvable")
                call.respond(invoice)
            }
            post {
                val payload = call.receiveValidated<InvoiceDraftPayload>()
                val saved = withContext(Dispatchers.IO) { payload.persist(service) }
                call.respond(HttpStatusCode.Created, saved)
            }
            put("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                val payload = call.receiveValidated<InvoiceDraftPayload>()
                val saved = withContext(Dispatchers.IO) { payload.persist(service, id) }
                call.respond(saved)
            }
            delete("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                val deleted = service.removeInvoice(id)
                call.respond(if (deleted) NoContent else NotFound)
            }
        }
    }
}

private suspend inline fun <reified T : Any> ApplicationCall.receiveValidated(): T {
    return try {
        receive()
    } catch (ex: Exception) {
        throw IllegalArgumentException("Payload ${T::class.simpleName} invalide : ${ex.message}")
    }
}

@Serializable
data class ClientPayload(
    val id: String? = null,
    val fullName: String,
    val email: String,
    val address: String? = null,
    val phone: String? = null,
    val notes: String? = null
) {
    fun toClient(forcedId: String? = null) = Client(
        id = forcedId ?: (id ?: ""),
        fullName = fullName,
        email = email,
        address = address,
        phone = phone,
        notes = notes
    )
}

@Serializable
data class ProductPayload(
    val id: String? = null,
    val name: String,
    val unitPrice: Double,
    val currency: String = "EUR",
    val vatRate: Double = 0.2,
    val description: String? = null,
    val active: Boolean = true
) {
    fun toProduct(forcedId: String? = null) = Product(
        id = forcedId ?: (id ?: ""),
        name = name,
        unitPrice = unitPrice,
        currency = currency,
        vatRate = vatRate,
        description = description,
        isActive = active
    )
}

@Serializable
data class InvoiceDraftPayload(
    val id: String? = null,
    val clientId: String,
    val issuedOn: String,
    val dueOn: String,
    val currency: String = "EUR",
    val status: InvoiceStatus = InvoiceStatus.DRAFT,
    val notes: String? = null,
    val lines: List<InvoiceLinePayload> = emptyList()
) {
    suspend fun persist(service: BillingService, forcedId: String? = null): InvoiceWithClient {
        val invoiceId = forcedId ?: id.orEmpty()
        val details = lines.map { it.toInvoiceDetail(invoiceId, service) }
        val invoice = Invoice(
            id = invoiceId,
            clientId = clientId,
            issuedOn = issuedOn,
            dueOn = dueOn,
            currency = currency,
            status = status,
            details = details,
            notes = notes
        )
        return service.saveInvoice(invoice)
    }
}

@Serializable
data class InvoiceLinePayload(
    val lineId: String? = null,
    val productId: String,
    val quantity: Int,
    val discount: Double = 0.0,
    val unitPrice: Double? = null,
    val vatRate: Double? = null
) {
    suspend fun toInvoiceDetail(invoiceId: String, service: BillingService): InvoiceDetail {
        val product = service.getProduct(productId)
            ?: throw IllegalArgumentException("Produit $productId introuvable")

        val effectiveUnitPrice = unitPrice ?: product.unitPrice
        val effectiveVatRate = vatRate ?: product.vatRate

        return InvoiceDetail(
            lineId = lineId.orEmpty(),
            invoiceId = invoiceId,
            productId = productId,
            quantity = quantity,
            unitPrice = effectiveUnitPrice,
            discount = discount,
            vatRate = effectiveVatRate
        )
    }
}
