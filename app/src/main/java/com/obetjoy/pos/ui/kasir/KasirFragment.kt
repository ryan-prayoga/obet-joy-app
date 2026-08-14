package com.obetjoy.pos.ui.kasir

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.obetjoy.pos.databinding.FragmentPlaceholderBinding

/** Phase 3 (POS): transaksi baru, cart, draft auto-save. */
class KasirFragment : Fragment() {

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
        binding.textTitle.text = "Kasir — belum diimplementasi (Phase 3)"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
