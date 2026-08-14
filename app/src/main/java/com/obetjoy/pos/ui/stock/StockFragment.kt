package com.obetjoy.pos.ui.stock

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
import com.google.android.material.tabs.TabLayout
import com.obetjoy.pos.ObetJoyApp
import com.obetjoy.pos.data.dao.ProductUsageRow
import com.obetjoy.pos.data.entity.ProductEntity
import com.obetjoy.pos.databinding.DialogQtyNoteBinding
import com.obetjoy.pos.databinding.DialogStockHistoryBinding
import com.obetjoy.pos.databinding.FragmentStockBinding
import com.obetjoy.pos.model.StockOpResult
import com.obetjoy.pos.repository.PosRepository
import com.obetjoy.pos.ui.products.ProductAdapter
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Phase 4 (Stock): mark used, undo, return, movement, stock detail.
 *
 * Dua tab: "Pemakaian" (Mark Used/Undo/Return per item transaksi DRAFT) dan
 * "Stok Barang" (list produk, tap = riwayat movement / Section 15-16).
 */
class StockFragment : Fragment() {

    private var _binding: FragmentStockBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: PosRepository
    private lateinit var usageAdapter: UsageAdapter
    private lateinit var productAdapter: ProductAdapter
    private var productSearchJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentStockBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = (requireActivity().application as ObetJoyApp).repository

        usageAdapter = UsageAdapter(onUse = ::showMarkUsedDialog, onUndo = ::showUndoDialog, onReturn = ::showReturnDialog)
        binding.recyclerUsage.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerUsage.adapter = usageAdapter

        productAdapter = ProductAdapter(onClick = ::showStockHistoryDialog)
        binding.recyclerProducts.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerProducts.adapter = productAdapter

        observeUsage()
        observeProductSearch()

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                binding.layoutUsage.visibility = if (tab.position == 0) View.VISIBLE else View.GONE
                binding.layoutProducts.visibility = if (tab.position == 1) View.VISIBLE else View.GONE
            }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun observeUsage() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.observeActiveProductItems().collect { rows ->
                    usageAdapter.submitList(rows)
                    binding.textEmptyUsage.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun observeProductSearch() {
        startObservingProducts(query = "")
        binding.editSearchProduct.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                startObservingProducts(s?.toString().orEmpty())
            }
        })
    }

    private fun startObservingProducts(query: String) {
        productSearchJob?.cancel()
        productSearchJob = viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                val flow = if (query.isBlank()) repository.observeActiveProducts() else repository.searchActiveProducts(query)
                flow.collect { list ->
                    productAdapter.submitList(list)
                    binding.textEmptyProducts.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun showMarkUsedDialog(row: ProductUsageRow) {
        val remaining = row.item.qty - row.item.usedQty
        if (remaining <= 0) {
            Toast.makeText(requireContext(), "Semua qty sudah dipakai", Toast.LENGTH_SHORT).show()
            return
        }
        showQtyActionDialog(
            title = "Pakai — ${row.item.itemName}",
            currentLabel = "Belum dipakai: $remaining",
            defaultQty = remaining,
            positiveLabel = "Pakai",
        ) { qty ->
            viewLifecycleOwner.lifecycleScope.launch {
                handleStockOpResult(repository.markItemUsed(row.item.id, qty))
            }
        }
    }

    private fun showUndoDialog(row: ProductUsageRow) {
        val undoable = row.item.usedQty - row.item.returnedQty
        if (undoable <= 0) {
            Toast.makeText(requireContext(), "Tidak ada pemakaian yang bisa di-undo", Toast.LENGTH_SHORT).show()
            return
        }
        showQtyActionDialog(
            title = "Undo Pemakaian — ${row.item.itemName}",
            currentLabel = "Sudah dipakai (belum retur): $undoable",
            defaultQty = undoable,
            positiveLabel = "Undo",
        ) { qty ->
            viewLifecycleOwner.lifecycleScope.launch {
                handleStockOpResult(repository.undoItemUsage(row.item.id, qty))
            }
        }
    }

    private fun showReturnDialog(row: ProductUsageRow) {
        val returnable = row.item.usedQty - row.item.returnedQty
        if (returnable <= 0) {
            Toast.makeText(requireContext(), "Tidak ada barang terpasang yang bisa diretur", Toast.LENGTH_SHORT).show()
            return
        }
        showQtyActionDialog(
            title = "Retur — ${row.item.itemName}",
            currentLabel = "Bisa diretur: $returnable",
            defaultQty = returnable,
            positiveLabel = "Retur",
        ) { qty ->
            viewLifecycleOwner.lifecycleScope.launch {
                handleStockOpResult(repository.returnItem(row.item.id, qty))
            }
        }
    }

    private fun showQtyActionDialog(
        title: String,
        currentLabel: String,
        defaultQty: Int,
        positiveLabel: String,
        onConfirm: (qty: Int) -> Unit,
    ) {
        val qtyBinding = DialogQtyNoteBinding.inflate(LayoutInflater.from(requireContext()))
        qtyBinding.textCurrentStock.text = currentLabel
        qtyBinding.editQty.inputType = InputType.TYPE_CLASS_NUMBER
        qtyBinding.editQty.setText(defaultQty.toString())
        qtyBinding.layoutQty.hint = "Jumlah"

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setView(qtyBinding.root)
            .setPositiveButton(positiveLabel) { _, _ ->
                val qty = qtyBinding.editQty.text?.toString()?.toIntOrNull()
                if (qty == null || qty <= 0) {
                    Toast.makeText(requireContext(), "Jumlah harus > 0", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                onConfirm(qty)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun handleStockOpResult(result: StockOpResult) {
        when (result) {
            is StockOpResult.InsufficientStock -> Toast.makeText(
                requireContext(),
                "Jumlah tidak cukup. Tersedia: ${result.available}, diminta: ${result.requested}",
                Toast.LENGTH_LONG,
            ).show()
            StockOpResult.Success -> Unit
        }
    }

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

    override fun onDestroyView() {
        super.onDestroyView()
        productSearchJob = null
        _binding = null
    }
}
