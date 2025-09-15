package com.example.group12_tungtungtungsahur.ui.dashboard

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.group12_tungtungtungsahur.R
import com.example.group12_tungtungtungsahur.databinding.FragmentDashboardBinding
import com.example.group12_tungtungtungsahur.weather.WeatherRepository
import com.example.group12_tungtungtungsahur.weather.WeatherService
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.google.android.gms.location.LocationServices
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class DashboardFragment : Fragment() {

    private var _b: FragmentDashboardBinding? = null
    private val b get() = _b!!

    private lateinit var vm: DashboardViewModel

    private val cityItems = listOf(
        "Use My Location (GPS)",
        "Kuala Lumpur",
        "Dubai",
        "Reykjavík",
        "London",
        "Tokyo",
        "Sydney"
    )

    private val cityCoords = mapOf(
        "Kuala Lumpur" to (3.1390 to 101.6869),
        "Dubai"        to (25.2048 to 55.2708),
        "Reykjavík"    to (64.1466 to -21.9426),
        "London"       to (51.5074 to -0.1278),
        "Tokyo"        to (35.6762 to 139.6503),
        "Sydney"       to (-33.8688 to 151.2093)
    )

    private val db by lazy { FirebaseFirestore.getInstance() }
    private val uid get() = FirebaseAuth.getInstance().currentUser?.uid

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _b = FragmentDashboardBinding.inflate(inflater, container, false)

        val apiKey = runCatching { getString(R.string.openweather_key) }.getOrElse { "" }

        vm = ViewModelProvider(this, object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DashboardViewModel(
                    weatherRepo = WeatherRepository(WeatherService.api, apiKey)
                ) as T
            }
        })[DashboardViewModel::class.java]

        setupCityPicker()
        setupCharts()
        observeVm()

        // Default to Kuala Lumpur
        b.cityPicker.setText("Kuala Lumpur", false)
        vm.refresh(3.1390, 101.6869)

        // Quick Actions
        b.btnAddCheckin.setOnClickListener { showAddCheckinDialog() }
        b.btnViewHistory.setOnClickListener {
            try {
                startActivity(
                    android.content.Intent(
                        requireContext(),
                        com.example.group12_tungtungtungsahur.ui.challenge.ChallengesListActivity::class.java
                    )
                )
            } catch (e: Exception) {
                android.util.Log.e("DashboardFragment", "Failed to start ChallengesListActivity", e)
                android.widget.Toast.makeText(requireContext(), "Failed to open challenges: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
            }
        }

        return b.root
    }

    private fun setupCityPicker() {
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, cityItems)
        b.cityPicker.setAdapter(adapter)
        b.cityPicker.setOnItemClickListener { _, _, position, _ ->
            val selection = cityItems[position]
            if (selection == "Use My Location (GPS)") {
                requestLocationOrDefault()
            } else {
                val (lat, lon) = cityCoords[selection] ?: (3.1390 to 101.6869)
                vm.refresh(lat, lon)
            }
        }
    }

    private fun setupCharts() {
        // Weekly bar polish
        b.barWeekly.apply {
            description.isEnabled = false
            axisRight.isEnabled = false
            setTouchEnabled(false)
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
                val labels = listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")
                valueFormatter = object : com.github.mikephil.charting.formatter.ValueFormatter() {
                    override fun getFormattedValue(value: Float): String {
                        val i = value.toInt().coerceIn(0, labels.size - 1)
                        return labels[i]
                    }
                }
            }
            axisLeft.apply { granularity = 1f; axisMinimum = 0f }
            legend.isEnabled = false
        }

        // Monthly line: add space + reduce clutter
        b.lineMonthly.apply {
            description.isEnabled = false
            axisRight.isEnabled = false
            setTouchEnabled(false)
            setViewPortOffsets(60f, 24f, 20f, 64f) // left, top, right, bottom padding
            legend.apply {
                isEnabled = true
                verticalAlignment = Legend.LegendVerticalAlignment.TOP
                horizontalAlignment = Legend.LegendHorizontalAlignment.LEFT
                orientation = Legend.LegendOrientation.HORIZONTAL
                setDrawInside(false)
            }
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
                setLabelCount(6, true)  // ~6 ticks across 30 days
                valueFormatter = object : com.github.mikephil.charting.formatter.ValueFormatter() {
                    override fun getFormattedValue(value: Float): String {
                        val idx = value.toInt()
                        // Show only every 5th day label
                        return if (idx % 5 == 0) "D-${30 - (idx + 1)}" else ""
                    }
                }
            }
            axisLeft.apply {
                granularity = 1f
                axisMinimum = 0f
                setLabelCount(3, true)
                setDrawGridLines(true)
            }
        }
    }

    private fun observeVm() {
        vm.checkins.observe(viewLifecycleOwner) { b.txtCheckins.text = it.toString() }
        vm.chDone.observe(viewLifecycleOwner) { b.txtChallenges.text = it.toString() }

        vm.tip.observe(viewLifecycleOwner) { tip -> b.txtSuggestion.text = tip }

        vm.bar.observe(viewLifecycleOwner) { data: BarData ->
            b.barWeekly.data = data
            b.barWeekly.invalidate()
        }
        vm.line.observe(viewLifecycleOwner) { data: LineData ->
            val ds = data.getDataSetByIndex(0) as? com.github.mikephil.charting.data.LineDataSet
            ds?.apply {
                setDrawValues(false)
                setDrawCircles(true)
                circleRadius = 2f
                lineWidth = 2f
            }

            // Add vertical headroom so a mostly-zero series is still visible
            val yMax = ds?.yMax ?: 0f
            val paddedMax = if (yMax <= 0f) 1f else (yMax * 1.25f)
            b.lineMonthly.axisLeft.axisMaximum = paddedMax
            b.lineMonthly.axisLeft.axisMinimum = 0f

            b.lineMonthly.data = data
            b.lineMonthly.invalidate()
        }

    }

    private fun requestLocationOrDefault() {
        val ctx = requireContext()
        val hasFine = ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine) {
            ActivityCompat.requestPermissions(requireActivity(),
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 999)
            vm.refresh(3.1390, 101.6869) // fallback KL
            return
        }

        val fused = LocationServices.getFusedLocationProviderClient(ctx)
        fused.lastLocation
            .addOnSuccessListener { loc: Location? ->
                if (loc != null) vm.refresh(loc.latitude, loc.longitude)
                else vm.refresh(3.1390, 101.6869)
            }
            .addOnFailureListener { vm.refresh(3.1390, 101.6869) }
    }

    /* ---------------- Quick Actions ---------------- */

    private fun loadUserChallenges(onLoaded: (List<Pair<String, String>>) -> Unit) {
        val u = uid ?: return onLoaded(emptyList())
        db.collection("users").document(u).collection("challenges").get()
            .addOnSuccessListener { snap ->
                val items = snap.documents.map { it.id to (it.getString("name") ?: it.id) }
                onLoaded(items)
            }
            .addOnFailureListener { onLoaded(emptyList()) }
    }

    private fun showAddCheckinDialog() {
        loadUserChallenges { list ->
            if (list.isEmpty()) {
                android.widget.Toast.makeText(requireContext(),
                    "No challenges found.", android.widget.Toast.LENGTH_SHORT).show()
                return@loadUserChallenges
            }
            val names = list.map { it.second }.toTypedArray()
            AlertDialog.Builder(requireContext())
                .setTitle("Add check-in to:")
                .setItems(names) { _, which ->
                    val (docId, _) = list[which]
                    incrementProgress(docId)
                }
                .show()
        }
    }

    private fun incrementProgress(docId: String) {
        val u = uid ?: return
        val ref = db.collection("users").document(u).collection("challenges").document(docId)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val current = (snap.getLong("progressCount") ?: 0L).toInt() + 1
            val goal = (snap.getLong("goalCount") ?: 0L).toInt()
            val data = mutableMapOf<String, Any>("progressCount" to current)
            if (goal > 0 && current >= goal) {
                data["completed"] = true
                data["endDate"] = Timestamp.now()
            }
            tx.update(ref, data)
        }.addOnSuccessListener {
            android.widget.Toast.makeText(requireContext(), "Check-in added!", android.widget.Toast.LENGTH_SHORT).show()
            val sel = b.cityPicker.text?.toString()
            val coords = cityCoords[sel] ?: (3.1390 to 101.6869)
            if (sel == "Use My Location (GPS)") requestLocationOrDefault()
            else vm.refresh(coords.first, coords.second)
        }.addOnFailureListener {
            android.widget.Toast.makeText(requireContext(), "Failed: ${it.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
