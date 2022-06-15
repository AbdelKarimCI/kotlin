package com.example.billing.desktop

import com.example.billing.domain.BillingService
import com.example.billing.domain.InvoiceStatus
import com.example.billing.domain.issueInvoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.EventQueue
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
            JButton("Rafraichir").apply { addActionListener { refreshClients() } },
            BorderLayout.SOUTH
        )
    }

    private fun buildProductsPanel(): JPanel = JPanel(BorderLayout()).apply {
        val list = JList(productsModel).apply {
            selectionMode = ListSelectionModel.SINGLE_SELECTION
        }
        add(JScrollPane(list), BorderLayout.CENTER)
        val actions = JPanel().apply {
            add(JButton("Rafraichir").apply { addActionListener { refreshProducts() } })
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
            add(JButton("Rafraichir").apply { addActionListener { refreshInvoices() } })
            add(JButton("Resume").apply { addActionListener { showSummary() } })
            add(JButton("Creer une facture demo").apply { addActionListener { createSampleInvoice() } })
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
                    clientsModel.addElement("${client.fullName} | ${client.email}")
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
                    productsModel.addElement("${product.name} | ${product.unitPrice} ${product.currency}")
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
                    invoicesModel.addElement("${invoice.id.take(8)} | ${client.fullName} | ${invoice.totalIncludingVat} ${invoice.currency} | ${invoice.status}")
                }
                invoiceDetails.text = "Selectionnez une facture pour voir les details."
            }
        }
    }

    private fun updateInvoiceDetails(selected: String) {
        if (selected.isBlank()) {
            invoiceDetails.text = ""
            return
        }
        scope.launch {
            val invoiceId = selected.substringBefore(" |")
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
                        appendLine("Echeance : ${invoice.invoice.dueOn}")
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
