package com.example.billing.api

import com.example.billing.domain.BillingResult
import com.example.billing.domain.BillingService
import com.example.billing.domain.Client
import com.example.billing.domain.Invoice
import com.example.billing.domain.InvoiceDetail
import com.example.billing.domain.InvoiceStatus
import com.example.billing.domain.InvoiceStatusChange
import com.example.billing.domain.InvoiceWithClient
import com.example.billing.domain.Product
import com.example.billing.domain.issueInvoice
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.HttpStatusCode.Companion.Created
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
import io.ktor.server.plugins.openapi.openAPI
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.plugins.swagger.swaggerUI
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.patch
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
            call.respond(UnprocessableEntity, ErrorResponse(errorMessages(cause.message)))
        }
        exception<NoSuchElementException> { call, cause ->
            call.respond(NotFound, ErrorResponse(errorMessages(cause.message)))
        }
        exception<Throwable> { call, cause ->
            environment.log.error("Unhandled error", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(errorMessages(cause.message ?: "Erreur interne"))
            )
        }
    }

    routing {
        get("/") {
            call.respondText("Billing API (Ktor 2.3.10, Kotlin 2.1)", ContentType.Text.Plain)
        }

        openAPI(path = "openapi") {
            info {
                title = "Billing API"
                version = "1.1.0"
                description = "Démonstration Kotlin 1.9 / Ktor 2.3 avec CRUD facturation."
            }
        }
        swaggerUI(path = "swagger", swaggerFile = "openapi")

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
                call.respondResult(service.getClient(id), notFoundMessage = "Client $id introuvable")
            }
            post {
                val payload = call.receiveValidated<ClientPayload>()
                call.respondResult(
                    service.saveClient(payload.toClient()),
                    successStatus = Created
                )
            }
            put("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                val payload = call.receiveValidated<ClientPayload>()
                call.respondResult(
                    service.saveClient(payload.toClient(id)),
                    notFoundMessage = "Client $id introuvable"
                )
            }
            delete("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                call.respondResult(service.removeClient(id), notFoundMessage = "Client $id introuvable")
            }
        }

        route("/api/products") {
            get {
                call.respond(service.listProducts())
            }
            get("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                call.respondResult(service.getProduct(id), notFoundMessage = "Produit $id introuvable")
            }
            post {
                val payload = call.receiveValidated<ProductPayload>()
                call.respondResult(
                    service.saveProduct(payload.toProduct()),
                    successStatus = Created
                )
            }
            put("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                val payload = call.receiveValidated<ProductPayload>()
                call.respondResult(
                    service.saveProduct(payload.toProduct(id)),
                    notFoundMessage = "Produit $id introuvable"
                )
            }
            delete("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                call.respondResult(service.removeProduct(id), notFoundMessage = "Produit $id introuvable")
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
                call.respondResult(service.getInvoice(id), notFoundMessage = "Facture $id introuvable")
            }
            post {
                val payload = call.receiveValidated<InvoiceDraftPayload>()
                val saved = withContext(Dispatchers.IO) { payload.persist(service) }
                call.respondResult(saved, successStatus = Created)
            }
            put("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                val payload = call.receiveValidated<InvoiceDraftPayload>()
                val saved = withContext(Dispatchers.IO) { payload.persist(service, id) }
                call.respondResult(saved, notFoundMessage = "Facture $id introuvable")
            }
            patch("/{id}/status") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                val payload = call.receiveValidated<InvoiceStatusChange>()
                call.respondResult(
                    service.updateInvoiceStatus(id, payload),
                    notFoundMessage = "Facture $id introuvable"
                )
            }
            delete("/{id}") {
                val id = call.parameters["id"] ?: error("Identifiant requis")
                call.respondResult(service.removeInvoice(id), notFoundMessage = "Facture $id introuvable")
            }
        }

        route("/api/details") {
            get {
                val invoiceId = call.request.queryParameters["invoiceId"]?.takeIf { it.isNotBlank() }
                call.respond(service.listDetails(invoiceId))
            }
            get("/{lineId}") {
                val lineId = call.parameters["lineId"] ?: error("Identifiant de ligne requis")
                call.respondResult(service.getDetail(lineId), notFoundMessage = "Ligne $lineId introuvable")
            }
            post {
                val payload = call.receiveValidated<InvoiceDetailPayload>()
                call.respondResult(
                    service.saveDetail(payload.toDetail()),
                    successStatus = Created
                )
            }
            put("/{lineId}") {
                val lineId = call.parameters["lineId"] ?: error("Identifiant de ligne requis")
                val payload = call.receiveValidated<InvoiceDetailPayload>()
                call.respondResult(
                    service.saveDetail(payload.toDetail(lineId)),
                    notFoundMessage = "Ligne $lineId introuvable"
                )
            }
            delete("/{lineId}") {
                val lineId = call.parameters["lineId"] ?: error("Identifiant de ligne requis")
                call.respondResult(
                    service.removeDetail(lineId),
                    notFoundMessage = "Ligne $lineId introuvable"
                )
            }
        }

        post<QuickInvoiceResource> { resource ->
            val payload = call.receiveValidated<QuickInvoicePayload>()
            require(payload.lines.isNotEmpty()) { "Au moins une ligne de facture est requise." }
            val saved: BillingResult<InvoiceWithClient> = withContext(Dispatchers.IO) {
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
            call.respondResult(
                saved,
                successStatus = Created,
                notFoundMessage = "Client ${resource.clientId} introuvable"
            )
        }
    }
}

@Serializable
data class ErrorResponse(val errors: List<String>)

private suspend fun <T> ApplicationCall.respondResult(
    result: BillingResult<T>,
    successStatus: HttpStatusCode = HttpStatusCode.OK,
    notFoundMessage: String = "Ressource introuvable"
) {
    when (result) {
        is BillingResult.Success -> respond(successStatus, result.value)
        is BillingResult.Invalid -> respond(UnprocessableEntity, ErrorResponse(result.reasons))
        BillingResult.NotFound -> respond(NotFound, ErrorResponse(listOf(notFoundMessage)))
        BillingResult.Deleted -> respond(NoContent)
    }
}

private suspend inline fun <reified T : Any> ApplicationCall.receiveValidated(): T {
    return try {
        receive()
    } catch (ex: Exception) {
        throw IllegalArgumentException("Payload ${T::class.simpleName} invalide : ${ex.message}")
    }
}

private fun errorMessages(vararg values: String?): List<String> =
    values.filterNotNull().ifEmpty { listOf("Erreur inconnue") }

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
    suspend fun persist(service: BillingService, forcedId: String? = null): BillingResult<InvoiceWithClient> {
        val invoiceId = forcedId ?: id.orEmpty()
        if (lines.isEmpty()) {
            return BillingResult.Invalid(listOf("Une facture doit contenir au moins une ligne."))
        }
        val detailsResult = lines.map { it.toInvoiceDetail(invoiceId, service) }
        val errors = detailsResult
            .filterIsInstance<BillingResult.Invalid>()
            .flatMap { it.reasons }
        if (errors.isNotEmpty()) {
            return BillingResult.Invalid(errors)
        }
        val details = detailsResult.mapNotNull { (it as? BillingResult.Success)?.value }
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
    suspend fun toInvoiceDetail(invoiceId: String, service: BillingService): BillingResult<InvoiceDetail> =
        when (val productResult = service.getProduct(productId)) {
            is BillingResult.Success -> {
                val product = productResult.value
                BillingResult.Success(
                    InvoiceDetail(
                        lineId = lineId.orEmpty(),
                        invoiceId = invoiceId,
                        productId = productId,
                        quantity = quantity,
                        unitPrice = unitPrice ?: product.unitPrice,
                        discount = discount,
                        vatRate = vatRate ?: product.vatRate
                    )
                )
            }
            is BillingResult.Invalid -> BillingResult.Invalid(productResult.reasons)
            BillingResult.NotFound -> BillingResult.Invalid(listOf("Produit $productId introuvable"))
            BillingResult.Deleted -> BillingResult.Invalid(listOf("Produit $productId indisponible"))
        }
}
