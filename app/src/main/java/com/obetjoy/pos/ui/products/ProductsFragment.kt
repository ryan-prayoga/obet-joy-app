package com.obetjoy.pos.ui.products

import android.os.Bundle
import android.text.Editable
import android.text.InputType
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
import com.obetjoy.pos.data.entity.ProductEntity
import com.obetjoy.pos.databinding.DialogProductFormBinding
import com.obetjoy.pos.databinding.DialogQtyNoteBinding
import com.obetjoy.pos.databinding.DialogStockHistoryBinding
import com.obetjoy.pos.databinding.FragmentProductsBinding
import com.obetjoy.pos.model.StockOpResult
import com.obetjoy.pos.repository.PosRepository
import com.obetjoy.pos.ui.stock.StockMovementAdapter
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Phase 2 (Master): barang — tambah/edit, harga modal/jual, stok awal, tambah stok, adjustment, nonaktifkan. */
class ProductsFragment : Fragment() {

    private var _binding: FragmentProductsBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: PosRepository
    private lateinit var adapter: ProductAdapter
    private var searchJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentProductsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = (requireActivity().application as ObetJoyApp).repository

        adapter = ProductAdapter(onClick = ::showActionsDialog)
        binding.recyclerProducts.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerProducts.adapter = adapter

        binding.fabAddProduct.setOnClickListener { showProductForm(existing = null) }

        observeSearch()
    }

    private fun observeSearch() {
        startObservingProducts(query = "")
        binding.editSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                startObservingProducts(s?.toString().orEmpty())
            }
        })
    }

    /** Cancel observer sebelumnya lalu mulai ulang dengan query baru (ganti flow: activeAll <-> search). */
    private fun startObservingProducts(query: String) {
        searchJob?.cancel()
        searchJob = viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                val flow = if (query.isBlank()) repository.observeActiveProducts() else repository.searchActiveProducts(query)
                flow.collect { list ->
                    adapter.submitList(list)
                    binding.textEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun showActionsDialog(product: ProductEntity) {
        val actions = arrayOf("Edit", "Tambah Stok", "Adjustment Stok", "Riwayat Stok", "Nonaktifkan")
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(product.name)
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> showProductForm(existing = product)
                    1 -> showStockInDialog(product)
                    2 -> showAdjustmentDialog(product)
                    3 -> showStockHistoryDialog(product)
                    4 -> confirmDeactivate(product)
                }
            }
            .show()
    }

    private fun showProductForm(existing: ProductEntity?) {
        val formBinding = DialogProductFormBinding.inflate(LayoutInflater.from(requireContext()))
        if (existing != null) {
            formBinding.editName.setText(existing.name)
            formBinding.editCostPrice.setText(existing.costPrice.toString())
            formBinding.editSellPrice.setText(existing.sellPrice.toString())
            formBinding.editMinimumStock.setText(existing.minimumStock.toString())
            formBinding.layoutInitialStock.visibility = View.GONE // stok awal cuma saat tambah baru
        } else {
            formBinding.editInitialStock.setText("0")
            formBinding.editMinimumStock.setText("0")
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Tambah Barang" else "Edit Barang")
            .setView(formBinding.root)
            .setPositiveButton("Simpan") { _, _ ->
                val name = formBinding.editName.text?.toString()?.trim().orEmpty()
                val cost = formBinding.editCostPrice.text?.toString()?.toLongOrNull()
                val sell = formBinding.editSellPrice.text?.toString()?.toLongOrNull()
                val minStock = formBinding.editMinimumStock.text?.toString()?.toIntOrNull() ?: 0

                if (name.isBlank() || cost == null || sell == null) {
                    Toast.makeText(requireContext(), "Nama, harga modal, dan harga jual wajib diisi", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (cost < 0 || sell < 0 || minStock < 0) {
                    Toast.makeText(requireContext(), "Harga dan stok minimum tidak boleh bernilai negatif", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                viewLifecycleOwner.lifecycleScope.launch {
                    if (existing == null) {
                        val initialStock = formBinding.editInitialStock.text?.toString()?.toIntOrNull() ?: 0
                        if (initialStock < 0) {
                            Toast.makeText(requireContext(), "Stok awal tidak boleh negatif", Toast.LENGTH_SHORT).show()
                            return@launch
                        }
                        repository.addProduct(name, cost, sell, initialStock, minStock)
                    } else {
                        repository.updateProduct(existing.id, name, cost, sell, minStock)
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showStockInDialog(product: ProductEntity) {
        val qtyBinding = DialogQtyNoteBinding.inflate(LayoutInflater.from(requireContext()))
        qtyBinding.textCurrentStock.text = "Stok sekarang: ${product.stock}"
        qtyBinding.editQty.inputType = InputType.TYPE_CLASS_NUMBER

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Tambah Stok — ${product.name}")
            .setView(qtyBinding.root)
            .setPositiveButton("Simpan") { _, _ ->
                val qty = qtyBinding.editQty.text?.toString()?.toIntOrNull()
                if (qty == null || qty <= 0) {
                    Toast.makeText(requireContext(), "Jumlah harus > 0", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val note = qtyBinding.editNote.text?.toString()?.trim().takeUnless { it.isNullOrBlank() }
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.stockIn(product.id, qty, note)
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showAdjustmentDialog(product: ProductEntity) {
        val qtyBinding = DialogQtyNoteBinding.inflate(LayoutInflater.from(requireContext()))
        qtyBinding.textCurrentStock.text = "Stok sekarang: ${product.stock}"
        qtyBinding.layoutQty.hint = "Selisih (+/-), mis. -2 kalau rusak"

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Adjustment Stok — ${product.name}")
            .setView(qtyBinding.root)
            .setPositiveButton("Simpan") { _, _ ->
                val delta = qtyBinding.editQty.text?.toString()?.toIntOrNull()
                if (delta == null || delta == 0) {
                    Toast.makeText(requireContext(), "Isi selisih (boleh minus)", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val note = qtyBinding.editNote.text?.toString()?.trim().takeUnless { it.isNullOrBlank() }
                viewLifecycleOwner.lifecycleScope.launch {
                    when (val result = repository.adjustStock(product.id, delta, note)) {
                        is StockOpResult.InsufficientStock -> Toast.makeText(
                            requireContext(),
                            "Stok tidak cukup. Tersedia: ${result.available}, dibutuhkan: ${result.requested}",
                            Toast.LENGTH_LONG,
                        ).show()
                        StockOpResult.Success -> Unit
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    /** Riwayat movement produk (Section 15-16) — dialog sama dipakai di tab Stok (Phase 4). */
    private fun showStockHistoryDialog(product: ProductEntity) {
        val historyBinding = DialogStockHistoryBinding.inflate(LayoutInflater.from(requireContext()))
        val adapter = StockMovementAdapter()
        historyBinding.recyclerHistory.layoutManager = LinearLayoutManager(requireContext())
        historyBinding.recyclerHistory.adapter = adapter

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Riwayat Stok — ${product.name}")
            .setView(historyBinding.root)
            .setNegativeButton("Tutup", null)
            .create()

        val job = viewLifecycleOwner.lifecycleScope.launch {
            repository.observeStockMovements(product.id).collect { list ->
                adapter.submitList(list)
                historyBinding.textEmptyHistory.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        }
        dialog.setOnDismissListener { job.cancel() }
        dialog.show()
    }

    private fun confirmDeactivate(product: ProductEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Nonaktifkan ${product.name}?")
            .setMessage("Barang tidak dihapus, hanya disembunyikan dari daftar aktif (Section 40).")
            .setPositiveButton("Nonaktifkan") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch { repository.deactivateProduct(product.id) }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
