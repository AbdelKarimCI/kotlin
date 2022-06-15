package com.example.webapi

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.example.webapi.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val clients = mutableListOf<ClientDto>()
    private val clientLabels = mutableListOf<String>()
    private lateinit var adapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, clientLabels)

        with(binding) {
            clientsList.adapter = adapter
            clientsList.emptyView = emptyView
            clientsList.setOnItemClickListener { _, _, position, _ ->
                clients.getOrNull(position)?.let { dto ->
                    identifiantInput.setText(dto.id.orEmpty())
                    nomInput.setText(dto.fullName)
                    emailInput.setText(dto.email)
                }
            }

            refreshButton.setOnClickListener { refreshClients() }
            createButton.setOnClickListener { createClient() }
            updateButton.setOnClickListener { updateClient() }
            deleteButton.setOnClickListener { deleteClient() }
            summaryButton.setOnClickListener { showSummary() }
        }
    }

    private fun refreshClients() {
        val service = createService() ?: return
        launchRequest {
            val data = withContext(Dispatchers.IO) { service.listClients() }
            clients.apply {
                clear()
                addAll(data)
            }
            clientLabels.apply {
                clear()
                addAll(data.map(::formatClient))
            }
            adapter.notifyDataSetChanged()
            clearStatus()
        }
    }

    private fun createClient() {
        val service = createService() ?: return
        val identifiant = binding.identifiantInput.text.toString().trim().takeIf { it.isNotEmpty() }
        val nom = binding.nomInput.text.toString().trim()
        val email = binding.emailInput.text.toString().trim()

        if (nom.isEmpty() || email.isEmpty()) {
            showError("Nom complet et email sont requis.")
            return
        }

        launchRequest {
            withContext(Dispatchers.IO) {
                service.createClient(ClientDto(identifiant, nom, email))
            }
            clearStatus()
            Toast.makeText(this, "Client cree.", Toast.LENGTH_SHORT).show()
            refreshClients()
        }
    }

    private fun updateClient() {
        val service = createService() ?: return
        val identifiant = binding.identifiantInput.text.toString().trim()
        val nom = binding.nomInput.text.toString().trim()
        val email = binding.emailInput.text.toString().trim()

        if (identifiant.isEmpty()) {
            showError("Identifiant requis pour la mise a jour.")
            return
        }

        launchRequest {
            withContext(Dispatchers.IO) {
                service.updateClient(identifiant, ClientDto(identifiant, nom, email))
            }
            clearStatus()
            Toast.makeText(this, "Client mis a jour.", Toast.LENGTH_SHORT).show()
            refreshClients()
        }
    }

    private fun deleteClient() {
        val service = createService() ?: return
        val identifiant = binding.identifiantInput.text.toString().trim()

        if (identifiant.isEmpty()) {
            showError("Identifiant requis pour la suppression.")
            return
        }

        launchRequest {
            withContext(Dispatchers.IO) {
                service.deleteClient(identifiant)
            }
            clearStatus()
            Toast.makeText(this, "Client supprime.", Toast.LENGTH_SHORT).show()
            refreshClients()
        }
    }

    private fun launchRequest(block: suspend () -> Unit) {
        lifecycleScope.launch {
            startLoading()
            try {
                block()
            } catch (ex: ApiException) {
                showError("Erreur ${ex.statusCode} : ${ex.userFacingMessage()}")
            } catch (ex: Exception) {
                showError(ex.message ?: "Erreur inconnue")
            } finally {
                setLoading(false)
            }
        }
    }

    private fun createService(): WebApiClient? {
        val baseUrl = binding.baseUrlInput.text.toString().trim()
        if (baseUrl.isEmpty()) {
            showError("Base URL requise.")
            return null
        }
        val token = binding.tokenInput.text.toString().trim()
        return WebApiClient(baseUrl, token.takeIf { it.isNotEmpty() })
    }

    private fun formatClient(dto: ClientDto): String {
        val identifiant = dto.id ?: "(nouveau)"
        return "$identifiant | ${dto.fullName} | ${dto.email}"
    }

    private fun showSummary() {
        val service = createService() ?: return
        launchRequest {
            val summary = withContext(Dispatchers.IO) { service.invoiceSummary() }
            if (summary.isEmpty()) {
                showStatus("Aucune facture a resumer.")
            } else {
                val message = summary.joinToString(separator = "\n") {
                    "${it.status}: ${it.count} facture(s) -> ${it.totalIncludingVat} EUR"
                }
                showStatus(message)
            }
        }
    }

    private fun showError(message: String) {
        showStatus(message)
    }

    private fun clearStatus() {
        binding.statusText.text = ""
        binding.statusText.isVisible = false
    }

    private fun startLoading() {
        clearStatus()
        binding.statusText.text = getString(R.string.loading)
        binding.statusText.isVisible = true
        setLoading(true)
    }

    private fun setLoading(isLoading: Boolean) {
        binding.loadingIndicator.isVisible = isLoading
        val enable = !isLoading
        binding.refreshButton.isEnabled = enable
        binding.createButton.isEnabled = enable
        binding.updateButton.isEnabled = enable
        binding.deleteButton.isEnabled = enable
        binding.summaryButton.isEnabled = enable
    }

    private fun ApiException.userFacingMessage(): String {
        val raw = message ?: return "Erreur inconnue"
        return try {
            JSONObject(raw).optString("error", raw)
        } catch (_: Exception) {
            raw
        }
    }

    private fun showStatus(message: String) {
        binding.statusText.text = message
        binding.statusText.isVisible = true
    }
}
