package com.obetjoy.pos.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.obetjoy.pos.ObetJoyApp
import com.obetjoy.pos.R
import com.obetjoy.pos.databinding.FragmentSettingsBinding
import com.obetjoy.pos.model.AppSettings
import com.obetjoy.pos.repository.PosRepository
import com.obetjoy.pos.util.Constants
import kotlinx.coroutines.launch

/** Phase 9 (Polish) + printer/settings wiring: profil bengkel, printer, receipt toggles. */
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: PosRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = (requireActivity().application as ObetJoyApp).repository

        loadSettings()
        binding.buttonSave.setOnClickListener { saveSettings() }
    }

    private fun loadSettings() {
        viewLifecycleOwner.lifecycleScope.launch {
            val settings = repository.getAppSettings()
            binding.editShopName.setText(settings.shopName)
            binding.editShopAddress.setText(settings.shopAddress)
            binding.editShopPhone.setText(settings.shopPhone)
            binding.radioPaperWidth.check(
                if (settings.printerPaperWidth == Constants.PAPER_WIDTH_80MM) R.id.radio80 else R.id.radio58,
            )
            binding.switchAutoShowReceipt.isChecked = settings.autoShowReceipt
        }
    }

    private fun saveSettings() {
        val shopName = binding.editShopName.text?.toString()?.trim().orEmpty()
        if (shopName.isBlank()) {
            Toast.makeText(requireContext(), "Nama bengkel wajib diisi", Toast.LENGTH_SHORT).show()
            return
        }
        val settings = AppSettings(
            shopName = shopName,
            shopAddress = binding.editShopAddress.text?.toString()?.trim().orEmpty(),
            shopPhone = binding.editShopPhone.text?.toString()?.trim().orEmpty(),
            printerPaperWidth = if (binding.radioPaperWidth.checkedRadioButtonId == R.id.radio80) {
                Constants.PAPER_WIDTH_80MM
            } else {
                Constants.PAPER_WIDTH_58MM
            },
            autoShowReceipt = binding.switchAutoShowReceipt.isChecked,
        )
        viewLifecycleOwner.lifecycleScope.launch {
            repository.saveAppSettings(settings)
            Toast.makeText(requireContext(), "Pengaturan disimpan", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
