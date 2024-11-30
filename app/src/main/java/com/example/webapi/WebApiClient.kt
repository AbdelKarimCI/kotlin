package com.example.webapi

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

@JvmInline
value class JsonString(val raw: String) {
    val isBlank: Boolean get() = raw.isBlank()

    fun takeUnlessBlank(): String? = raw.takeUnless { it.isBlank() }

    fun asJsonArray(): JSONArray = JSONArray(raw)

    fun asJsonObject(): JSONObject = JSONObject(raw)

    override fun toString(): String = raw
}

data class ClientDto(
    var id: String?,
    var fullName: String,
    var email: String,
    var address: String? = null,
    var phone: String? = null,
    var notes: String? = null
)

data class ProductDto(
    var id: String?,
    var name: String,
    var unitPrice: Double,
    var currency: String = "EUR",
    var vatRate: Double = 0.2,
    var description: String? = null,
    var active: Boolean = true
)

data class InvoiceDetailDto(
    var lineId: String?,
    var invoiceId: String?,
    var productId: String,
    var quantity: Int,
    var unitPrice: Double,
    var discount: Double,
    var vatRate: Double,
    var lineTotalExcludingVat: Double = 0.0,
    var lineTotalVat: Double = 0.0,
    var lineTotalIncludingVat: Double = 0.0
)

data class InvoiceDto(
    var id: String?,
    var clientId: String,
    var issuedOn: String,
    var dueOn: String,
    var currency: String,
    var status: String,
    var notes: String? = null,
    var totalExcludingVat: Double = 0.0,
    var totalVat: Double = 0.0,
    var totalIncludingVat: Double = 0.0,
    var details: List<InvoiceDetailDto> = emptyList()
)

data class InvoiceWithClientDto(
    val invoice: InvoiceDto,
    val client: ClientDto
)

data class InvoiceSummaryDto(
    val status: String,
    val count: Int,
    val totalIncludingVat: Double
)

class ApiException(message: String, val statusCode: Int) : Exception(message)

class WebApiClient(private val baseUrl: String, private val bearerToken: String?) {

    // region Clients
    fun listClients(): List<ClientDto> = requestArray("GET", "api/clients", null) { it.toClient() }

    fun getClient(id: String): ClientDto? =
        requestObject("GET", "api/clients/$id", null)?.toClient()

    fun createClient(dto: ClientDto): ClientDto =
        requestObject("POST", "api/clients", dto.toJson())?.toClient()
            ?: dto

    fun updateClient(id: String, dto: ClientDto): ClientDto =
        requestObject("PUT", "api/clients/$id", dto.copy(id = id).toJson())?.toClient()
            ?: dto

    fun deleteClient(id: String) {
        requestRaw("DELETE", "api/clients/$id", null)
    }
    // endregion

    // region Products
    fun listProducts(): List<ProductDto> =
        requestArray("GET", "api/products", null) { it.toProduct() }

    fun getProduct(id: String): ProductDto? =
        requestObject("GET", "api/products/$id", null)?.toProduct()

    fun upsertProduct(dto: ProductDto): ProductDto {
        val body = dto.toJson()
        val path = dto.id?.takeIf { it.isNotBlank() }?.let { "api/products/$it" } ?: "api/products"
        val method = if (dto.id.isNullOrBlank()) "POST" else "PUT"
        return requestObject(method, path, body)?.toProduct() ?: dto
    }

    fun deleteProduct(id: String) {
        requestRaw("DELETE", "api/products/$id", null)
    }
    // endregion

    // region Invoices
    fun listInvoices(): List<InvoiceWithClientDto> =
        requestArray("GET", "api/invoices", null) { it.toInvoiceWithClient() }

    fun getInvoice(id: String): InvoiceWithClientDto? =
        requestObject("GET", "api/invoices/$id", null)?.toInvoiceWithClient()

    fun upsertInvoice(dto: InvoiceDto): InvoiceWithClientDto? {
        val body = dto.toJson()
        val path = dto.id?.takeIf { it.isNotBlank() }?.let { "api/invoices/$it" } ?: "api/invoices"
        val method = if (dto.id.isNullOrBlank()) "POST" else "PUT"
        return requestObject(method, path, body)?.toInvoiceWithClient()
    }

    fun updateInvoiceStatus(id: String, status: String, note: String?): InvoiceWithClientDto? {
        val body = JSONObject().apply {
            put("status", status)
            note?.let { put("note", it) }
        }
        return requestObject("PATCH", "api/invoices/$id/status", body)?.toInvoiceWithClient()
    }

    fun deleteInvoice(id: String) {
        requestRaw("DELETE", "api/invoices/$id", null)
    }

    fun invoiceSummary(): List<InvoiceSummaryDto> =
        requestArray("GET", "api/invoices/summary/status", null) { it.toInvoiceSummary() }
    // endregion

    // region Invoice details
    fun listInvoiceDetails(invoiceId: String? = null): List<InvoiceDetailDto> {
        val path = if (invoiceId.isNullOrBlank()) {
            "api/details"
        } else {
            "api/details?invoiceId=$invoiceId"
        }
        return requestArray("GET", path, null) { it.toInvoiceDetail() }
    }

    fun upsertInvoiceDetail(dto: InvoiceDetailDto): InvoiceDetailDto =
        requestObject(
            if (dto.lineId.isNullOrBlank()) "POST" else "PUT",
            if (dto.lineId.isNullOrBlank()) "api/details" else "api/details/${dto.lineId}",
            dto.toJson()
        )?.toInvoiceDetail() ?: dto

    fun deleteInvoiceDetail(lineId: String) {
        requestRaw("DELETE", "api/details/$lineId", null)
    }
    // endregion

    private fun requestObject(method: String, relativePath: String, body: JSONObject?): JSONObject? {
        val response = requestRaw(method, relativePath, body)
        return response.takeUnlessBlank()?.let { JSONObject(it) }
    }

    private fun <T> requestArray(
        method: String,
        relativePath: String,
        body: JSONObject?,
        converter: (JSONObject) -> T
    ): List<T> {
        val response = requestRaw(method, relativePath, body)
        if (response.isBlank) return emptyList()
        val array = response.asJsonArray()
        return buildList {
            for (index in 0 until array.length()) {
                array.optJSONObject(index)?.let { add(converter(it)) }
            }
        }
    }

    private fun requestRaw(method: String, relativePath: String, body: JSONObject?): JsonString {
        val connection = openConnection(relativePath)
        return try {
            connection.requestMethod = method
            body?.let { json ->
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(json.toString())
                    writer.flush()
                }
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = JsonString(readStream(stream))
            if (status !in 200..299) {
                val message = if (!response.isBlank) response.toReadableError() else "HTTP $status"
                throw ApiException(message, status)
            }
            response
        } finally {
            connection.disconnect()
        }
    }

    private fun JsonString.toReadableError(): String {
        if (isBlank) return "Erreur inconnue"
        return try {
            val payload = JSONObject(raw)
            when {
                payload.has("errors") -> {
                    payload.optJSONArray("errors")?.let { array ->
                        if (array.length() == 0) {
                            payload.optString("errors", raw)
                        } else {
                            buildString {
                                for (index in 0 until array.length()) {
                                    if (index > 0) append('\n')
                                    append(array.optString(index, "Erreur inconnue"))
                                }
                            }
                        }
                    } ?: payload.optString("errors", raw)
                }
                payload.has("error") -> payload.optString("error", raw)
                else -> raw
            }
        } catch (_: Exception) {
            raw
        }
    }

    private fun ClientDto.toJson(): JSONObject = JSONObject().apply {
        id?.takeIf { it.isNotBlank() }?.let { put("id", it) }
        put("fullName", fullName)
        put("email", email)
        address?.let { put("address", it) }
        phone?.let { put("phone", it) }
        notes?.let { put("notes", it) }
    }

    private fun ProductDto.toJson(): JSONObject = JSONObject().apply {
        id?.takeIf { it.isNotBlank() }?.let { put("id", it) }
        put("name", name)
        put("unitPrice", unitPrice)
        put("currency", currency)
        put("vatRate", vatRate)
        put("active", active)
        description?.let { put("description", it) }
    }

    private fun InvoiceDetailDto.toJson(): JSONObject = JSONObject().apply {
        lineId?.takeIf { it.isNotBlank() }?.let { put("lineId", it) }
        invoiceId?.let { put("invoiceId", it) }
        put("productId", productId)
        put("quantity", quantity)
        put("unitPrice", unitPrice)
        put("discount", discount)
        put("vatRate", vatRate)
    }

    private fun InvoiceDto.toJson(): JSONObject = JSONObject().apply {
        id?.takeIf { it.isNotBlank() }?.let { put("id", it) }
        put("clientId", clientId)
        put("issuedOn", issuedOn)
        put("dueOn", dueOn)
        put("currency", currency)
        put("status", status)
        put("notes", notes)
        put("details", JSONArray().apply { details.forEach { put(it.toJson()) } })
    }

    private fun JSONObject.toClient(): ClientDto = ClientDto(
        id = optString("id", null),
        fullName = optString("fullName"),
        email = optString("email"),
        address = optString("address", null),
        phone = optString("phone", null),
        notes = optString("notes", null)
    )

    private fun JSONObject.toProduct(): ProductDto = ProductDto(
        id = optString("id", null),
        name = optString("name"),
        unitPrice = optDouble("unitPrice"),
        currency = optString("currency", "EUR"),
        vatRate = optDouble("vatRate", 0.2),
        description = optString("description", null),
        active = optBoolean("active", true)
    )

    private fun JSONObject.toInvoiceDetail(): InvoiceDetailDto = InvoiceDetailDto(
        lineId = optString("lineId", null),
        invoiceId = optString("invoiceId", null),
        productId = optString("productId"),
        quantity = optInt("quantity"),
        unitPrice = optDouble("unitPrice"),
        discount = optDouble("discount"),
        vatRate = optDouble("vatRate"),
        lineTotalExcludingVat = optDouble("lineTotalExcludingVat", 0.0),
        lineTotalVat = optDouble("lineTotalVat", 0.0),
        lineTotalIncludingVat = optDouble("lineTotalIncludingVat", 0.0)
    )

    private fun JSONObject.toInvoice(): InvoiceDto = InvoiceDto(
        id = optString("id", null),
        clientId = optString("clientId"),
        issuedOn = optString("issuedOn"),
        dueOn = optString("dueOn"),
        currency = optString("currency", "EUR"),
        status = optString("status"),
        notes = optString("notes", null),
        totalExcludingVat = optDouble("totalExcludingVat", 0.0),
        totalVat = optDouble("totalVat", 0.0),
        totalIncludingVat = optDouble("totalIncludingVat", 0.0),
        details = optJSONArray("details")?.toDetailList() ?: emptyList()
    )

    private fun JSONObject.toInvoiceWithClient(): InvoiceWithClientDto =
        InvoiceWithClientDto(
            invoice = getJSONObject("invoice").toInvoice(),
            client = getJSONObject("client").toClient()
        )

    private fun JSONObject.toInvoiceSummary(): InvoiceSummaryDto = InvoiceSummaryDto(
        status = optString("status"),
        count = optInt("count"),
        totalIncludingVat = optDouble("totalIncludingVat", 0.0)
    )

    private fun JSONArray.toDetailList(): List<InvoiceDetailDto> = buildList {
        for (index in 0 until length()) {
            optJSONObject(index)?.let { add(it.toInvoiceDetail()) }
        }
    }

    private fun openConnection(relativePath: String): HttpURLConnection {
        val trimmedBase = baseUrl.trimEnd('/')
        val normalizedPath = relativePath.trimStart('/')
        val url = URL("$trimmedBase/$normalizedPath")
        return (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("Accept", "application/json")
            bearerToken?.takeIf { it.isNotBlank() }?.let {
                setRequestProperty("Authorization", "Bearer $it")
            }
        }
    }

    private fun readStream(stream: InputStream?): String {
        if (stream == null) {
            return ""
        }
        val builder = StringBuilder()
        BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
            while (true) {
                val line = reader.readLine() ?: break
                builder.append(line)
            }
        }
        return builder.toString()
    }
}
