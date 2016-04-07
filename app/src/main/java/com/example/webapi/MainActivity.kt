package com.example.webapi

import android.os.AsyncTask
import android.os.Bundle
import android.support.v7.app.AppCompatActivity
import android.view.View
import android.widget.*

data class TaskResult<T>(val data: T? = null, val error: String? = null)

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

    private val clients = ArrayList<ClientDto>()
    private val clientLabels = ArrayList<String>()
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
            if (position >= 0 && position < clients.size) {
                val dto = clients[position]
                identifiantInput.setText(dto.identifiant ?: "")
                nomInput.setText(dto.nom ?: "")
                emailInput.setText(dto.email ?: "")
            }
        }

        refreshButton.setOnClickListener { refreshClients() }
        createButton.setOnClickListener { createClient() }
        updateButton.setOnClickListener { updateClient() }
        deleteButton.setOnClickListener { deleteClient() }
    }

    private fun refreshClients() {
        val service = createService() ?: return
        runTask(showLoading = true, action = { service.listClients() }) { data ->
            clients.clear()
            clients.addAll(data)
            clientLabels.clear()
            for (dto in data) {
                clientLabels.add(formatClient(dto))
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

        runTask(showLoading = true, action = {
            service.createClient(ClientDto(identifiant, nom, email))
        }) {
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

        runTask(showLoading = true, action = {
            service.updateClient(identifiant, ClientDto(identifiant, nom, email))
        }) {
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

        runTask(showLoading = true, action = {
            service.deleteClient(identifiant)
        }) {
            Toast.makeText(this, "Client supprime.", Toast.LENGTH_SHORT).show()
            refreshClients()
        }
    }

    private fun createService(): WebApiClient? {
        val baseUrl = baseUrlInput.text.toString().trim()
        if (baseUrl.isEmpty()) {
            showError("Base URL requise.")
            return null
        }
        val token = tokenInput.text.toString().trim()
        return WebApiClient(baseUrl, if (token.isEmpty()) null else token)
    }

    private fun formatClient(dto: ClientDto): String {
        val identifiant = dto.identifiant ?: "(sans identifiant)"
        val nom = dto.nom ?: "(sans nom)"
        val email = dto.email ?: "(sans email)"
        return "$identifiant | $nom | $email"
    }

    private fun showError(message: String) {
        statusText.text = message
        statusText.visibility = View.VISIBLE
    }

    private fun clearStatus() {
        statusText.text = ""
        statusText.visibility = View.GONE
    }

    private fun setLoading(isLoading: Boolean) {
        loadingIndicator.visibility = if (isLoading) View.VISIBLE else View.GONE
        refreshButton.isEnabled = !isLoading
        createButton.isEnabled = !isLoading
        updateButton.isEnabled = !isLoading
        deleteButton.isEnabled = !isLoading
    }

    private fun <T> runTask(showLoading: Boolean, action: () -> T, onSuccess: (T) -> Unit) {
        object : AsyncTask<Void, Void, TaskResult<T>>() {
            override fun onPreExecute() {
                if (showLoading) {
                    clearStatus()
                    setLoading(true)
                    statusText.text = getString(R.string.loading)
                    statusText.visibility = View.VISIBLE
                }
            }

            override fun doInBackground(vararg params: Void?): TaskResult<T> {
                return try {
                    TaskResult(data = action.invoke())
                } catch (ex: ApiException) {
                    TaskResult(error = "Erreur ${ex.statusCode} : ${ex.message}")
                } catch (ex: Exception) {
                    TaskResult(error = ex.message ?: "Erreur inconnue")
                }
            }

            override fun onPostExecute(result: TaskResult<T>) {
                if (showLoading) {
                    setLoading(false)
                }
                if (result.error != null) {
                    showError(result.error)
                } else if (result.data != null) {
                    clearStatus()
                    onSuccess.invoke(result.data)
                }
            }
        }.execute()
    }
}
