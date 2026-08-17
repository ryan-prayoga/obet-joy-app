package com.obetjoy.pos.ui.kasir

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
import com.obetjoy.pos.MainActivity
import com.obetjoy.pos.ObetJoyApp
import com.obetjoy.pos.R
import com.obetjoy.pos.data.entity.ProductEntity
import com.obetjoy.pos.data.entity.ServiceEntity
import com.obetjoy.pos.data.entity.TransactionEntity
import com.obetjoy.pos.data.entity.TransactionItemEntity
import com.obetjoy.pos.databinding.DialogCustomerInfoBinding
import com.obetjoy.pos.databinding.DialogItemPickerBinding
import com.obetjoy.pos.databinding.DialogPaymentBinding
import com.obetjoy.pos.databinding.DialogReceiptBinding
import com.obetjoy.pos.databinding.FragmentKasirBinding
import com.obetjoy.pos.model.CompleteResult
import com.obetjoy.pos.model.ReceiptData
import com.obetjoy.pos.repository.PosRepository
import com.obetjoy.pos.util.Constants
import com.obetjoy.pos.util.CurrencyFormatter
import com.obetjoy.pos.util.ReceiptFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class KasirFragment : Fragment() {

    private var _binding: FragmentKasirBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: PosRepository
    private lateinit var cartAdapter: CartAdapter

    private var currentTransactionId: Long? = null
    private var transactionJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentKasirBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = (requireActivity().application as ObetJoyApp).repository

        cartAdapter = CartAdapter(
            onIncrement = { item ->
                mutateExisting {
                    repository.updateCartItemQty(item.transactionId, item.id, item.qty + 1)
                }
            },
            onDecrement = { item ->
                mutateExisting {
                    val ok = repository.updateCartItemQty(item.transactionId, item.id, item.qty - 1)
                    if (!ok) {
                        Toast.makeText(
                            requireContext(),
                            "Barang sudah dipakai (${item.usedQty} pcs). Undo di tab Stok terlebih dahulu.",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            },
            onRemove = { item ->
                mutateExisting {
                    val ok = repository.removeCartItem(item.transactionId, item.id)
                    if (!ok) {
                        Toast.makeText(
                            requireContext(),
                            "Tidak bisa dihapus: ${item.usedQty} pcs sudah dipakai. Undo di tab Stok terlebih dahulu.",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            },
        )
        binding.recyclerCart.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerCart.adapter = cartAdapter

        binding.buttonAddProduct.setOnClickListener { showProductPicker() }
        binding.buttonAddService.setOnClickListener { showServicePicker() }
        binding.buttonCustomerInfo.setOnClickListener { showCustomerInfoDialog() }
        binding.buttonNewTransaction.setOnClickListener { resetDraft() }
        binding.buttonCompleteTransaction.setOnClickListener { startCompleteFlow() }

        // Pulihkan ID draft dari argument navigasi atau savedInstanceState
        val savedId = savedInstanceState?.getLong(KEY_TRANSACTION_ID)?.takeIf { it > 0 }
        val argId = arguments?.getLong(MainActivity.ARG_TRANSACTION_ID)?.takeIf { it > 0 }
        val initialId = savedId ?: argId

        if (initialId != null) {
            currentTransactionId = initialId
            bindTransaction(initialId)
        } else {
            // Cek apakah ada draft aktif terakhir yang belum selesai
            viewLifecycleOwner.lifecycleScope.launch {
                val latest = repository.getLatestDraft()
                if (latest != null) {
                    currentTransactionId = latest.id
                    bindTransaction(latest.id)
                } else {
                    renderEmptyDraft()
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        currentTransactionId?.let { outState.putLong(KEY_TRANSACTION_ID, it) }
    }

    /** Draft dibuat kalau belum ada, lalu [action] dijalankan dan flow di-bind kalau ini mutasi pertama. */
    private fun mutateDraft(action: suspend (transactionId: Long) -> Unit) {
        viewLifecycleOwner.lifecycleScope.launch {
            val wasNull = currentTransactionId == null
            val draft = repository.ensureDraft(currentTransactionId)
            currentTransactionId = draft.id
            action(draft.id)
            if (wasNull) bindTransaction(draft.id)
        }
    }

    /** Dipakai untuk mutasi item cart yang sudah pasti draft-nya ada (item itu sendiri buktinya). */
    private fun mutateExisting(action: suspend () -> Unit) {
        viewLifecycleOwner.lifecycleScope.launch { action() }
    }

    private fun bindTransaction(transactionId: Long) {
        transactionJob?.cancel()
        transactionJob = viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    repository.observeTransaction(transactionId).collect { tx ->
                        if (tx != null) {
                            renderHeader(tx)
                        } else {
                            renderEmptyDraft()
                        }
                    }
                }
                launch {
                    repository.observeCartItems(transactionId).collect(::renderCart)
                }
            }
        }
    }

    private fun renderHeader(tx: TransactionEntity) {
        binding.textInvoice.text = tx.invoiceNumber
        val summary = listOfNotNull(tx.customerName, tx.motorBrand, tx.motorType, tx.plateNumber)
        if (summary.isEmpty()) {
            binding.textCustomerSummary.visibility = View.GONE
        } else {
            binding.textCustomerSummary.visibility = View.VISIBLE
            binding.textCustomerSummary.text = summary.joinToString(" · ")
        }
        binding.textSubtotalProduct.text = "Subtotal Barang: ${CurrencyFormatter.format(tx.subtotalProduct)}"
        binding.textSubtotalService.text = "Subtotal Jasa: ${CurrencyFormatter.format(tx.subtotalService)}"
        binding.textGrandTotal.text = "Total: ${CurrencyFormatter.format(tx.grandTotal)}"
    }

    private fun renderCart(items: List<TransactionItemEntity>) {
        cartAdapter.submitList(items)
        binding.textEmptyCart.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun renderEmptyDraft() {
        binding.textInvoice.text = "Draft baru — tambah barang/jasa untuk mulai"
        binding.textCustomerSummary.visibility = View.GONE
        binding.textSubtotalProduct.text = "Subtotal Barang: ${CurrencyFormatter.format(0)}"
        binding.textSubtotalService.text = "Subtotal Jasa: ${CurrencyFormatter.format(0)}"
        binding.textGrandTotal.text = "Total: ${CurrencyFormatter.format(0)}"
        cartAdapter.submitList(emptyList())
        binding.textEmptyCart.visibility = View.VISIBLE
    }

    /** Membuat draft transaksi baru secara eksplisit. */
    private fun resetDraft() {
        viewLifecycleOwner.lifecycleScope.launch {
            val newDraft = repository.createNewDraftExplicitly()
            currentTransactionId = newDraft.id
            bindTransaction(newDraft.id)
            Toast.makeText(requireContext(), "Draft baru dibuat: ${newDraft.invoiceNumber}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showProductPicker() {
        val pickerBinding = DialogItemPickerBinding.inflate(LayoutInflater.from(requireContext()))
        val adapter = PickerProductAdapter(onClick = { product -> addProductToCart(product) })
        pickerBinding.recyclerPicker.layoutManager = LinearLayoutManager(requireContext())
        pickerBinding.recyclerPicker.adapter = adapter

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Tambah Barang")
            .setView(pickerBinding.root)
            .setNegativeButton("Tutup", null)
            .create()

        var searchJob: Job? = null
        fun search(query: String) {
            searchJob?.cancel()
            searchJob = viewLifecycleOwner.lifecycleScope.launch {
                val flow = if (query.isBlank()) repository.observeActiveProducts() else repository.searchActiveProducts(query)
                flow.collect { list ->
                    adapter.submitList(list)
                    pickerBinding.textEmptyPicker.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
        pickerBinding.editSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = search(s?.toString().orEmpty())
        })
        search("")

        dialog.setOnDismissListener { searchJob?.cancel() }
        dialog.show()
    }

    private fun showServicePicker() {
        val pickerBinding = DialogItemPickerBinding.inflate(LayoutInflater.from(requireContext()))
        val adapter = PickerServiceAdapter(onClick = { service -> addServiceToCart(service) })
        pickerBinding.recyclerPicker.layoutManager = LinearLayoutManager(requireContext())
        pickerBinding.recyclerPicker.adapter = adapter

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Tambah Jasa")
            .setView(pickerBinding.root)
            .setNegativeButton("Tutup", null)
            .create()

        var searchJob: Job? = null
        fun search(query: String) {
            searchJob?.cancel()
            searchJob = viewLifecycleOwner.lifecycleScope.launch {
                val flow = if (query.isBlank()) repository.observeActiveServices() else repository.searchActiveServices(query)
                flow.collect { list ->
                    adapter.submitList(list)
                    pickerBinding.textEmptyPicker.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
        pickerBinding.editSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = search(s?.toString().orEmpty())
        })
        search("")

        dialog.setOnDismissListener { searchJob?.cancel() }
        dialog.show()
    }

    private fun addProductToCart(product: ProductEntity) {
        mutateDraft { transactionId -> repository.addProductToCart(transactionId, product) }
    }

    private fun addServiceToCart(service: ServiceEntity) {
        mutateDraft { transactionId -> repository.addServiceToCart(transactionId, service) }
    }

    private fun startCompleteFlow() {
        val transactionId = currentTransactionId
        if (transactionId == null) {
            Toast.makeText(requireContext(), "Keranjang masih kosong", Toast.LENGTH_SHORT).show()
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val items = repository.getActiveCartItems(transactionId)
            if (items.isEmpty()) {
                Toast.makeText(requireContext(), "Keranjang masih kosong", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val markResult = repository.markAllUsed(transactionId)
            if (markResult.failed.isNotEmpty()) {
                Toast.makeText(
                    requireContext(),
                    "Stok tidak cukup untuk: ${markResult.failed.joinToString(", ")}. Beresin di tab Stok dulu.",
                    Toast.LENGTH_LONG,
                ).show()
                return@launch
            }
            val transaction = repository.getTransaction(transactionId) ?: return@launch
            showPaymentDialog(transactionId, transaction.grandTotal)
        }
    }

    private fun showPaymentDialog(transactionId: Long, grandTotal: Long) {
        val paymentBinding = DialogPaymentBinding.inflate(LayoutInflater.from(requireContext()))
        paymentBinding.textTotal.text = "Total: ${CurrencyFormatter.format(grandTotal)}"
        paymentBinding.editPaidAmount.setText(grandTotal.toString())

        fun setPaid(amount: Long) {
            paymentBinding.editPaidAmount.setText(amount.toString())
            paymentBinding.editPaidAmount.setSelection(paymentBinding.editPaidAmount.text?.length ?: 0)
        }

        paymentBinding.chipExact.setOnClickListener { setPaid(grandTotal) }

        // Setup quick cash suggestion chips
        val quickAmounts = calculateQuickCashSuggestions(grandTotal)
        val quickChips = listOf(paymentBinding.chipQuick1, paymentBinding.chipQuick2, paymentBinding.chipQuick3)
        quickChips.forEach { it.visibility = View.GONE }
        quickAmounts.take(3).forEachIndexed { index, amount ->
            val chip = quickChips[index]
            chip.visibility = View.VISIBLE
            chip.text = CurrencyFormatter.formatPlain(amount)
            chip.setOnClickListener { setPaid(amount) }
        }

        fun updateChange() {
            val paid = paymentBinding.editPaidAmount.text?.toString()?.toLongOrNull() ?: 0L
            paymentBinding.textChange.text = "Kembalian: ${CurrencyFormatter.format((paid - grandTotal).coerceAtLeast(0))}"
        }
        paymentBinding.editPaidAmount.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = updateChange()
        })
        updateChange()

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Bayar")
            .setView(paymentBinding.root)
            .setPositiveButton("Selesaikan") { _, _ ->
                val paid = paymentBinding.editPaidAmount.text?.toString()?.toLongOrNull()
                if (paid == null || paid < 0) {
                    Toast.makeText(requireContext(), "Jumlah bayar tidak valid", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val method = when (paymentBinding.radioPaymentMethod.checkedRadioButtonId) {
                    R.id.radioTransfer -> Constants.PAYMENT_TRANSFER
                    R.id.radioQris -> Constants.PAYMENT_QRIS
                    else -> Constants.PAYMENT_CASH
                }
                viewLifecycleOwner.lifecycleScope.launch {
                    when (val result = repository.completeTransaction(transactionId, method, paid)) {
                        CompleteResult.Success -> {
                            Toast.makeText(requireContext(), "Transaksi selesai", Toast.LENGTH_SHORT).show()
                            val settings = repository.getAppSettings()
                            if (settings.autoShowReceipt) {
                                repository.buildReceipt(transactionId)?.let { showReceiptDialog(it, settings.printerPaperWidth) }
                            }
                            currentTransactionId = null
                            renderEmptyDraft()
                        }
                        is CompleteResult.InsufficientPayment -> Toast.makeText(
                            requireContext(),
                            "Kurang bayar ${CurrencyFormatter.format(result.shortfall)}",
                            Toast.LENGTH_LONG,
                        ).show()
                        is CompleteResult.PendingItems -> Toast.makeText(
                            requireContext(),
                            "Masih ada barang belum ditandai dipakai: ${result.itemNames.joinToString(", ")}",
                            Toast.LENGTH_LONG,
                        ).show()
                        CompleteResult.EmptyCart -> Toast.makeText(requireContext(), "Keranjang masih kosong", Toast.LENGTH_SHORT).show()
                        CompleteResult.InvalidState -> Toast.makeText(requireContext(), "Transaksi tidak valid", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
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

    private fun showCustomerInfoDialog() {
        val formBinding = DialogCustomerInfoBinding.inflate(LayoutInflater.from(requireContext()))
        val existingId = currentTransactionId
        if (existingId != null) {
            viewLifecycleOwner.lifecycleScope.launch {
                repository.getTransaction(existingId)?.let { tx ->
                    formBinding.editCustomerName.setText(tx.customerName)
                    formBinding.editMotorBrand.setText(tx.motorBrand)
                    formBinding.editMotorType.setText(tx.motorType)
                    formBinding.editPlateNumber.setText(tx.plateNumber)
                }
            }
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Info Pelanggan")
            .setView(formBinding.root)
            .setPositiveButton("Simpan") { _, _ ->
                val customerName = formBinding.editCustomerName.text?.toString()
                val motorBrand = formBinding.editMotorBrand.text?.toString()
                val motorType = formBinding.editMotorType.text?.toString()
                val plateNumber = formBinding.editPlateNumber.text?.toString()
                mutateDraft { transactionId ->
                    repository.updateTransactionCustomer(transactionId, customerName, motorBrand, motorType, plateNumber)
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun calculateQuickCashSuggestions(grandTotal: Long): List<Long> {
        if (grandTotal <= 0) return emptyList()
        val suggestions = mutableListOf<Long>()
        if (grandTotal < 20_000L) suggestions.add(20_000L)
        if (grandTotal < 50_000L) suggestions.add(50_000L)
        if (grandTotal < 100_000L) suggestions.add(100_000L)
        if (grandTotal < 200_000L) suggestions.add(200_000L)

        val round50k = ((grandTotal + 49_999L) / 50_000L) * 50_000L
        if (round50k > grandTotal) suggestions.add(round50k)
        val round100k = ((grandTotal + 99_999L) / 100_000L) * 100_000L
        if (round100k > grandTotal) suggestions.add(round100k)
        val round100kPlus = round100k + 100_000L
        if (round100kPlus > grandTotal) suggestions.add(round100kPlus)

        return suggestions.filter { it > grandTotal }.distinct().sorted()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        transactionJob?.cancel()
        transactionJob = null
        _binding = null
    }

    companion object {
        private const val KEY_TRANSACTION_ID = "key_transaction_id"
    }
}
