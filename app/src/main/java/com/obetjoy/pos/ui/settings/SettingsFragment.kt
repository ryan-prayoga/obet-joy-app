package com.obetjoy.pos.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.obetjoy.pos.databinding.FragmentPlaceholderBinding

/** Phase 9 (Polish) + printer/settings wiring: profil bengkel, printer, receipt toggles. */
class SettingsFragment : Fragment() {

    private var _binding: FragmentPlaceholderBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentPlaceholderBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.textTitle.text = "Pengaturan — belum diimplementasi"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
