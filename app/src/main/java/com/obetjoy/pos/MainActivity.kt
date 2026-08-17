package com.obetjoy.pos

import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupWindow
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.obetjoy.pos.databinding.ActivityMainBinding
import com.obetjoy.pos.databinding.BottomSheetMoreBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    /** Destination di luar 4 tab utama — dijangkau lewat sheet "Lainnya". */
    private val overflowDestinations = setOf(R.id.productsFragment, R.id.servicesFragment, R.id.settingsFragment)

    private lateinit var allChips: List<Chip>
    private lateinit var labelForChip: Map<Chip, String>
    private lateinit var destinationForChip: Map<Chip, Int>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navController = binding.navHostFragment.getFragment<NavHostFragment>()
            .navController

        destinationForChip = mapOf(
            binding.navHome to R.id.homeFragment,
            binding.navKasir to R.id.kasirFragment,
            binding.navRiwayat to R.id.transactionsFragment,
            binding.navStok to R.id.stockFragment,
        )
        allChips = listOf(binding.navHome, binding.navKasir, binding.navRiwayat, binding.navStok, binding.navMore)
        labelForChip = mapOf(
            binding.navHome to getString(R.string.nav_home),
            binding.navKasir to getString(R.string.nav_kasir),
            binding.navRiwayat to getString(R.string.nav_riwayat),
            binding.navStok to getString(R.string.nav_stok),
            binding.navMore to getString(R.string.nav_more),
        )
        // Tab non-aktif cuma icon (kompak) — biar 5 tab muat, label cuma muncul di tab aktif.
        setCheckedChip(allChips, labelForChip, binding.navHome)

        destinationForChip.forEach { (chip, destId) ->
            chip.setOnClickListener {
                navController.navigate(
                    destId,
                    null,
                    navOptions {
                        launchSingleTop = true
                        restoreState = true
                        popUpTo(R.id.homeFragment) { saveState = true }
                    },
                )
            }
        }
        binding.navMore.setOnClickListener {
            setCheckedChip(allChips, labelForChip, binding.navMore)
            showMorePopup(navController)
        }

        // Header custom (bukan ActionBar) — judul & tab aktif disinkron manual per destination.
        navController.addOnDestinationChangedListener { _, destination, _ ->
            binding.textPageTitle.text = destination.label
            val activeChip = destinationForChip.entries.find { it.value == destination.id }?.key
                ?: if (destination.id in overflowDestinations) binding.navMore else null
            if (activeChip != null) setCheckedChip(allChips, labelForChip, activeChip)
        }
    }

    fun navigateToKasir(transactionId: Long? = null) {
        val navController = binding.navHostFragment.getFragment<NavHostFragment>().navController
        val args = transactionId?.let { Bundle().apply { putLong(ARG_TRANSACTION_ID, it) } }
        navController.navigate(
            R.id.kasirFragment,
            args,
            navOptions {
                launchSingleTop = true
                restoreState = true
                popUpTo(R.id.homeFragment) { saveState = true }
            },
        )
    }

    /**
     * Cuma chip terpilih yang melebar nampilin label; sisanya kompak icon-only.
     * weight cuma dikasih ke chip aktif biar dia yang narik sisa ruang.
     */
    private fun setCheckedChip(all: List<Chip>, labelFor: Map<Chip, String>, selected: Chip) {
        val row = binding.navRow
        TransitionManager.beginDelayedTransition(
            row,
            AutoTransition().apply { duration = 220 },
        )
        all.forEach { chip ->
            chip.isChecked = chip == selected
            chip.text = if (chip == selected) labelFor[chip] else ""
            val margin = (2 * resources.displayMetrics.density).toInt()
            val width = if (chip == selected) 0 else ViewGroup.LayoutParams.WRAP_CONTENT
            val weight = if (chip == selected) 1f else 0f
            chip.layoutParams = LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT, weight).apply {
                setMargins(margin, 0, margin, 0)
                gravity = android.view.Gravity.CENTER_VERTICAL
            }
        }
    }

    private fun overflowNavOptions() = navOptions {
        launchSingleTop = true
        restoreState = true
        popUpTo(R.id.homeFragment) { saveState = true }
    }

    /**
     * Bottom Sheet "Lainnya" — Kartu sentuh besar ramah mekanik/kasir dengan ikon & deskripsi jelas.
     */
    private fun showMorePopup(navController: NavController) {
        val sheetBinding = BottomSheetMoreBinding.inflate(layoutInflater)
        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)

        dialog.setOnDismissListener {
            val currentDestId = navController.currentDestination?.id
            val activeChip = destinationForChip.entries.find { it.value == currentDestId }?.key
                ?: if (currentDestId in overflowDestinations) binding.navMore else binding.navHome
            setCheckedChip(allChips, labelForChip, activeChip)
        }

        sheetBinding.cardBarang.setOnClickListener {
            dialog.dismiss()
            navController.navigate(R.id.productsFragment, null, overflowNavOptions())
        }
        sheetBinding.cardJasa.setOnClickListener {
            dialog.dismiss()
            navController.navigate(R.id.servicesFragment, null, overflowNavOptions())
        }
        sheetBinding.cardPengaturan.setOnClickListener {
            dialog.dismiss()
            navController.navigate(R.id.settingsFragment, null, overflowNavOptions())
        }

        dialog.show()
    }

    companion object {
        const val ARG_TRANSACTION_ID = "arg_transaction_id"
    }
}
