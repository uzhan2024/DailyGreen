package com.example.group12_tungtungtungsahur.habit

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.work.*
import com.example.group12_tungtungtungsahur.R
import com.example.group12_tungtungtungsahur.databinding.ActivityHabitsBinding
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class HabitsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHabitsBinding
    private val db = FirebaseFirestore.getInstance()
    private lateinit var adapter: HabitAdapter
    private val habits = mutableListOf<Habit>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHabitsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Set up toolbar (no close button functionality)
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        // Removed close button functionality as requested

        // Adapter init
        adapter = HabitAdapter(habits,
            onCheckedChange = { habit, isChecked -> onHabitCheckedChanged(habit, isChecked) },
            onDeleteClick = { habit -> deleteHabit(habit) }
        )

        binding.rvHabits.layoutManager = LinearLayoutManager(this)
        binding.rvHabits.adapter = adapter

        // Add new habit
        binding.btnAddHabit.setOnClickListener {
            val name = binding.etHabitName.text.toString().trim()
            if (name.isNotEmpty()) createHabit(name)
            else binding.tvStatus.text = "Please enter a habit name"
        }

        // User check-in button (optional)
        binding.btnCheckIn.setOnClickListener { performCheckIn() }

        // Firestore listener
        listenForHabits()

        // Schedule notifications (WorkManager)
        scheduleMorningNotification()
        scheduleStreakReminder()
    }

    // -------------------------
    // Habit CRUD
    // -------------------------
    private fun createHabit(name: String) {
        val doc = hashMapOf(
            "name" to name,
            "completed" to false,
            "completionDate" to null,
            "streak" to 0,
            "lastCheckIn" to null
        )
        db.collection("habits")
            .add(doc)
            .addOnSuccessListener {
                binding.tvStatus.text = "Habit added"
                binding.etHabitName.setText("")
            }
            .addOnFailureListener { e ->
                binding.tvStatus.text = "Error: ${e.message}"
                Log.e("Habits", "createHabit failed", e)
            }
    }

    private fun deleteHabit(habit: Habit) {
        if (habit.id.isBlank()) return
        db.collection("habits").document(habit.id)
            .delete()
            .addOnSuccessListener { binding.tvStatus.text = "Deleted ${habit.name}" }
            .addOnFailureListener { e ->
                binding.tvStatus.text = "Error: ${e.message}"
                Log.e("Habits", "deleteHabit failed", e)
            }
    }

    private fun listenForHabits() {
        db.collection("habits")
            .orderBy("name", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) { Log.w("Habits", "listen failed", e); return@addSnapshotListener }
                if (snapshots != null) {
                    val list = snapshots.documents.map { doc ->
                        val h = doc.toObject(Habit::class.java) ?: Habit()
                        h.id = doc.id
                        h
                    }
                    habits.clear()
                    habits.addAll(list)
                    adapter.updateData(habits)
                }
            }
    }

    private fun onHabitCheckedChanged(habit: Habit, isChecked: Boolean) {
        val updates = HashMap<String, Any>()
        val today = todayString()

        if (isChecked) {
            val newStreak = if (isYesterday(habit.completionDate)) habit.streak + 1 else 1
            updates["completed"] = true
            updates["completionDate"] = today
            updates["streak"] = newStreak
            updates["lastCheckIn"] = today
        } else {
            updates["completed"] = false
            updates["completionDate"] = FieldValue.delete()
            updates["streak"] = 0
            updates["lastCheckIn"] = FieldValue.delete()
        }

        if (habit.id.isNotBlank()) {
            db.collection("habits").document(habit.id)
                .update(updates as Map<String, Any>)
                .addOnSuccessListener { Log.d("Habits", "updated ${habit.name}") }
                .addOnFailureListener { e -> Log.e("Habits", "update failed", e) }
        }
    }

    // -------------------------
    // User Check-In
    // -------------------------
    private fun performCheckIn() {
        val today = todayString()
        var checkedAny = false
        habits.forEach { habit ->
            if (habit.lastCheckIn != today) {
                val newStreak = if (isYesterday(habit.lastCheckIn)) habit.streak + 1 else 1
                db.collection("habits").document(habit.id)
                    .update(
                        mapOf(
                            "lastCheckIn" to today,
                            "streak" to newStreak,
                            "completed" to true,
                            "completionDate" to today
                        )
                    )
                checkedAny = true
            }
        }
        binding.tvStatus.text =
            if (checkedAny) "Checked in for today! Keep your streak 🔥"
            else "Already checked in today!"
    }

    // -------------------------
    // Utilities
    // -------------------------
    private fun todayString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date())
    }

    private fun isYesterday(dateStr: String?): Boolean {
        if (dateStr.isNullOrBlank()) return false
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()
        cal.add(Calendar.DATE, -1)
        return try { dateStr == sdf.format(cal.time) } catch (t: Throwable) { false }
    }

    // -------------------------
    // Notifications (WorkManager)
    // -------------------------
    private fun scheduleMorningNotification() {
        val workRequest = PeriodicWorkRequestBuilder<com.example.group12_tungtungtungsahur.notifications.MorningNotificationWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(calculateInitialDelay(7, 30), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "morning_notification",
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    private fun scheduleStreakReminder() {
        val workRequest = PeriodicWorkRequestBuilder<com.example.group12_tungtungtungsahur.notifications.StreakReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(calculateInitialDelay(20, 0), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "streak_reminder",
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    private fun calculateInitialDelay(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance()
        target.set(Calendar.HOUR_OF_DAY, hour)
        target.set(Calendar.MINUTE, minute)
        target.set(Calendar.SECOND, 0)
        if (target.before(now)) target.add(Calendar.DATE, 1)
        return target.timeInMillis - now.timeInMillis
    }
}
