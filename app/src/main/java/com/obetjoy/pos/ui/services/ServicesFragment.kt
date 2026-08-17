package com.obetjoy.pos.ui.services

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
import com.obetjoy.pos.data.entity.ServiceEntity
import com.obetjoy.pos.databinding.DialogServiceFormBinding
import com.obetjoy.pos.databinding.FragmentServicesBinding
import com.obetjoy.pos.repository.PosRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Phase 2 (Master): jasa — tambah/edit, nonaktifkan. Tidak punya stok/cost (Section 6). */
class ServicesFragment : Fragment() {

    private var _binding: FragmentServicesBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: PosRepository
    private lateinit var adapter: ServiceAdapter
    private var searchJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentServicesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = (requireActivity().application as ObetJoyApp).repository

        adapter = ServiceAdapter(onClick = ::showActionsDialog)
        binding.recyclerServices.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerServices.adapter = adapter

        binding.fabAddService.setOnClickListener { showServiceForm(existing = null) }

        observeSearch()
    }

    private fun observeSearch() {
        startObservingServices(query = "")
        binding.editSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                startObservingServices(s?.toString().orEmpty())
            }
        })
    }

    private fun startObservingServices(query: String) {
        searchJob?.cancel()
        searchJob = viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                val flow = if (query.isBlank()) repository.observeActiveServices() else repository.searchActiveServices(query)
                flow.collect { list ->
                    adapter.submitList(list)
                    binding.textEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun showActionsDialog(service: ServiceEntity) {
        val actions = arrayOf("Edit", "Nonaktifkan")
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(service.name)
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> showServiceForm(existing = service)
                    1 -> confirmDeactivate(service)
                }
            }
            .show()
    }

    private fun showServiceForm(existing: ServiceEntity?) {
        val formBinding = DialogServiceFormBinding.inflate(LayoutInflater.from(requireContext()))
        if (existing != null) {
            formBinding.editName.setText(existing.name)
            if (existing.price > 0) {
                formBinding.editPrice.setText(existing.price.toString())
            }
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Tambah Jasa" else "Edit Jasa")
            .setView(formBinding.root)
            .setPositiveButton("Simpan") { _, _ ->
                val name = formBinding.editName.text?.toString()?.trim().orEmpty()
                val price = formBinding.editPrice.text?.toString()?.toLongOrNull() ?: 0L

                if (name.isBlank()) {
                    Toast.makeText(requireContext(), "Nama jasa wajib diisi", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (price < 0) {
                    Toast.makeText(requireContext(), "Tarif jasa tidak boleh bernilai negatif", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                viewLifecycleOwner.lifecycleScope.launch {
                    if (existing == null) {
                        repository.addService(name, price)
                    } else {
                        repository.updateService(existing.id, name, price)
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun confirmDeactivate(service: ServiceEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Nonaktifkan ${service.name}?")
            .setMessage("Jasa tidak dihapus, hanya disembunyikan dari daftar aktif (Section 40).")
            .setPositiveButton("Nonaktifkan") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch { repository.deactivateService(service.id) }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
