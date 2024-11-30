package com.example.billing.desktop

import com.example.billing.domain.BillingResult
import com.example.billing.domain.BillingService
import com.example.billing.domain.Client
import com.example.billing.domain.InvoiceDetail
import com.example.billing.domain.InvoiceStatus
import com.example.billing.domain.InvoiceStatusChange
import com.example.billing.domain.InvoiceWithClient
import com.example.billing.domain.Product
import com.example.billing.domain.issueInvoice
import com.example.billing.domain.saveInvoiceOrThrow
import com.example.billing.domain.updateInvoiceStatusOrThrow
import com.example.billing.domain.valueOrThrow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.EventQueue
import java.awt.FlowLayout
import java.awt.GridLayout
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import javax.swing.DefaultListModel
import javax.swing.JButton
import javax.swing.JCheckBox
import javax.swing.JComboBox
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JList
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JSpinner
import javax.swing.JTabbedPane
import javax.swing.JTextArea
import javax.swing.JTextField
import javax.swing.ListSelectionModel
import javax.swing.SpinnerNumberModel
import javax.swing.SwingUtilities

fun main() {
    EventQueue.invokeLater {
        BillingDesktopWindow().show()
    }
}

class BillingDesktopWindow(
    private val service: BillingService = BillingService()
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Swing)

    private val clientsModel = DefaultListModel<String>()
    private val productsModel = DefaultListModel<String>()
    private val invoicesModel = DefaultListModel<String>()
    private val invoiceDetails = JTextArea().apply {
        lineWrap = true
        wrapStyleWord = true
        isEditable = false
    }
    private val clientsCache = linkedMapOf<String, Client>()
    private val productsCache = linkedMapOf<String, Product>()
    private val invoicesCache = linkedMapOf<String, InvoiceWithClient>()
    private var currentInvoiceDetails: List<InvoiceDetail> = emptyList()

    private val frame = JFrame("Facturation Kotlin - Desktop (Swing)").apply {
        defaultCloseOperation = JFrame.EXIT_ON_CLOSE
        preferredSize = Dimension(900, 600)
        layout = BorderLayout()
        add(buildTabs(), BorderLayout.CENTER)
        pack()
        setLocationRelativeTo(null)
        addWindowListener(object : WindowAdapter() {
            override fun windowClosing(e: WindowEvent?) {
                scope.cancel()
            }
        })
    }

    fun show() {
        frame.isVisible = true
        refreshAll()
    }

    private fun buildTabs(): JTabbedPane = JTabbedPane().apply {
        addTab("Clients", buildClientsPanel())
        addTab("Produits", buildProductsPanel())
        addTab("Factures", buildInvoicesPanel())
    }

    private fun buildClientsPanel(): JPanel = JPanel(BorderLayout()).apply {
        val list = JList(clientsModel).apply {
            selectionMode = ListSelectionModel.SINGLE_SELECTION
        }
        val actions = JPanel(FlowLayout(FlowLayout.LEFT)).apply {
            add(JButton("Rafraîchir").apply { addActionListener { refreshClients() } })
            add(JButton("Ajouter").apply { addActionListener { openClientDialog() } })
            add(JButton("Modifier").apply { addActionListener { editClient(list) } })
            add(JButton("Supprimer").apply { addActionListener { deleteClient(list) } })
        }
        add(JScrollPane(list), BorderLayout.CENTER)
        add(actions, BorderLayout.SOUTH)
    }

    private fun buildProductsPanel(): JPanel = JPanel(BorderLayout()).apply {
        val list = JList(productsModel).apply {
            selectionMode = ListSelectionModel.SINGLE_SELECTION
        }
        val actions = JPanel(FlowLayout(FlowLayout.LEFT)).apply {
            add(JButton("Rafraîchir").apply { addActionListener { refreshProducts() } })
            add(JButton("Ajouter").apply { addActionListener { openProductDialog() } })
            add(JButton("Modifier").apply { addActionListener { editProduct(list) } })
            add(JButton("Supprimer").apply { addActionListener { deleteProduct(list) } })
        }
        add(JScrollPane(list), BorderLayout.CENTER)
        add(actions, BorderLayout.SOUTH)
    }

    private fun buildInvoicesPanel(): JPanel = JPanel(BorderLayout()).apply {
        val list = JList(invoicesModel).apply {
            selectionMode = ListSelectionModel.SINGLE_SELECTION
            addListSelectionListener { event ->
                if (!event.valueIsAdjusting) {
                    updateInvoiceDetails(this.selectedValue ?: "")
                }
            }
        }

        val buttons = JPanel(FlowLayout(FlowLayout.LEFT)).apply {
            add(JButton("Rafraîchir").apply { addActionListener { refreshInvoices() } })
            add(JButton("Résumé").apply { addActionListener { showSummary() } })
            add(JButton("Nouvelle facture").apply { addActionListener { openInvoiceDialog() } })
            add(JButton("Facture aléatoire").apply { addActionListener { createSampleInvoice() } })
            add(JButton("Mettre à jour").apply { addActionListener { updateInvoiceStatus(list) } })
            add(JButton("Supprimer").apply { addActionListener { deleteInvoice(list) } })
            add(JButton("Ajouter ligne").apply { addActionListener { addLineToInvoice(list) } })
            add(JButton("Supprimer ligne").apply { addActionListener { removeLineFromInvoice(list) } })
        }

        val detailsScroll = JScrollPane(invoiceDetails).apply {
            preferredSize = Dimension(800, 200)
        }

        add(JScrollPane(list), BorderLayout.CENTER)
        add(buttons, BorderLayout.NORTH)
        add(detailsScroll, BorderLayout.SOUTH)
    }

    private fun openClientDialog(existing: Client? = null) {
        val title = if (existing == null) "Nouveau client" else "Modifier un client"
        val nameField = JTextField(existing?.fullName.orEmpty())
        val emailField = JTextField(existing?.email.orEmpty())
        val addressField = JTextField(existing?.address.orEmpty())
        val phoneField = JTextField(existing?.phone.orEmpty())
        val notesField = JTextField(existing?.notes.orEmpty())
        val panel = JPanel(GridLayout(0, 2, 8, 4)).apply {
            add(JLabel("Nom complet"))
            add(nameField)
            add(JLabel("Email"))
            add(emailField)
            add(JLabel("Adresse"))
            add(addressField)
            add(JLabel("Téléphone"))
            add(phoneField)
            add(JLabel("Notes"))
            add(notesField)
        }
        val result = JOptionPane.showConfirmDialog(
            frame,
            panel,
            title,
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        )
        if (result == JOptionPane.OK_OPTION) {
            val name = nameField.text.trim()
            val email = emailField.text.trim()
            if (name.isEmpty() || email.isEmpty()) {
                showInfo("Nom complet et email sont requis.")
                return
            }
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    service.saveClient(
                        Client(
                            id = existing?.id ?: "",
                            fullName = name,
                            email = email,
                            address = addressField.text.trim().ifBlank { null },
                            phone = phoneField.text.trim().ifBlank { null },
                            notes = notesField.text.trim().ifBlank { null }
                        )
                    ).valueOrThrow("Client invalide.")
                }
                refreshClients()
                SwingUtilities.invokeLater {
                    showInfo("Client ${saved.fullName} enregistré.")
                }
            }
        }
    }

    private fun editClient(list: JList<String>) {
        val id = selectedIdOf(list) ?: run {
            showInfo("Sélectionnez un client.")
            return
        }
        val client = clientsCache[id] ?: run {
            showInfo("Client $id introuvable.")
            return
        }
        openClientDialog(client)
    }

    private fun deleteClient(list: JList<String>) {
        val id = selectedIdOf(list) ?: run {
            showInfo("Sélectionnez un client.")
            return
        }
        val confirm = JOptionPane.showConfirmDialog(
            frame,
            "Supprimer le client $id ?",
            "Confirmation",
            JOptionPane.OK_CANCEL_OPTION
        )
        if (confirm != JOptionPane.OK_OPTION) return
        scope.launch {
            val result = withContext(Dispatchers.IO) { service.removeClient(id) }
            refreshClients()
            SwingUtilities.invokeLater {
                when (result) {
                    BillingResult.Deleted -> showInfo("Client supprimé.")
                    BillingResult.NotFound -> showInfo("Client introuvable.")
                    is BillingResult.Invalid -> showInfo(result.reasons.joinToString("; "))
                    is BillingResult.Success -> showInfo("Client supprimé.")
                }
            }
        }
    }

    private fun openProductDialog(existing: Product? = null) {
        val title = if (existing == null) "Nouveau produit" else "Modifier un produit"
        val nameField = JTextField(existing?.name.orEmpty())
        val currencyField = JTextField(existing?.currency ?: "EUR")
        val priceSpinner = JSpinner(SpinnerNumberModel(existing?.unitPrice ?: 0.0, 0.0, 1_000_000.0, 1.0))
        val vatSpinner = JSpinner(SpinnerNumberModel(existing?.vatRate ?: 0.2, 0.0, 1.0, 0.01))
        val descriptionField = JTextField(existing?.description.orEmpty())
        val activeBox = JCheckBox("Actif", existing?.isActive ?: true)
        val panel = JPanel(GridLayout(0, 2, 8, 4)).apply {
            add(JLabel("Nom"))
            add(nameField)
            add(JLabel("Devise"))
            add(currencyField)
            add(JLabel("Prix"))
            add(priceSpinner)
            add(JLabel("TVA"))
            add(vatSpinner)
            add(JLabel("Description"))
            add(descriptionField)
            add(JLabel("État"))
            add(activeBox)
        }
        val result = JOptionPane.showConfirmDialog(
            frame,
            panel,
            title,
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        )
        if (result == JOptionPane.OK_OPTION) {
            val name = nameField.text.trim()
            if (name.isEmpty()) {
                showInfo("Le nom est requis.")
                return
            }
            val price = (priceSpinner.value as Number).toDouble()
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    service.saveProduct(
                        Product(
                            id = existing?.id ?: "",
                            name = name,
                            unitPrice = price,
                            currency = currencyField.text.trim().ifBlank { "EUR" },
                            vatRate = (vatSpinner.value as Number).toDouble(),
                            description = descriptionField.text.trim().ifBlank { null },
                            isActive = activeBox.isSelected
                        )
                    ).valueOrThrow("Produit invalide.")
                }
                refreshProducts()
                SwingUtilities.invokeLater {
                    showInfo("Produit ${saved.name} enregistré.")
                }
            }
        }
    }

    private fun editProduct(list: JList<String>) {
        val id = selectedIdOf(list) ?: run {
            showInfo("Sélectionnez un produit.")
            return
        }
        val product = productsCache[id] ?: run {
            showInfo("Produit $id introuvable.")
            return
        }
        openProductDialog(product)
    }

    private fun deleteProduct(list: JList<String>) {
        val id = selectedIdOf(list) ?: run {
            showInfo("Sélectionnez un produit.")
            return
        }
        val confirm = JOptionPane.showConfirmDialog(
            frame,
            "Supprimer le produit $id ?",
            "Confirmation",
            JOptionPane.OK_CANCEL_OPTION
        )
        if (confirm != JOptionPane.OK_OPTION) return
        scope.launch {
            val result = withContext(Dispatchers.IO) { service.removeProduct(id) }
            refreshProducts()
            SwingUtilities.invokeLater {
                when (result) {
                    BillingResult.Deleted -> showInfo("Produit supprimé.")
                    BillingResult.NotFound -> showInfo("Produit introuvable.")
                    is BillingResult.Invalid -> showInfo(result.reasons.joinToString("; "))
                    is BillingResult.Success -> showInfo("Produit supprimé.")
                }
            }
        }
    }

    private fun openInvoiceDialog() {
        scope.launch {
            val (clients, products) = withContext(Dispatchers.IO) {
                service.listClients() to service.listProducts()
            }
            SwingUtilities.invokeLater {
                showInvoiceDialog(clients, products)
            }
        }
    }

    private fun showInvoiceDialog(clients: List<Client>, products: List<Product>) {
        if (clients.isEmpty() || products.isEmpty()) {
            showInfo("Clients et produits sont nécessaires pour créer une facture.")
            return
        }
        val clientCombo = JComboBox(clients.map { "${it.fullName} (${it.id.take(6)})" }.toTypedArray())
        val productCombo = JComboBox(products.map { "${it.name} (${it.id.take(6)})" }.toTypedArray())
        val quantitySpinner = JSpinner(SpinnerNumberModel(1, 1, 500, 1))
        val discountSpinner = JSpinner(SpinnerNumberModel(0.0, 0.0, 0.95, 0.05))
        val statusCombo = JComboBox(InvoiceStatus.entries.toTypedArray())
        val currencyField = JTextField("EUR")
        val dueSpinner = JSpinner(SpinnerNumberModel(30, 1, 365, 1))
        val panel = JPanel(GridLayout(0, 2, 8, 4)).apply {
            add(JLabel("Client"))
            add(clientCombo)
            add(JLabel("Produit"))
            add(productCombo)
            add(JLabel("Quantité"))
            add(quantitySpinner)
            add(JLabel("Remise"))
            add(discountSpinner)
            add(JLabel("Statut"))
            add(statusCombo)
            add(JLabel("Devise"))
            add(currencyField)
            add(JLabel("Délai (jours)"))
            add(dueSpinner)
        }
        val result = JOptionPane.showConfirmDialog(
            frame,
            panel,
            "Nouvelle facture",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        )
        if (result != JOptionPane.OK_OPTION) return
        val client = clients[clientCombo.selectedIndex]
        val product = products[productCombo.selectedIndex]
        val qty = (quantitySpinner.value as Number).toInt()
        val discount = (discountSpinner.value as Number).toDouble()
        val status = statusCombo.selectedItem as InvoiceStatus
        val currency = currencyField.text.trim().ifBlank { "EUR" }
        val dueInDays = (dueSpinner.value as Number).toInt()

        scope.launch {
            withContext(Dispatchers.IO) {
                with(service) {
                    issueInvoice(client.id, currency = currency) {
                        this.status = status
                        dueInDays(dueInDays)
                        line(product.id, qty, discount)
                    }
                }
            }
            refreshInvoices()
            SwingUtilities.invokeLater {
                showInfo("Facture créée pour ${client.fullName}.")
            }
        }
    }

    private fun updateInvoiceStatus(list: JList<String>) {
        val id = selectedIdOf(list) ?: run {
            showInfo("Selectionnez une facture.")
            return
        }
        val invoice = invoicesCache[id]?.invoice ?: run {
            showInfo("Facture $id introuvable.")
            return
        }
        val statusCombo = JComboBox(InvoiceStatus.entries.toTypedArray()).apply {
            selectedItem = invoice.status
        }
        val currencyField = JTextField(invoice.currency)
        val issuedField = JTextField(invoice.issuedOn)
        val dueField = JTextField(invoice.dueOn)
        val notesField = JTextField(invoice.notes.orEmpty())
        val panel = JPanel(GridLayout(0, 2, 8, 4)).apply {
            add(JLabel("Statut"))
            add(statusCombo)
            add(JLabel("Devise"))
            add(currencyField)
            add(JLabel("Emise le"))
            add(issuedField)
            add(JLabel("Echeance"))
            add(dueField)
            add(JLabel("Notes"))
            add(notesField)
        }
        val result = JOptionPane.showConfirmDialog(
            frame,
            panel,
            "Mettre a jour la facture",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        )
        if (result != JOptionPane.OK_OPTION) return
        scope.launch {
            val newStatus = statusCombo.selectedItem as InvoiceStatus
            val newCurrency = currencyField.text.trim().ifBlank { invoice.currency }
            val newIssued = issuedField.text.trim().ifBlank { invoice.issuedOn }
            val newDue = dueField.text.trim().ifBlank { invoice.dueOn }
            val noteInput = notesField.text.trim()
            val normalizedNote = noteInput.ifEmpty { null }
            withContext(Dispatchers.IO) {
                val onlyStatusChanged = newCurrency == invoice.currency &&
                    newIssued == invoice.issuedOn &&
                    newDue == invoice.dueOn
                if (onlyStatusChanged) {
                    val noteChange = if (noteInput == invoice.notes.orEmpty()) null else noteInput
                    service.updateInvoiceStatusOrThrow(
                        id,
                        InvoiceStatusChange(
                            status = newStatus,
                            note = noteChange
                        )
                    )
                } else {
                    service.saveInvoiceOrThrow(
                        invoice.copy(
                            status = newStatus,
                            currency = newCurrency,
                            issuedOn = newIssued,
                            dueOn = newDue,
                            notes = normalizedNote
                        )
                    )
                }
            }
            refreshInvoices()
            SwingUtilities.invokeLater {
                showInfo("Facture $id mise a jour.")
            }
        }
    }
    private fun deleteInvoice(list: JList<String>) {
        val id = selectedIdOf(list) ?: run {
            showInfo("Sélectionnez une facture.")
            return
        }
        val confirm = JOptionPane.showConfirmDialog(
            frame,
            "Supprimer la facture $id ?",
            "Confirmation",
            JOptionPane.OK_CANCEL_OPTION
        )
        if (confirm != JOptionPane.OK_OPTION) return
        scope.launch {
            val result = withContext(Dispatchers.IO) { service.removeInvoice(id) }
            refreshInvoices()
            SwingUtilities.invokeLater {
                when (result) {
                    BillingResult.Deleted -> showInfo("Facture supprimée.")
                    BillingResult.NotFound -> showInfo("Facture introuvable.")
                    is BillingResult.Invalid -> showInfo(result.reasons.joinToString("; "))
                    is BillingResult.Success -> showInfo("Facture supprimée.")
                }
            }
        }
    }

    private fun addLineToInvoice(list: JList<String>) {
        val invoiceId = selectedIdOf(list) ?: run {
            showInfo("Sélectionnez une facture.")
            return
        }
        scope.launch {
            val products = withContext(Dispatchers.IO) { service.listProducts() }
            SwingUtilities.invokeLater {
                if (products.isEmpty()) {
                    showInfo("Aucun produit disponible.")
                    return@invokeLater
                }
                val productCombo = JComboBox(products.map { "${it.name} (${it.id.take(6)})" }.toTypedArray())
                val qtySpinner = JSpinner(SpinnerNumberModel(1, 1, 500, 1))
                val discountSpinner = JSpinner(SpinnerNumberModel(0.0, 0.0, 0.95, 0.05))
                val priceField = JTextField(products.first().unitPrice.toString())
                val vatField = JTextField(products.first().vatRate.toString())
                productCombo.addActionListener {
                    val product = products[productCombo.selectedIndex]
                    priceField.text = product.unitPrice.toString()
                    vatField.text = product.vatRate.toString()
                }
                val panel = JPanel(GridLayout(0, 2, 8, 4)).apply {
                    add(JLabel("Produit"))
                    add(productCombo)
                    add(JLabel("Quantité"))
                    add(qtySpinner)
                    add(JLabel("Remise"))
                    add(discountSpinner)
                    add(JLabel("Prix"))
                    add(priceField)
                    add(JLabel("TVA"))
                    add(vatField)
                }
                val result = JOptionPane.showConfirmDialog(
                    frame,
                    panel,
                    "Ajouter une ligne",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE
                )
                if (result != JOptionPane.OK_OPTION) return@invokeLater
                val product = products[productCombo.selectedIndex]
                val quantity = (qtySpinner.value as Number).toInt()
                val discount = (discountSpinner.value as Number).toDouble()
                val price = priceField.text.trim().toDoubleOrNull() ?: product.unitPrice
                val vat = vatField.text.trim().toDoubleOrNull() ?: product.vatRate

                scope.launch {
                    withContext(Dispatchers.IO) {
                        service.saveDetail(
                            InvoiceDetail(
                                lineId = "",
                                invoiceId = invoiceId,
                                productId = product.id,
                                quantity = quantity,
                                unitPrice = price,
                                discount = discount,
                                vatRate = vat
                            )
                        ).valueOrThrow("Ligne invalide.")
                    }
                    refreshInvoices()
                    updateInvoiceDetails(invoiceId)
                    SwingUtilities.invokeLater {
                        showInfo("Ligne ajoutée à la facture.")
                    }
                }
            }
        }
    }

    private fun removeLineFromInvoice(list: JList<String>) {
        val invoiceId = selectedIdOf(list) ?: run {
            showInfo("Sélectionnez une facture.")
            return
        }
        if (currentInvoiceDetails.isEmpty()) {
            showInfo("Aucune ligne à supprimer. Sélectionnez d'abord une facture.")
            return
        }
        val options = currentInvoiceDetails.map { "${it.lineId} | ${it.productId} x${it.quantity}" }
        val selection = JOptionPane.showInputDialog(
            frame,
            "Sélectionnez la ligne à supprimer",
            "Supprimer une ligne",
            JOptionPane.PLAIN_MESSAGE,
            null,
            options.toTypedArray(),
            options.firstOrNull()
        ) as? String ?: return
        val lineId = selection.substringBefore(" |")
        scope.launch {
            val result = withContext(Dispatchers.IO) { service.removeDetail(lineId) }
            refreshInvoices()
            updateInvoiceDetails(invoiceId)
            SwingUtilities.invokeLater {
                when (result) {
                    BillingResult.Deleted -> showInfo("Ligne supprimée.")
                    BillingResult.NotFound -> showInfo("Ligne introuvable.")
                    is BillingResult.Invalid -> showInfo(result.reasons.joinToString("; "))
                    is BillingResult.Success -> showInfo("Ligne supprimée.")
                }
            }
        }
    }

    private fun selectedIdOf(list: JList<String>): String? =
        list.selectedValue?.substringBefore(" |")?.takeIf { it.isNotBlank() }

    private fun showInfo(message: String) {
        if (SwingUtilities.isEventDispatchThread()) {
            JOptionPane.showMessageDialog(frame, message)
        } else {
            SwingUtilities.invokeLater { JOptionPane.showMessageDialog(frame, message) }
        }
    }

    private fun refreshAll() {
        refreshClients()
        refreshProducts()
        refreshInvoices()
    }

    private fun refreshClients() {
        scope.launch {
            val clients = withContext(Dispatchers.IO) { service.listClients() }
            SwingUtilities.invokeLater {
                clientsCache.clear()
                clientsModel.clear()
                clients.forEach { client ->
                    clientsCache[client.id] = client
                    clientsModel.addElement("${client.id} | ${client.fullName} | ${client.email}")
                }
            }
        }
    }

    private fun refreshProducts() {
        scope.launch {
            val products = withContext(Dispatchers.IO) { service.listProducts() }
            SwingUtilities.invokeLater {
                productsCache.clear()
                productsModel.clear()
                products.forEach { product ->
                    productsCache[product.id] = product
                    productsModel.addElement("${product.id} | ${product.name} | ${product.unitPrice} ${product.currency}")
                }
            }
        }
    }

    private fun refreshInvoices() {
        scope.launch {
            val invoices = withContext(Dispatchers.IO) { service.listInvoices() }
            SwingUtilities.invokeLater {
                invoicesCache.clear()
                invoicesModel.clear()
                invoices.forEach { entry ->
                    invoicesCache[entry.invoice.id] = entry
                    invoicesModel.addElement(
                        "${entry.invoice.id} | ${entry.client.fullName} | ${entry.invoice.totalIncludingVat} ${entry.invoice.currency} | ${entry.invoice.status}"
                    )
                }
                currentInvoiceDetails = emptyList()
                invoiceDetails.text = "Sélectionnez une facture pour voir les détails."
            }
        }
    }

    private fun updateInvoiceDetails(selected: String) {
        if (selected.isBlank()) {
            currentInvoiceDetails = emptyList()
            invoiceDetails.text = ""
            return
        }
        scope.launch {
            val invoiceId = selected.substringBefore(" |")
            val result = withContext(Dispatchers.IO) { service.getInvoice(invoiceId) }
            SwingUtilities.invokeLater {
                when (val outcome = result) {
                    is BillingResult.Success -> {
                        val invoice = outcome.value
                        invoicesCache[invoice.invoice.id] = invoice
                        currentInvoiceDetails = invoice.invoice.details
                        val builder = StringBuilder().apply {
                            appendLine("Facture : ${invoice.invoice.id}")
                            appendLine("Client : ${invoice.client.fullName}")
                            appendLine("Statut : ${invoice.invoice.status}")
                            appendLine("Emission : ${invoice.invoice.issuedOn}")
                            appendLine("Echeance : ${invoice.invoice.dueOn}")
                            appendLine("Lignes :")
                            invoice.invoice.details.forEach { detail ->
                                appendLine(
                                    "  - ${detail.lineId} | ${detail.productId} x${detail.quantity} -> ${detail.lineTotalIncludingVat} ${invoice.invoice.currency}"
                                )
                            }
                            appendLine("Total TTC : ${invoice.invoice.totalIncludingVat} ${invoice.invoice.currency}")
                        }
                        invoiceDetails.text = builder.toString()
                    }
                    BillingResult.NotFound -> {
                        currentInvoiceDetails = emptyList()
                        invoiceDetails.text = "Facture introuvable."
                    }
                    is BillingResult.Invalid -> {
                        currentInvoiceDetails = emptyList()
                        invoiceDetails.text = outcome.reasons.joinToString("; ")
                    }
                    BillingResult.Deleted -> {
                        currentInvoiceDetails = emptyList()
                        invoiceDetails.text = "Facture supprimée."
                    }
                }
            }
        }
    }

    private fun createSampleInvoice() {
        scope.launch {
            val clients = withContext(Dispatchers.IO) { service.listClients() }
            val products = withContext(Dispatchers.IO) { service.listProducts() }
            if (clients.isEmpty() || products.isEmpty()) {
                SwingUtilities.invokeLater {
                    JOptionPane.showMessageDialog(frame, "Clients ou produits indisponibles.")
                }
                return@launch
            }
            val client = clients.random()
            val product = products.random()
            withContext(Dispatchers.IO) {
                with(service) {
                    issueInvoice(client.id) {
                        status = InvoiceStatus.SENT
                        note("Generee depuis l application desktop.")
                        dueInDays(21)
                        line(product.id, 1)
                    }
                }
            }
            refreshInvoices()
            SwingUtilities.invokeLater {
                JOptionPane.showMessageDialog(
                    frame,
                    "Facture cree pour ${client.fullName} avec le produit ${product.name}."
                )
            }
        }
    }

    private fun showSummary() {
        scope.launch {
            val summary = withContext(Dispatchers.IO) { service.invoiceSummary() }
            val message = if (summary.isEmpty()) {
                "Pas de factures a resumer."
            } else {
                summary.joinToString(separator = "\n") {
                    "- ${it.status}: ${it.count} factures pour ${it.totalIncludingVat} EUR"
                }
            }
            SwingUtilities.invokeLater {
                JOptionPane.showMessageDialog(frame, message, "Resume des factures", JOptionPane.INFORMATION_MESSAGE)
            }
        }
    }
}
