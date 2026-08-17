package com.obetjoy.pos.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.obetjoy.pos.MainActivity
import com.obetjoy.pos.ObetJoyApp
import com.obetjoy.pos.R
import com.obetjoy.pos.databinding.FragmentHomeBinding
import com.obetjoy.pos.util.CurrencyFormatter
import kotlinx.coroutines.launch

/** Home dashboard (Section 4, 36): Transaksi Hari Ini, Omzet, Transaksi Berjalan, Stok Menipis. */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val repository = (requireActivity().application as ObetJoyApp).repository

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.observeDashboardSummary().collect { summary ->
                    binding.textTransactionsToday.text = summary.transactionsToday.toString()
                    binding.textRevenueToday.text = CurrencyFormatter.format(summary.revenueToday)
                    binding.textDraftCount.text = summary.draftCount.toString()
                    binding.textLowStockCount.text = summary.lowStockCount.toString()
                }
            }
        }

        binding.buttonNewTransaction.setOnClickListener {
            val mainActivity = activity as? MainActivity
            if (mainActivity != null) {
                mainActivity.navigateToKasir()
            } else {
                findNavController().navigate(R.id.kasirFragment)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
