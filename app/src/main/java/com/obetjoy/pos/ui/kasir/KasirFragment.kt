package com.obetjoy.pos.ui.kasir

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.obetjoy.pos.ObetJoyApp
import com.obetjoy.pos.data.entity.ProductEntity
import com.obetjoy.pos.data.entity.ServiceEntity
import com.obetjoy.pos.data.entity.TransactionEntity
import com.obetjoy.pos.data.entity.TransactionItemEntity
import com.obetjoy.pos.databinding.DialogCustomerInfoBinding
import com.obetjoy.pos.databinding.DialogItemPickerBinding
import com.obetjoy.pos.databinding.FragmentKasirBinding
import com.obetjoy.pos.repository.PosRepository
import com.obetjoy.pos.util.CurrencyFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Phase 3 (POS): transaksi baru, cart, draft auto-save.
 *
 * Draft dibuat lazy — baru insert ke DB saat mutasi pertama (item/info pelanggan), supaya
 * buka tab Kasir tanpa isi apa-apa tidak menyampah draft kosong. Mark Used/Complete/Payment
 * (Section 17-25) BUKAN scope fragment ini — ditambahkan Phase 4/5.
 */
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
            onIncrement = { item -> mutateExisting { repository.updateCartItemQty(item.transactionId, item.id, item.qty + 1) } },
            onDecrement = { item -> mutateExisting { repository.updateCartItemQty(item.transactionId, item.id, item.qty - 1) } },
            onRemove = { item -> mutateExisting { repository.removeCartItem(item.transactionId, item.id) } },
        )
        binding.recyclerCart.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerCart.adapter = cartAdapter

        binding.buttonAddProduct.setOnClickListener { showProductPicker() }
        binding.buttonAddService.setOnClickListener { showServicePicker() }
        binding.buttonCustomerInfo.setOnClickListener { showCustomerInfoDialog() }
        binding.buttonNewTransaction.setOnClickListener { resetDraft() }

        renderEmptyDraft()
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
                    repository.observeTransaction(transactionId).collect { tx -> tx?.let(::renderHeader) }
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

    /** Reset ke draft kosong baru. Draft lama TIDAK dihapus — tetap tersimpan status DRAFT (Section 40). */
    private fun resetDraft() {
        transactionJob?.cancel()
        transactionJob = null
        currentTransactionId = null
        renderEmptyDraft()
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

    override fun onDestroyView() {
        super.onDestroyView()
        transactionJob = null
        _binding = null
    }
}
