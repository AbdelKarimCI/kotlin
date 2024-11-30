package com.example.webapi

import android.os.Bundle
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.example.billing.domain.InvoiceStatus
import com.example.webapi.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.LocalDate

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val clients = mutableListOf<ClientDto>()
    private val products = mutableListOf<ProductDto>()
    private val invoices = mutableListOf<InvoiceWithClientDto>()
    private val itemsLabels = mutableListOf<String>()
    private lateinit var adapter: ArrayAdapter<String>
    private var currentMode = ViewMode.CLIENTS

    private enum class ViewMode {
        CLIENTS,
        PRODUCTS,
        INVOICES
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, itemsLabels)

        with(binding) {
            clientsList.adapter = adapter
            clientsList.emptyView = emptyView
            clientsList.setOnItemClickListener { _, _, position, _ ->
                when (currentMode) {
                    ViewMode.CLIENTS -> clients.getOrNull(position)?.let { dto ->
                        identifiantInput.setText(dto.id.orEmpty())
                        nomInput.setText(dto.fullName)
                        emailInput.setText(dto.email)
                    }
                    ViewMode.PRODUCTS -> products.getOrNull(position)?.let { showProductDialog(it) }
                    ViewMode.INVOICES -> invoices.getOrNull(position)?.let { showInvoiceDialog(it) }
                }
            }

            clientsModeButton.setOnClickListener {
                currentMode = ViewMode.CLIENTS
                updateModeUi()
                refreshClients()
            }
            productsModeButton.setOnClickListener {
                currentMode = ViewMode.PRODUCTS
                updateModeUi()
                refreshProductsList()
            }
            invoicesModeButton.setOnClickListener {
                currentMode = ViewMode.INVOICES
                updateModeUi()
                refreshInvoicesList()
            }

            refreshButton.setOnClickListener { refreshData() }
            createButton.setOnClickListener { createClient() }
            updateButton.setOnClickListener { updateClient() }
            deleteButton.setOnClickListener { deleteClient() }
            summaryButton.setOnClickListener { showSummary() }
            productActionsButton.setOnClickListener { showProductDialog(null) }
            invoiceActionsButton.setOnClickListener { showInvoiceDialog(null) }
            detailActionsButton.setOnClickListener { showDetailDialog() }
        }

        updateModeUi()
    }

    private fun refreshClients() {
        val service = createService() ?: return
        launchRequest {
            val data = withContext(Dispatchers.IO) { service.listClients() }
            clients.apply {
                clear()
                addAll(data)
            }
            itemsLabels.apply {
                clear()
                addAll(data.map(::formatClient))
            }
            adapter.notifyDataSetChanged()
            clearStatus()
        }
    }

    private fun refreshProductsList() {
        val service = createService() ?: return
        launchRequest {
            val data = withContext(Dispatchers.IO) { service.listProducts() }
            products.apply {
                clear()
                addAll(data)
            }
            itemsLabels.apply {
                clear()
                addAll(data.map(::formatProduct))
            }
            adapter.notifyDataSetChanged()
            clearStatus()
        }
    }

    private fun refreshInvoicesList() {
        val service = createService() ?: return
        launchRequest {
            val data = withContext(Dispatchers.IO) { service.listInvoices() }
            invoices.apply {
                clear()
                addAll(data)
            }
            itemsLabels.apply {
                clear()
                addAll(data.map(::formatInvoice))
            }
            adapter.notifyDataSetChanged()
            clearStatus()
        }
    }

    private fun refreshData() {
        when (currentMode) {
            ViewMode.CLIENTS -> refreshClients()
            ViewMode.PRODUCTS -> refreshProductsList()
            ViewMode.INVOICES -> refreshInvoicesList()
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

    private fun formatProduct(dto: ProductDto): String {
        val identifiant = dto.id ?: "(nouveau)"
        return "$identifiant | ${dto.name} | ${dto.unitPrice} ${dto.currency} | TVA ${dto.vatRate}"
    }

    private fun formatInvoice(dto: InvoiceWithClientDto): String {
        val identifiant = dto.invoice.id ?: "(nouveau)"
        val total = dto.invoice.totalIncludingVat
        return "$identifiant | ${dto.client.fullName} | $total ${dto.invoice.currency} | ${dto.invoice.status}"
    }

    private fun updateModeUi() {
        val clientsMode = currentMode == ViewMode.CLIENTS && !binding.loadingIndicator.isVisible
        binding.identifiantInput.isEnabled = clientsMode
        binding.nomInput.isEnabled = clientsMode
        binding.emailInput.isEnabled = clientsMode
        binding.createButton.isEnabled = clientsMode
        binding.updateButton.isEnabled = clientsMode
        binding.deleteButton.isEnabled = clientsMode
        if (!clientsMode) {
            binding.identifiantInput.text?.clear()
            binding.nomInput.text?.clear()
            binding.emailInput.text?.clear()
        }
    }

    private fun showProductDialog(existing: ProductDto?) {
        val context = this
        val padding = (16 * resources.displayMetrics.density).toInt()
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
        }
        val idInput = EditText(context).apply {
            hint = "ID (optionnel)"
            setText(existing?.id.orEmpty())
        }
        val nameInput = EditText(context).apply {
            hint = "Nom du produit"
            setText(existing?.name.orEmpty())
        }
        val priceInput = EditText(context).apply {
            hint = "Prix"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(existing?.unitPrice?.toString() ?: "")
        }
        val currencyInput = EditText(context).apply {
            hint = "Devise"
            setText(existing?.currency ?: "EUR")
        }
        val vatInput = EditText(context).apply {
            hint = "TVA"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(existing?.vatRate?.toString() ?: "0.2")
        }
        val descriptionInput = EditText(context).apply {
            hint = "Description"
            setText(existing?.description.orEmpty())
        }
        val activeCheck = CheckBox(context).apply {
            text = "Actif"
            isChecked = existing?.active ?: true
        }
        listOf(idInput, nameInput, priceInput, currencyInput, vatInput, descriptionInput, activeCheck).forEach {
            layout.addView(it)
        }

        val builder = AlertDialog.Builder(context)
            .setTitle(if (existing == null) "Nouveau produit" else "Modifier le produit")
            .setView(layout)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val name = nameInput.text.toString().trim()
                val price = priceInput.text.toString().trim().toDoubleOrNull()
                if (name.isEmpty() || price == null) {
                    showError("Nom et prix requis.")
                    return@setPositiveButton
                }
                val dto = ProductDto(
                    id = idInput.text.toString().trim().takeIf { it.isNotEmpty() } ?: existing?.id,
                    name = name,
                    unitPrice = price,
                    currency = currencyInput.text.toString().trim().ifEmpty { "EUR" },
                    vatRate = vatInput.text.toString().trim().toDoubleOrNull() ?: 0.2,
                    description = descriptionInput.text.toString().trim().takeIf { it.isNotEmpty() },
                    active = activeCheck.isChecked
                )
                val service = createService() ?: return@setPositiveButton
                launchRequest {
                    withContext(Dispatchers.IO) { service.upsertProduct(dto) }
                    if (currentMode == ViewMode.PRODUCTS) {
                        refreshProductsList()
                    } else {
                        showStatus("Produit enregistre.")
                    }
                }
            }            .setNegativeButton(android.R.string.cancel, null)

        val productId = existing?.id
        if (!productId.isNullOrBlank()) {
            builder.setNeutralButton(getString(R.string.delete)) { _, _ ->
                val service = createService() ?: return@setNeutralButton
                launchRequest {
                    withContext(Dispatchers.IO) { service.deleteProduct(productId) }
                    if (currentMode == ViewMode.PRODUCTS) {
                        refreshProductsList()
                    } else {
                        showStatus("Produit supprime.")
                    }
                }
            }
        }
        builder.show()
    }

    private fun showInvoiceDialog(existing: InvoiceWithClientDto?) {
        val context = this
        val padding = (16 * resources.displayMetrics.density).toInt()
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
        }
        val idInput = EditText(context).apply {
            hint = "ID facture (optionnel)"
            setText(existing?.invoice?.id.orEmpty())
            isEnabled = existing == null
        }
        val clientInput = EditText(context).apply {
            hint = "ID client"
            setText(existing?.invoice?.clientId ?: existing?.client?.id.orEmpty())
        }
        val productInput = EditText(context).apply {
            hint = "Produit"
            setText(existing?.invoice?.details?.firstOrNull()?.productId.orEmpty())
        }
        val quantityInput = EditText(context).apply {
            hint = "Quantite"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(existing?.invoice?.details?.firstOrNull()?.quantity?.toString() ?: "1")
        }
        val priceInput = EditText(context).apply {
            hint = "Prix (optionnel)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(existing?.invoice?.details?.firstOrNull()?.unitPrice?.toString() ?: "")
        }
        val vatInput = EditText(context).apply {
            hint = "TVA (optionnel)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(existing?.invoice?.details?.firstOrNull()?.vatRate?.toString() ?: "")
        }
        val statusSpinner = Spinner(context).apply {
            adapter = ArrayAdapter(
                context,
                android.R.layout.simple_spinner_dropdown_item,
                InvoiceStatus.entries.map { it.name }
            )
            val current = existing?.invoice?.status ?: InvoiceStatus.DRAFT.name
            val index = InvoiceStatus.entries.indexOfFirst { it.name == current }
            if (index >= 0) setSelection(index)
        }
        val currencyInput = EditText(context).apply {
            hint = "Devise"
            setText(existing?.invoice?.currency ?: "EUR")
        }
        val issuedInput = EditText(context).apply {
            hint = "Emise le (YYYY-MM-DD)"
            setText(existing?.invoice?.issuedOn.orEmpty())
        }
        val dueInput = EditText(context).apply {
            hint = "Echeance (YYYY-MM-DD)"
            setText(existing?.invoice?.dueOn.orEmpty())
        }
        val notesInput = EditText(context).apply {
            hint = "Notes"
            setText(existing?.invoice?.notes.orEmpty())
        }
        listOf(
            idInput, clientInput, productInput, quantityInput, priceInput,
            vatInput, statusSpinner, currencyInput, issuedInput, dueInput, notesInput
        ).forEach(layout::addView)

        val builder = AlertDialog.Builder(context)
            .setTitle(if (existing == null) "Nouvelle facture" else "Modifier la facture")
            .setView(layout)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val service = createService() ?: return@setPositiveButton
                val baseInvoice = existing?.invoice
                val clientRaw = clientInput.text.toString().trim()
                val productId = productInput.text.toString().trim()
                val quantity = quantityInput.text.toString().trim().toIntOrNull()
                val priceValue = priceInput.text.toString().trim().toDoubleOrNull()
                val vatValue = vatInput.text.toString().trim().toDoubleOrNull()
                val currencyRaw = currencyInput.text.toString().trim()
                val issuedRaw = issuedInput.text.toString().trim()
                val dueRaw = dueInput.text.toString().trim()
                val notes = notesInput.text.toString().trim().takeUnless { it.isEmpty() }
                val status = (statusSpinner.selectedItem?.toString()?.ifBlank { null }
                    ?: baseInvoice?.status
                    ?: InvoiceStatus.DRAFT.name)
                val invoiceId = idInput.text.toString().trim().takeIf { it.isNotEmpty() } ?: baseInvoice?.id

                val effectiveClient = clientRaw.ifEmpty { baseInvoice?.clientId ?: "" }
                val effectiveCurrency = currencyRaw.ifEmpty { baseInvoice?.currency ?: "EUR" }
                val effectiveIssued = issuedRaw.ifEmpty { baseInvoice?.issuedOn ?: LocalDate.now().toString() }
                val effectiveDue = dueRaw.ifEmpty { baseInvoice?.dueOn ?: LocalDate.now().plusDays(30).toString() }

                val statusOnly = baseInvoice != null &&
                    productId.isEmpty() &&
                    quantity == null &&
                    priceValue == null &&
                    vatValue == null &&
                    effectiveClient == baseInvoice.clientId &&
                    effectiveCurrency == baseInvoice.currency &&
                    effectiveIssued == baseInvoice.issuedOn &&
                    effectiveDue == baseInvoice.dueOn

                launchRequest {
                    if (statusOnly && invoiceId != null) {
                        withContext(Dispatchers.IO) {
                            service.updateInvoiceStatus(invoiceId, status, notes)
                        }
                        if (currentMode == ViewMode.INVOICES) {
                            refreshInvoicesList()
                        } else {
                            showStatus("Statut de la facture mis a jour.")
                        }
                        return@launchRequest
                    }

                    if (effectiveClient.isEmpty() || productId.isEmpty() || quantity == null || quantity <= 0) {
                        showError("Client, produit et quantite requis.")
                        return@launchRequest
                    }

                    val defaults = withContext(Dispatchers.IO) {
                        if (priceValue == null || vatValue == null) service.getProduct(productId) else null
                    }
                    val detail = InvoiceDetailDto(
                        lineId = baseInvoice?.details?.firstOrNull()?.lineId,
                        invoiceId = invoiceId,
                        productId = productId,
                        quantity = quantity,
                        unitPrice = priceValue ?: defaults?.unitPrice ?: 0.0,
                        discount = 0.0,
                        vatRate = vatValue ?: defaults?.vatRate ?: 0.2
                    )
                    val invoice = InvoiceDto(
                        id = invoiceId,
                        clientId = effectiveClient,
                        issuedOn = effectiveIssued,
                        dueOn = effectiveDue,
                        currency = effectiveCurrency,
                        status = status,
                        notes = notes ?: baseInvoice?.notes,
                        details = listOf(detail)
                    )
                    withContext(Dispatchers.IO) { service.upsertInvoice(invoice) }
                    if (currentMode == ViewMode.INVOICES) {
                        refreshInvoicesList()
                    } else {
                        showStatus("Facture enregistree.")
                    }
                }
            }            .setNegativeButton(android.R.string.cancel, null)

        val invoiceId = existing?.invoice?.id
        if (!invoiceId.isNullOrBlank()) {
            builder.setNeutralButton(getString(R.string.delete)) { _, _ ->
                val service = createService() ?: return@setNeutralButton
                launchRequest {
                    withContext(Dispatchers.IO) { service.deleteInvoice(invoiceId) }
                    if (currentMode == ViewMode.INVOICES) {
                        refreshInvoicesList()
                    } else {
                        showStatus("Facture supprimee.")
                    }
                }
            }
        }
        builder.show()
    }

    private fun showDetailDialog() {
        val context = this
        val padding = (16 * resources.displayMetrics.density).toInt()
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
        }
        val lineIdInput = EditText(context).apply {
            hint = "ID ligne (optionnel)"
        }
        val invoiceIdInput = EditText(context).apply {
            hint = "ID facture"
        }
        val productIdInput = EditText(context).apply {
            hint = "ID produit"
        }
        val quantityInput = EditText(context).apply {
            hint = "Quantité"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText("1")
        }
        val priceInput = EditText(context).apply {
            hint = "Prix"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val discountInput = EditText(context).apply {
            hint = "Remise"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText("0.0")
        }
        val vatInput = EditText(context).apply {
            hint = "TVA"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText("0.2")
        }
        listOf(lineIdInput, invoiceIdInput, productIdInput, quantityInput, priceInput, discountInput, vatInput)
            .forEach(layout::addView)

        val builder = AlertDialog.Builder(context)
            .setTitle("Gestion d'une ligne de facture")
            .setView(layout)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val invoiceId = invoiceIdInput.text.toString().trim()
                val productId = productIdInput.text.toString().trim()
                val quantity = quantityInput.text.toString().trim().toIntOrNull()
                val price = priceInput.text.toString().trim().toDoubleOrNull()
                if (invoiceId.isEmpty() || productId.isEmpty() || quantity == null || quantity <= 0 || price == null) {
                    showError("Facture, produit, quantité et prix sont requis.")
                    return@setPositiveButton
                }
                val service = createService() ?: return@setPositiveButton
                val detail = InvoiceDetailDto(
                    lineId = lineIdInput.text.toString().trim().takeIf { it.isNotEmpty() },
                    invoiceId = invoiceId,
                    productId = productId,
                    quantity = quantity,
                    unitPrice = price,
                    discount = discountInput.text.toString().trim().toDoubleOrNull() ?: 0.0,
                    vatRate = vatInput.text.toString().trim().toDoubleOrNull() ?: 0.2
                )
                launchRequest {
                    withContext(Dispatchers.IO) { service.upsertInvoiceDetail(detail) }
                    if (currentMode == ViewMode.INVOICES) {
                        refreshInvoicesList()
                    } else {
                        showStatus("Ligne enregistree.")
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)

        builder.setNeutralButton(getString(R.string.delete)) { _, _ ->
            val lineId = lineIdInput.text.toString().trim()
            if (lineId.isEmpty()) {
                showError("ID ligne requis pour supprimer.")
                return@setNeutralButton
            }
            val service = createService() ?: return@setNeutralButton
            launchRequest {
                withContext(Dispatchers.IO) { service.deleteInvoiceDetail(lineId) }
                if (currentMode == ViewMode.INVOICES) {
                    refreshInvoicesList()
                } else {
                    showStatus("Ligne supprimee.")
                }
            }
        }
        builder.show()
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
        binding.clientsModeButton.isEnabled = enable
        binding.productsModeButton.isEnabled = enable
        binding.invoicesModeButton.isEnabled = enable
        binding.productActionsButton.isEnabled = enable
        binding.invoiceActionsButton.isEnabled = enable
        binding.detailActionsButton.isEnabled = enable
        if (!isLoading) {
            updateModeUi()
        }
    }

    private fun ApiException.userFacingMessage(): String {
        val raw = message ?: return "Erreur inconnue"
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

    private fun showStatus(message: String) {
        binding.statusText.text = message
        binding.statusText.isVisible = true
    }
}
