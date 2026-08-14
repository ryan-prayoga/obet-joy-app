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
import com.google.android.material.chip.Chip
import com.obetjoy.pos.databinding.ActivityMainBinding
import com.obetjoy.pos.databinding.PopupMoreBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    /** Destination di luar 4 tab utama — dijangkau lewat sheet "Lainnya". */
    private val overflowDestinations = setOf(R.id.productsFragment, R.id.servicesFragment, R.id.settingsFragment)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navController = binding.navHostFragment.getFragment<NavHostFragment>()
            .navController

        val destinationForChip = mapOf(
            binding.navHome to R.id.homeFragment,
            binding.navKasir to R.id.kasirFragment,
            binding.navRiwayat to R.id.transactionsFragment,
            binding.navStok to R.id.stockFragment,
        )
        val allChips = listOf(binding.navHome, binding.navKasir, binding.navRiwayat, binding.navStok, binding.navMore)
        val labelForChip = mapOf(
            binding.navHome to getString(R.string.nav_home),
            binding.navKasir to getString(R.string.nav_kasir),
            binding.navRiwayat to getString(R.string.nav_riwayat),
            binding.navStok to getString(R.string.nav_stok),
            binding.navMore to getString(R.string.nav_more),
        )
        // Tab non-aktif cuma icon (kompak) — biar 5 tab muat, label cuma muncul di tab aktif.
        setCheckedChip(allChips, labelForChip, binding.navHome)

        // Chip nggak dipaksa checked di sini — destinationChangedListener di bawah satu-satunya
        // yang boleh nentuin tab aktif, biar nggak balapan sama state asli NavController
        // (dulu di sini juga dipaksa checked, hasilnya kadang chip lain yang nyala pas klik Home).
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

    /**
     * Cuma chip terpilih yang melebar nampilin label; sisanya kompak icon-only.
     * weight cuma dikasih ke chip aktif biar dia yang narik sisa ruang — kalau semua
     * dikasih weight sama rata, chip aktif kepentok lebar tetap & teksnya kepotong.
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
     * Popup "Lainnya" — seukuran navbar (nempel di margin kiri-kanan yang sama) dan muncul
     * ngambang tepat di atasnya, bukan bottom sheet penuh layar.
     */
    private fun showMorePopup(navController: NavController) {
        val anchor = binding.navRow.parent as View // MaterialCardView pembungkus navRow
        val popupBinding = PopupMoreBinding.inflate(layoutInflater)

        val popupWindow = PopupWindow(
            popupBinding.root,
            anchor.width,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true,
        ).apply {
            isOutsideTouchable = true
            setBackgroundDrawable(ColorDrawable(0)) // transparan biar corner radius card kebaca & shadow rapi
            elevation = 12f
        }

        // Overflow destination WAJIB pakai navOptions yang sama kayak 4 tab utama (popUpTo +
        // singleTop + restoreState) — dulu dipanggil navigate() polos tanpa opsi, bikin
        // bookkeeping backstack NavController rusak: abis dari sini, klik tab manapun buat
        // balik jadi macet total (nggak pindah sama sekali).
        popupBinding.rowBarang.setOnClickListener {
            navController.navigate(R.id.productsFragment, null, overflowNavOptions())
            popupWindow.dismiss()
        }
        popupBinding.rowJasa.setOnClickListener {
            navController.navigate(R.id.servicesFragment, null, overflowNavOptions())
            popupWindow.dismiss()
        }
        popupBinding.rowPengaturan.setOnClickListener {
            navController.navigate(R.id.settingsFragment, null, overflowNavOptions())
            popupWindow.dismiss()
        }

        // Ukur dulu biar tau tinggi popup, buat dorong posisinya ke atas anchor + gap dikit.
        popupBinding.root.measure(
            View.MeasureSpec.makeMeasureSpec(anchor.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        val gap = (8 * resources.displayMetrics.density).toInt()
        val yOffset = -(anchor.height + popupBinding.root.measuredHeight + gap)
        popupWindow.showAsDropDown(anchor, 0, yOffset)
    }
}
