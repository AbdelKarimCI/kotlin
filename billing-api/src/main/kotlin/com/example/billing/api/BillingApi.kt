package com.example.billing.api

import com.example.billing.domain.BillingService
import com.example.billing.domain.Client
import com.example.billing.domain.Invoice
import com.example.billing.domain.InvoiceDetail
import com.example.billing.domain.InvoiceStatus
import com.example.billing.domain.InvoiceWithClient
import com.example.billing.domain.Product
import com.example.billing.domain.issueInvoice
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.HttpStatusCode.Companion.NoContent
import io.ktor.http.HttpStatusCode.Companion.NotFound
import io.ktor.http.HttpStatusCode.Companion.UnprocessableEntity
import io.ktor.resources.Resource
import io.ktor.server.resources.Resources
import io.ktor.server.resources.post
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.netty.EngineMain
import io.ktor.server.plugins.callloging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.cors.routing.anyHost
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.ktor.serialization.kotlinx.json.json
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
    install(Resources)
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
        exception<IllegalArgumentException> { call, cause ->
            call.respond(UnprocessableEntity, mapOf("error" to cause.message))
        }
        exception<NoSuchElementException> { call, cause ->
            call.respond(NotFound, mapOf("error" to cause.message))
        }
        exception<Throwable> { call, cause ->
            environment.log.error("Unhandled error", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                mapOf("error" to (cause.message ?: "Erreur interne"))
            )
        }
    }

    routing {
        get("/") {
            call.respondText("Billing API (Ktor 2.2, Kotlin 1.8)", ContentType.Text.Plain)
        }

        get("/health") {
            call.respond(mapOf("status" to "ok", "modules" to listOf("clients", "products", "invoices", "details")))
        }

        get("/api/snapshot") {
            call.respond(service.snapshot())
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

        route("/api/details") {
            get {
                val invoiceId = call.request.queryParameters["invoiceId"]?.takeIf { it.isNotBlank() }
                call.respond(service.listDetails(invoiceId))
            }
            get("/{lineId}") {
                val lineId = call.parameters["lineId"] ?: error("Identifiant de ligne requis")
                val detail = service.getDetail(lineId) ?: throw NoSuchElementException("Ligne $lineId introuvable")
                call.respond(detail)
            }
            post {
                val payload = call.receiveValidated<InvoiceDetailPayload>()
                val saved = service.saveDetail(payload.toDetail())
                call.respond(HttpStatusCode.Created, saved)
            }
            put("/{lineId}") {
                val lineId = call.parameters["lineId"] ?: error("Identifiant de ligne requis")
                val payload = call.receiveValidated<InvoiceDetailPayload>()
                val saved = service.saveDetail(payload.toDetail(lineId))
                call.respond(saved)
            }
            delete("/{lineId}") {
                val lineId = call.parameters["lineId"] ?: error("Identifiant de ligne requis")
                val deleted = service.removeDetail(lineId)
                call.respond(if (deleted) NoContent else NotFound)
            }
        }

        post<QuickInvoiceResource> { resource ->
            val payload = call.receiveValidated<QuickInvoicePayload>()
            require(payload.lines.isNotEmpty()) { "Au moins une ligne de facture est requise." }
            val saved = withContext(Dispatchers.IO) {
                with(service) {
                    issueInvoice(resource.clientId, currency = payload.currency) {
                        status = payload.status
                        payload.notes?.let(::note)
                        payload.dueInDays?.let { dueInDays(it) }
                        payload.lines.forEach { entry ->
                            line(entry.productId, entry.quantity, entry.discount)
                        }
                    }
                }
            }
            call.respond(HttpStatusCode.Created, saved)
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

@Resource("/api/invoices/{clientId}/quick")
data class QuickInvoiceResource(val clientId: String)

@Serializable
data class QuickInvoicePayload(
    val currency: String = "EUR",
    val status: InvoiceStatus = InvoiceStatus.DRAFT,
    val dueInDays: Int? = null,
    val notes: String? = null,
    val lines: List<QuickInvoiceLinePayload> = emptyList()
)

@Serializable
data class QuickInvoiceLinePayload(
    val productId: String,
    val quantity: Int,
    val discount: Double = 0.0
)

@Serializable
data class InvoiceDetailPayload(
    val lineId: String? = null,
    val invoiceId: String,
    val productId: String,
    val quantity: Int,
    val unitPrice: Double,
    val discount: Double = 0.0,
    val vatRate: Double = 0.2
) {
    fun toDetail(forcedLineId: String? = null): InvoiceDetail {
        require(invoiceId.isNotBlank()) { "invoiceId requis" }
        require(quantity > 0) { "La quantite doit etre positive." }
        return InvoiceDetail(
            lineId = forcedLineId ?: (lineId ?: ""),
            invoiceId = invoiceId,
            productId = productId,
            quantity = quantity,
            unitPrice = unitPrice,
            discount = discount,
            vatRate = vatRate
        )
    }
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
