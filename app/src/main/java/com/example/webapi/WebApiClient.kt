package com.example.webapi

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ClientDto(var identifiant: String?, var nom: String?, var email: String?)

class ApiException(message: String, val statusCode: Int) : Exception(message)

class WebApiClient(private val baseUrl: String, private val bearerToken: String?) {

    fun listClients(): List<ClientDto> {
        val response = request("GET", "api/clients", null)
        if (response.isEmpty()) {
            return emptyList()
        }
        val array = JSONArray(response)
        val clients = ArrayList<ClientDto>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i)
            if (item != null) {
                clients.add(toClient(item))
            }
        }
        return clients
    }

    fun getClient(identifiant: String): ClientDto {
        val response = request("GET", "api/clients/$identifiant", null)
        if (response.isEmpty()) {
            throw ApiException("Client introuvable", 404)
        }
        return toClient(JSONObject(response))
    }

    fun createClient(dto: ClientDto): ClientDto {
        val payload = JSONObject()
        dto.identifiant?.let { payload.put("Identifiant", it) }
        dto.nom?.let { payload.put("Nom", it) }
        dto.email?.let { payload.put("Email", it) }
        val response = request("POST", "api/clients", payload)
        return if (response.isEmpty()) dto else toClient(JSONObject(response))
    }

    fun updateClient(identifiant: String, dto: ClientDto): ClientDto {
        val payload = JSONObject()
        payload.put("Identifiant", identifiant)
        dto.nom?.let { payload.put("Nom", it) }
        dto.email?.let { payload.put("Email", it) }
        val response = request("PUT", "api/clients/$identifiant", payload)
        return if (response.isEmpty()) dto else toClient(JSONObject(response))
    }

    fun deleteClient(identifiant: String) {
        request("DELETE", "api/clients/$identifiant", null)
    }

    private fun request(method: String, relativePath: String, body: JSONObject?): String {
        val connection = openConnection(relativePath)
        try {
            connection.requestMethod = method
            if (body != null) {
                val serialized = body.toString()
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                val writer = OutputStreamWriter(connection.outputStream, "UTF-8")
                try {
                    writer.write(serialized)
                    writer.flush()
                } finally {
                    writer.close()
                }
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = readStream(stream)
            if (status !in 200..299) {
                val message = if (response.isEmpty()) "HTTP $status" else response
                throw ApiException(message, status)
            }
            return response
        } finally {
            connection.disconnect()
        }
    }

    private fun openConnection(relativePath: String): HttpURLConnection {
        val trimmedBase = if (baseUrl.endsWith("/")) baseUrl.substring(0, baseUrl.length - 1) else baseUrl
        val normalizedPath = if (relativePath.startsWith("/")) relativePath.substring(1) else relativePath
        val url = URL("$trimmedBase/$normalizedPath")
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        connection.setRequestProperty("Accept", "application/json")
        if (!bearerToken.isNullOrEmpty()) {
            connection.setRequestProperty("Authorization", "Bearer $bearerToken")
        }
        return connection
    }

    private fun readStream(stream: InputStream?): String {
        if (stream == null) {
            return ""
        }
        val builder = StringBuilder()
        val reader = BufferedReader(InputStreamReader(stream, "UTF-8"))
        try {
            var line = reader.readLine()
            while (line != null) {
                builder.append(line)
                line = reader.readLine()
            }
        } finally {
            reader.close()
        }
        return builder.toString()
    }

    private fun toClient(json: JSONObject): ClientDto {
        return ClientDto(
            json.optString("Identifiant", null),
            json.optString("Nom", null),
            json.optString("Email", null)
        )
    }
}
