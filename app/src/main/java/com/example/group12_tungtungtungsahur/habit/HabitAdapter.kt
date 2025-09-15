package com.example.group12_tungtungtungsahur.habit

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.group12_tungtungtungsahur.R

class HabitAdapter(
    private val habitList: MutableList<Habit>,
    private val onCheckedChange: (Habit, Boolean) -> Unit,
    private val onDeleteClick: (Habit) -> Unit
) : RecyclerView.Adapter<HabitAdapter.HabitViewHolder>() {

    inner class HabitViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(R.id.tvHabitName)
        val tvStreak: TextView = itemView.findViewById(R.id.tvHabitStreak)
        val cb: CheckBox = itemView.findViewById(R.id.cbHabitCompleted)
        val btnDelete: Button = itemView.findViewById(R.id.btnDeleteHabit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HabitViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_habit, parent, false)
        return HabitViewHolder(view)
    }

    override fun onBindViewHolder(holder: HabitViewHolder, position: Int) {
        val habit = habitList[position]

        holder.cb.setOnCheckedChangeListener(null)
        holder.tvName.text = habit.name
        holder.tvStreak.text = "${habit.streak}d"
        holder.cb.isChecked = habit.completed

        holder.cb.setOnCheckedChangeListener { _, isChecked ->
            onCheckedChange(habit, isChecked)
        }

        holder.btnDelete.setOnClickListener {
            onDeleteClick(habit)
        }
    }

    override fun getItemCount(): Int = habitList.size

    fun updateData(newList: List<Habit>) {
        habitList.clear()
        habitList.addAll(newList)
        notifyDataSetChanged()
    }
}
