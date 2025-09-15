package com.example.group12_tungtungtungsahur.ui.dashboard

import androidx.lifecycle.*
import com.github.mikephil.charting.data.*
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.example.group12_tungtungtungsahur.weather.WeatherRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class DashboardViewModel(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val weatherRepo: WeatherRepository
) : ViewModel() {

    private val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    // Public observables
    private val _checkins = MutableLiveData(0)
    val checkins: LiveData<Int> = _checkins

    private val _chDone = MutableLiveData(0)
    val chDone: LiveData<Int> = _chDone

    private val _bar = MutableLiveData<BarData>()
    val bar: LiveData<BarData> = _bar

    private val _line = MutableLiveData<LineData>()
    val line: LiveData<LineData> = _line

    private val _tip = MutableLiveData<String>()
    val tip: LiveData<String> = _tip

    /** Entry point called by the Fragment after it knows (lat, lon). */
    fun refresh(lat: Double, lon: Double) = viewModelScope.launch {
        // Weather (best-effort)
        val weather = runCatching { weatherRepo.load(lat, lon) }.getOrNull()

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            publishEmpty()
            _tip.postValue(suggest(weather))
            return@launch
        }

        // ---- Load Habits (flexible) ----
        val habitsSnap = runCatching { loadHabitsFlexible(uid) }
            .getOrDefault(HabitsSnapshot(emptyMap(), 0, 0))
        val usingHabitsTotals = habitsSnap.totalProgress > 0 || habitsSnap.completedCount > 0
        val hasHabitDates = habitsSnap.byDay.isNotEmpty()

        // ---- Load Challenges (always) ----
        val chDocs = runCatching {
            db.collection("users").document(uid).collection("challenges")
                .get().await().documents
        }.getOrElse { emptyList() }

        val completedCh = chDocs.count { it.getBoolean("completed") == true }
        val totalCheckinsFromChallenges =
            chDocs.sumOf { (it.getLong("progressCount") ?: 0L).toInt() }

        // ---- Totals ----
        val totalCheckins = if (usingHabitsTotals) habitsSnap.totalProgress else totalCheckinsFromChallenges
        _checkins.postValue(totalCheckins)
        _chDone.postValue(
            if (usingHabitsTotals) maxOf(habitsSnap.completedCount, completedCh) else completedCh
        )

        // ---- Build day buckets for last 30 days ----
        val last30Dates = (0 until 30).map {
            Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -it) }.time
        }.reversed()
        val keys30 = last30Dates.map { dayFmt.format(it) }
        val countsByDay = keys30.associateWith { 0 }.toMutableMap()

        // Prefer habit dates when available; otherwise fall back to challenge completion dates
        if (hasHabitDates) {
            habitsSnap.byDay.forEach { (k, v) -> if (k in countsByDay) countsByDay[k] = v }
        } else {
            chDocs.filter { it.getBoolean("completed") == true }.forEach { d ->
                val k = d.getTimestamp("endDate")?.toDate()?.let(dayFmt::format)
                if (k != null && k in countsByDay) {
                    countsByDay[k] = (countsByDay[k] ?: 0) + 1
                }
            }
        }

        // ---- Charts ----
        val last7 = keys30.takeLast(7)
        val barEntries = last7.mapIndexed { i, k ->
            BarEntry(i.toFloat(), (countsByDay[k] ?: 0).toFloat())
        }
        _bar.postValue(
            BarData(
                BarDataSet(
                    barEntries,
                    if (hasHabitDates) "Check-ins (last 7 days)" else "Completions (last 7 days)"
                )
            )
        )

        val lineEntries = keys30.mapIndexed { i, k ->
            Entry(i.toFloat(), (countsByDay[k] ?: 0).toFloat())
        }
        _line.postValue(
            LineData(
                LineDataSet(
                    lineEntries,
                    if (hasHabitDates) "Check-ins (30 days)" else "Completions (30 days)"
                )
            )
        )

        // Tip
        _tip.postValue(suggest(weather, totalCheckins))
    }

    /* ============================================================
       HABITS LOADER (flexible to teammate schemas & locations)
       ============================================================ */

    data class HabitsSnapshot(
        val byDay: Map<String, Int>,   // "yyyy-MM-dd" -> count
        val totalProgress: Int,        // sum used for the top "Total Progress" card
        val completedCount: Int        // #habits with completed==true
    )

    private suspend fun loadHabitsFlexible(uid: String): HabitsSnapshot {
        // Helpers
        fun asBool(any: Any?): Boolean = when (any) {
            is Boolean -> any
            is Number  -> any.toInt() != 0
            is String  -> any.equals("true", true) || any == "1" ||
                    any.equals("done", true) || any.equals("completed", true)
            else -> false
        }

        fun normalizeDate(any: Any?): String? = when (any) {
            is Timestamp -> dayFmt.format(any.toDate())
            is Date      -> dayFmt.format(any)
            is String    -> when {
                any.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) -> any
                any.toLongOrNull() != null -> dayFmt.format(Date(any.toLong()))
                else -> null
            }
            else -> null
        }

        suspend fun collectFromQuery(q: Query): HabitsSnapshot {
            val snap = runCatching { q.get().await() }.getOrNull()
            if (snap == null || snap.isEmpty) return HabitsSnapshot(emptyMap(), 0, 0)

            val byDay = mutableMapOf<String, Int>()
            var total = 0
            var done = 0

            for (d in snap.documents) {
                val completed = asBool(d.get("completed") ?: d.get("isCompleted") ?: d.get("status"))
                val streak    = (d.getLong("streak") ?: 0L).toInt()
                val dateKey   =
                    normalizeDate(d.get("completionDate"))
                        ?: normalizeDate(d.get("completedAt"))
                        ?: normalizeDate(d.get("lastCheckIn"))
                        ?: normalizeDate(d.get("date"))

                if (dateKey != null) {
                    byDay[dateKey] = (byDay[dateKey] ?: 0) + 1
                    total += 1
                } else {
                    // No date: still contribute to totals so cards aren't zero
                    total += if (streak > 0) streak else if (completed) 1 else 0
                }
                if (completed) done += 1
            }
            return HabitsSnapshot(byDay, total, done)
        }

        // 1) users/{uid}/habits
        runCatching {
            val q = db.collection("users").document(uid).collection("habits")
            val res = collectFromQuery(q)
            if (res.totalProgress > 0 || res.byDay.isNotEmpty()) return res
        }

        // 2) top-level /habits filtered by ownerUid
        runCatching {
            val q = db.collection("habits").whereEqualTo("ownerUid", uid)
            val res = collectFromQuery(q)
            if (res.totalProgress > 0 || res.byDay.isNotEmpty()) return res
        }

        // 3) /habits/{uid}/habits (some teams nest user doc under /habits)
        runCatching {
            val q = db.collection("habits").document(uid).collection("habits")
            val res = collectFromQuery(q)
            if (res.totalProgress > 0 || res.byDay.isNotEmpty()) return res
        }

        // 4) Fallback: single doc at /habits/{uid}
        runCatching {
            val d = db.collection("habits").document(uid).get().await()
            if (d.exists()) {
                val completed = asBool(d.get("completed"))
                val streak = (d.getLong("streak") ?: 0L).toInt()
                val dateKey = normalizeDate(d.get("completionDate")) ?: normalizeDate(d.get("lastCheckIn"))
                val byDay = mutableMapOf<String, Int>()
                var total = 0
                var done = 0
                if (dateKey != null) { byDay[dateKey] = 1; total += 1 }
                else { total += if (streak > 0) streak else if (completed) 1 else 0 }
                if (completed) done += 1
                return HabitsSnapshot(byDay, total, done)
            }
        }

        return HabitsSnapshot(emptyMap(), 0, 0)
    }

    /* ============================================================
       Challenges fallback + suggestions
       ============================================================ */

    /** Friendly suggestions based on weather / progress; always returns a string. */
    private fun suggest(w: WeatherRepository.Snapshot?, checkins: Int = 0): String {
        if (w == null) {
            return if (checkins > 0)
                "Nice progress! Tip: try a zero-waste meal today."
            else
                "Tip: Log any challenge progress today to start your streak!"
        }
        val aqi = w.aqiIndex ?: 1
        val cond = (w.condition ?: "").lowercase(Locale.getDefault())
        val t = w.tempC ?: 26.0
        return when {
            aqi >= 4 -> "Air quality is poor (AQI $aqi). Focus on indoor eco-actions: sort recyclables, reduce idle power."
            "rain" in cond -> "Rainy day—fix a leaky tap or prep a meatless recipe."
            t > 32 -> "Hot (${t.toInt()}°C)! Set A/C to 25–27°C, close curtains at noon, and take short cool showers."
            else -> "Great weather—walk/cycle short trips and bring a reusable bottle."
        }
    }

    private fun publishEmpty() {
        _checkins.postValue(0)
        _chDone.postValue(0)
        _bar.postValue(BarData(BarDataSet(emptyList(), "7-day")))
        _line.postValue(LineData(LineDataSet(emptyList(), "30-day")))
    }
}
