package com.obetjoy.pos.ui.stock

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.obetjoy.pos.databinding.FragmentPlaceholderBinding

/** Phase 4 (Stock): mark used, undo, return, movement, stock detail. */
class StockFragment : Fragment() {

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
        binding.textTitle.text = "Stok — belum diimplementasi (Phase 4)"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
