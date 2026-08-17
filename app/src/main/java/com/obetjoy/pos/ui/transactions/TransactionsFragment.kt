package com.obetjoy.pos.ui.transactions

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.obetjoy.pos.ObetJoyApp
import com.obetjoy.pos.data.entity.TransactionEntity
import com.obetjoy.pos.databinding.DialogReasonBinding
import com.obetjoy.pos.databinding.DialogReceiptBinding
import com.obetjoy.pos.databinding.DialogTransactionDetailBinding
import com.obetjoy.pos.databinding.FragmentTransactionsBinding
import com.obetjoy.pos.model.ReceiptData
import com.obetjoy.pos.repository.PosRepository
import com.obetjoy.pos.util.Constants
import com.obetjoy.pos.util.CurrencyFormatter
import com.obetjoy.pos.util.DateFormatter
import com.obetjoy.pos.util.ReceiptFormatter
import com.obetjoy.pos.util.StatusFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Phase 7 (Riwayat): list, detail, search, filter, reprint, cancel, void. */
class TransactionsFragment : Fragment() {

    private var _binding: FragmentTransactionsBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: PosRepository
    private lateinit var adapter: TransactionAdapter
    private var listJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentTransactionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = (requireActivity().application as ObetJoyApp).repository

        adapter = TransactionAdapter(onClick = ::showDetailDialog)
        binding.recyclerTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerTransactions.adapter = adapter

        binding.editSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = refreshList()
        })
        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, _ -> refreshList() }

        refreshList()
    }

    private fun currentStatusFilter(): String = when {
        binding.chipDraft.isChecked -> Constants.STATUS_DRAFT
        binding.chipCompleted.isChecked -> Constants.STATUS_COMPLETED
        binding.chipCancelled.isChecked -> Constants.STATUS_CANCELLED
        binding.chipVoid.isChecked -> Constants.STATUS_VOID
        else -> ""
    }

    private fun refreshList() {
        val query = binding.editSearch.text?.toString().orEmpty()
        val status = currentStatusFilter()
        listJob?.cancel()
        listJob = viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.observeTransactions(query, status).collect { list ->
                    adapter.submitList(list)
                    binding.textEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun showDetailDialog(transaction: TransactionEntity) {
        val detailBinding = DialogTransactionDetailBinding.inflate(LayoutInflater.from(requireContext()))
        val itemsAdapter = TransactionDetailLineAdapter()
        detailBinding.recyclerItems.layoutManager = LinearLayoutManager(requireContext())
        detailBinding.recyclerItems.adapter = itemsAdapter

        detailBinding.textStatus.text = StatusFormatter.formatTransactionStatus(transaction.status)
        detailBinding.textDate.text = DateFormatter.formatDateTime(transaction.createdAt)
        val summary = listOfNotNull(transaction.customerName, transaction.motorBrand, transaction.motorType, transaction.plateNumber)
        if (summary.isNotEmpty()) {
            detailBinding.textCustomerSummary.visibility = View.VISIBLE
            detailBinding.textCustomerSummary.text = summary.joinToString(" · ")
        }
        detailBinding.textGrandTotal.text = "Total: ${CurrencyFormatter.format(transaction.grandTotal)}"
        if (transaction.status != Constants.STATUS_DRAFT && !transaction.paymentMethod.isNullOrBlank()) {
            detailBinding.textPaymentInfo.visibility = View.VISIBLE
            detailBinding.textPaymentInfo.text =
                "${transaction.paymentMethod} · Bayar ${CurrencyFormatter.format(transaction.paidAmount)} · " +
                    "Kembali ${CurrencyFormatter.format(transaction.changeAmount)}"
        }
        if (transaction.status == Constants.STATUS_VOID && !transaction.voidReason.isNullOrBlank()) {
            detailBinding.textVoidReason.visibility = View.VISIBLE
            detailBinding.textVoidReason.text = "Alasan void: ${transaction.voidReason}"
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(transaction.invoiceNumber)
            .setView(detailBinding.root)
            .setNegativeButton("Tutup", null)
            .create()

        val job = viewLifecycleOwner.lifecycleScope.launch {
            repository.observeCartItems(transaction.id).collect { itemsAdapter.submitList(it) }
        }
        dialog.setOnDismissListener { job.cancel() }

        if (transaction.status == Constants.STATUS_COMPLETED || transaction.status == Constants.STATUS_VOID) {
            detailBinding.buttonReprint.visibility = View.VISIBLE
            detailBinding.buttonReprint.setOnClickListener { showReceipt(transaction.id) }
        }
        if (transaction.status == Constants.STATUS_DRAFT) {
            detailBinding.buttonResume.visibility = View.VISIBLE
            detailBinding.buttonResume.setOnClickListener {
                dialog.dismiss()
                val mainActivity = activity as? com.obetjoy.pos.MainActivity
                if (mainActivity != null) {
                    mainActivity.navigateToKasir(transaction.id)
                }
            }
            detailBinding.buttonCancel.visibility = View.VISIBLE
            detailBinding.buttonCancel.setOnClickListener {
                showReasonDialog(title = "Batalkan Transaksi", required = false) { reason ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        val ok = repository.cancelTransaction(transaction.id, reason)
                        Toast.makeText(requireContext(), if (ok) "Transaksi dibatalkan" else "Gagal membatalkan", Toast.LENGTH_SHORT).show()
                        if (ok) dialog.dismiss()
                    }
                }
            }
        }
        if (transaction.status == Constants.STATUS_COMPLETED) {
            detailBinding.buttonVoid.visibility = View.VISIBLE
            detailBinding.buttonVoid.setOnClickListener {
                showReasonDialog(title = "Void Transaksi", required = true) { reason ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        // required=true di showReasonDialog sudah jamin reason non-blank di sini.
                        val ok = repository.voidTransaction(transaction.id, reason!!)
                        Toast.makeText(requireContext(), if (ok) "Transaksi di-void" else "Gagal void", Toast.LENGTH_SHORT).show()
                        if (ok) dialog.dismiss()
                    }
                }
            }
        }

        dialog.show()
    }

    private fun showReasonDialog(title: String, required: Boolean, onConfirm: (reason: String?) -> Unit) {
        val reasonBinding = DialogReasonBinding.inflate(LayoutInflater.from(requireContext()))
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setView(reasonBinding.root)
            .setPositiveButton("Lanjut") { _, _ ->
                val reason = reasonBinding.editReason.text?.toString()?.trim()
                if (required && reason.isNullOrBlank()) {
                    Toast.makeText(requireContext(), "Alasan wajib diisi", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                onConfirm(reason.takeUnless { it.isNullOrBlank() })
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showReceipt(transactionId: Long) {
        viewLifecycleOwner.lifecycleScope.launch {
            val receipt = repository.buildReceipt(transactionId) ?: return@launch
            val paperWidth = repository.getAppSettings().printerPaperWidth
            showReceiptDialog(receipt, paperWidth)
        }
    }

    private fun showReceiptDialog(receipt: ReceiptData, paperWidth: String) {
        val dividerWidth = if (paperWidth == Constants.PAPER_WIDTH_80MM) 48 else 32
        val receiptBinding = DialogReceiptBinding.inflate(LayoutInflater.from(requireContext()))
        receiptBinding.textReceipt.text = ReceiptFormatter.format(receipt, dividerWidth)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Nota")
            .setView(receiptBinding.root)
            .setNegativeButton("Tutup", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        listJob = null
        _binding = null
    }
}
