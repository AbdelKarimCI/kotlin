package com.example.billing.desktop

import com.example.billing.domain.BillingService
import com.example.billing.domain.InvoiceStatus
import com.example.billing.domain.NewInvoiceLine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.EventQueue
import java.time.LocalDate
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import javax.swing.DefaultListModel
import javax.swing.JButton
import javax.swing.JFrame
import javax.swing.JList
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTabbedPane
import javax.swing.JTextArea
import javax.swing.ListSelectionModel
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
        add(JScrollPane(list), BorderLayout.CENTER)
        add(
            JButton("Rafraîchir").apply { addActionListener { refreshClients() } },
            BorderLayout.SOUTH
        )
    }

    private fun buildProductsPanel(): JPanel = JPanel(BorderLayout()).apply {
        val list = JList(productsModel).apply {
            selectionMode = ListSelectionModel.SINGLE_SELECTION
        }
        add(JScrollPane(list), BorderLayout.CENTER)
        val actions = JPanel().apply {
            add(JButton("Rafraîchir").apply { addActionListener { refreshProducts() } })
        }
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

        val buttons = JPanel().apply {
            add(JButton("Rafraîchir").apply { addActionListener { refreshInvoices() } })
            add(JButton("Créer une facture d'exemple").apply { addActionListener { createSampleInvoice() } })
        }

        add(JScrollPane(list), BorderLayout.CENTER)
        add(buttons, BorderLayout.NORTH)
        add(JScrollPane(invoiceDetails), BorderLayout.SOUTH)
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
                clientsModel.clear()
                clients.forEach { client ->
                    clientsModel.addElement("${client.fullName} • ${client.email}")
                }
            }
        }
    }

    private fun refreshProducts() {
        scope.launch {
            val products = withContext(Dispatchers.IO) { service.listProducts() }
            SwingUtilities.invokeLater {
                productsModel.clear()
                products.forEach { product ->
                    productsModel.addElement("${product.name} • ${product.unitPrice} ${product.currency}")
                }
            }
        }
    }

    private fun refreshInvoices() {
        scope.launch {
            val invoices = withContext(Dispatchers.IO) { service.listInvoices() }
            SwingUtilities.invokeLater {
                invoicesModel.clear()
                invoices.forEach { (invoice, client) ->
                    invoicesModel.addElement("${invoice.id.take(8)} • ${client.fullName} • ${invoice.totalIncludingVat} ${invoice.currency} • ${invoice.status}")
                }
                invoiceDetails.text = "Sélectionnez une facture pour voir les détails."
            }
        }
    }

    private fun updateInvoiceDetails(selected: String) {
        if (selected.isBlank()) {
            invoiceDetails.text = ""
            return
        }
        scope.launch {
            val invoiceId = selected.substringBefore(" •")
            val invoice = withContext(Dispatchers.IO) { service.getInvoice(invoiceId) }
            SwingUtilities.invokeLater {
                if (invoice == null) {
                    invoiceDetails.text = "Facture introuvable."
                } else {
                    val builder = StringBuilder().apply {
                        appendLine("Facture : ${invoice.invoice.id}")
                        appendLine("Client : ${invoice.client.fullName}")
                        appendLine("Statut : ${invoice.invoice.status}")
                        appendLine("Emission : ${invoice.invoice.issuedOn}")
                        appendLine("Echéance : ${invoice.invoice.dueOn}")
                        appendLine("Lignes :")
                        invoice.invoice.details.forEach { detail ->
                            appendLine("  - ${detail.productId} x${detail.quantity} -> ${detail.lineTotalIncludingVat} ${invoice.invoice.currency}")
                        }
                        appendLine("Total TTC : ${invoice.invoice.totalIncludingVat} ${invoice.invoice.currency}")
                    }
                    invoiceDetails.text = builder.toString()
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
                service.createInvoice(
                    clientId = client.id,
                    lines = listOf(NewInvoiceLine(productId = product.id, quantity = 1)),
                    issuedOn = LocalDate.now().toString(),
                    dueOn = LocalDate.now().plusDays(30).toString(),
                    status = InvoiceStatus.SENT,
                    notes = "Générée depuis l'application desktop."
                )
            }
            refreshInvoices()
            SwingUtilities.invokeLater {
                JOptionPane.showMessageDialog(
                    frame,
                    "Facture créée pour ${client.fullName} avec le produit ${product.name}."
                )
            }
        }
    }
}
