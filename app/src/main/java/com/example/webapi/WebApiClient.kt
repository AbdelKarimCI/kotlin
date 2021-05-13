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

data class ClientDto(var identifiant: String?, var nom: String?, var email: String?)

class ApiException(message: String, val statusCode: Int) : Exception(message)

class WebApiClient(private val baseUrl: String, private val bearerToken: String?) {

    fun listClients(): List<ClientDto> {
        val response = request("GET", "api/clients", null)
        if (response.isBlank) {
            return emptyList()
        }
        val array = response.asJsonArray()
        return buildList {
            for (index in 0 until array.length()) {
                array.optJSONObject(index)?.let { add(toClient(it)) }
            }
        }
    }

    fun getClient(identifiant: String): ClientDto {
        val response = request("GET", "api/clients/$identifiant", null)
        if (response.isBlank) {
            throw ApiException("Client introuvable", 404)
        }
        return toClient(response.asJsonObject())
    }

    fun createClient(dto: ClientDto): ClientDto {
        val payload = dto.toJson()
        val response = request("POST", "api/clients", payload)
        return response.toClientOr(dto)
    }

    fun updateClient(identifiant: String, dto: ClientDto): ClientDto {
        val payload = dto.copy(identifiant = identifiant).toJson()
        val response = request("PUT", "api/clients/$identifiant", payload)
        return response.toClientOr(dto)
    }

    fun deleteClient(identifiant: String) {
        request("DELETE", "api/clients/$identifiant", null)
    }

    private fun request(method: String, relativePath: String, body: JSONObject?): JsonString {
        val connection = openConnection(relativePath)
        return try {
            connection.requestMethod = method
            body?.let { json ->
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                OutputStreamWriter(connection.outputStream, "UTF-8").use { writer ->
                    writer.write(json.toString())
                    writer.flush()
                }
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = JsonString(readStream(stream))
            if (status !in 200..299) {
                val message = response.takeUnlessBlank() ?: "HTTP $status"
                throw ApiException(message, status)
            }
            response
        } finally {
            connection.disconnect()
        }
    }

    private fun ClientDto.toJson(): JSONObject = JSONObject().apply {
        identifiant?.let { put("Identifiant", it) }
        nom?.let { put("Nom", it) }
        email?.let { put("Email", it) }
    }

    private fun JsonString.toClientOr(fallback: ClientDto): ClientDto =
        takeUnlessBlank()?.let { toClient(JSONObject(it)) } ?: fallback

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
        BufferedReader(InputStreamReader(stream, "UTF-8")).use { reader ->
            while (true) {
                val line = reader.readLine() ?: break
                builder.append(line)
            }
        }
        return builder.toString()
    }

    private fun toClient(json: JSONObject): ClientDto = ClientDto(
        json.optString("Identifiant", null),
        json.optString("Nom", null),
        json.optString("Email", null)
    )
}
