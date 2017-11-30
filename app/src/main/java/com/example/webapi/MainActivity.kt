package com.example.webapi

import android.os.Bundle
import android.support.v7.app.AppCompatActivity
import android.view.View
import android.widget.*
import kotlinx.coroutines.experimental.Job
import kotlinx.coroutines.experimental.Dispatchers
import kotlinx.coroutines.experimental.android.UI
import kotlinx.coroutines.experimental.async
import kotlinx.coroutines.experimental.launch

class MainActivity : AppCompatActivity() {

    private lateinit var baseUrlInput: EditText
    private lateinit var tokenInput: EditText
    private lateinit var refreshButton: Button
    private lateinit var createButton: Button
    private lateinit var updateButton: Button
    private lateinit var deleteButton: Button
    private lateinit var identifiantInput: EditText
    private lateinit var nomInput: EditText
    private lateinit var emailInput: EditText
    private lateinit var statusText: TextView
    private lateinit var loadingIndicator: ProgressBar
    private lateinit var clientsList: ListView

    private val clients = mutableListOf<ClientDto>()
    private val clientLabels = mutableListOf<String>()
    private val activeJobs = mutableListOf<Job>()
    private lateinit var adapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        baseUrlInput = findViewById(R.id.baseUrlInput)
        tokenInput = findViewById(R.id.tokenInput)
        refreshButton = findViewById(R.id.refreshButton)
        createButton = findViewById(R.id.createButton)
        updateButton = findViewById(R.id.updateButton)
        deleteButton = findViewById(R.id.deleteButton)
        identifiantInput = findViewById(R.id.identifiantInput)
        nomInput = findViewById(R.id.nomInput)
        emailInput = findViewById(R.id.emailInput)
        statusText = findViewById(R.id.statusText)
        loadingIndicator = findViewById(R.id.loadingIndicator)
        clientsList = findViewById(R.id.clientsList)

        val emptyView = findViewById<TextView>(R.id.emptyView)
        clientsList.emptyView = emptyView

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, clientLabels)
        clientsList.adapter = adapter

        clientsList.setOnItemClickListener { _, _, position, _ ->
            clients.getOrNull(position)?.let { dto ->
                identifiantInput.setText(dto.identifiant.orEmpty())
                nomInput.setText(dto.nom.orEmpty())
                emailInput.setText(dto.email.orEmpty())
            }
        }

        refreshButton.setOnClickListener { refreshClients() }
        createButton.setOnClickListener { createClient() }
        updateButton.setOnClickListener { updateClient() }
        deleteButton.setOnClickListener { deleteClient() }
    }

    override fun onDestroy() {
        activeJobs.forEach { it.cancel() }
        activeJobs.clear()
        super.onDestroy()
    }

    private fun refreshClients() {
        val service = createService() ?: return
        launchRequest {
            val data = async(Dispatchers.Default) { service.listClients() }.await()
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
        val identifiant = identifiantInput.text.toString().trim()
        val nom = nomInput.text.toString().trim()
        val email = emailInput.text.toString().trim()

        if (identifiant.isEmpty() || nom.isEmpty() || email.isEmpty()) {
            showError("Identifiant, nom et email sont requis.")
            return
        }

        launchRequest {
            async(Dispatchers.Default) {
                service.createClient(ClientDto(identifiant, nom, email))
            }.await()
            clearStatus()
            Toast.makeText(this, "Client cree.", Toast.LENGTH_SHORT).show()
            refreshClients()
        }
    }

    private fun updateClient() {
        val service = createService() ?: return
        val identifiant = identifiantInput.text.toString().trim()
        val nom = nomInput.text.toString().trim()
        val email = emailInput.text.toString().trim()

        if (identifiant.isEmpty()) {
            showError("Identifiant requis pour la mise a jour.")
            return
        }

        launchRequest {
            async(Dispatchers.Default) {
                service.updateClient(identifiant, ClientDto(identifiant, nom, email))
            }.await()
            clearStatus()
            Toast.makeText(this, "Client mis a jour.", Toast.LENGTH_SHORT).show()
            refreshClients()
        }
    }

    private fun deleteClient() {
        val service = createService() ?: return
        val identifiant = identifiantInput.text.toString().trim()

        if (identifiant.isEmpty()) {
            showError("Identifiant requis pour la suppression.")
            return
        }

        launchRequest {
            async(Dispatchers.Default) {
                service.deleteClient(identifiant)
            }.await()
            clearStatus()
            Toast.makeText(this, "Client supprime.", Toast.LENGTH_SHORT).show()
            refreshClients()
        }
    }

    private fun launchRequest(block: suspend () -> Unit) {
        val job = launch(UI) {
            startLoading()
            try {
                block()
            } catch (ex: ApiException) {
                showError("Erreur ${ex.statusCode} : ${ex.message}")
            } catch (ex: Exception) {
                showError(ex.message ?: "Erreur inconnue")
            } finally {
                setLoading(false)
            }
        }
        activeJobs += job
        job.invokeOnCompletion { activeJobs.remove(job) }
    }

    private fun createService(): WebApiClient? {
        val baseUrl = baseUrlInput.text.toString().trim()
        if (baseUrl.isEmpty()) {
            showError("Base URL requise.")
            return null
        }
        val token = tokenInput.text.toString().trim()
        return WebApiClient(baseUrl, token.takeIf { it.isNotEmpty() })
    }

    private fun formatClient(dto: ClientDto): String {
        val (identifiant, nom, email) = dto
        return "${identifiant ?: "(sans identifiant)"} | ${nom ?: "(sans nom)"} | ${email ?: "(sans email)"}"
    }

    private fun showError(message: String) {
        statusText.text = message
        statusText.visibility = View.VISIBLE
    }

    private fun clearStatus() {
        statusText.text = ""
        statusText.visibility = View.GONE
    }

    private fun startLoading() {
        clearStatus()
        statusText.text = getString(R.string.loading)
        statusText.visibility = View.VISIBLE
        setLoading(true)
    }

    private fun setLoading(isLoading: Boolean) {
        loadingIndicator.visibility = if (isLoading) View.VISIBLE else View.GONE
        val enable = !isLoading
        refreshButton.isEnabled = enable
        createButton.isEnabled = enable
        updateButton.isEnabled = enable
        deleteButton.isEnabled = enable
    }
}
