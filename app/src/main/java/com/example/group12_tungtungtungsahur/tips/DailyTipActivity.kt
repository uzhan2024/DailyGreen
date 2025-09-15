package com.example.group12_tungtungtungsahur.tips

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.os.Bundle
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.appcompat.app.AppCompatActivity
import com.example.group12_tungtungtungsahur.R
import com.example.group12_tungtungtungsahur.databinding.ActivityDailyTipBinding
import com.google.android.material.appbar.MaterialToolbar
import kotlin.random.Random

data class EcoTip(
    val text: String,
    val icon: String,
    val category: String
)

class DailyTipActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDailyTipBinding
    private var currentTipIndex = 0

    private val tips = listOf(
        EcoTip("Use a reusable water bottle instead of plastic ones.", "💧", "Water Conservation"),
        EcoTip("Turn off lights when not in use to save energy.", "💡", "Energy Saving"),
        EcoTip("Recycle paper, plastic, and glass properly.", "♻️", "Recycling"),
        EcoTip("Bring your own bags when shopping.", "🛍️", "Waste Reduction"),
        EcoTip("Take shorter showers to save water.", "🚿", "Water Conservation"),
        EcoTip("Plant a tree or maintain a small garden.", "🌱", "Nature"),
        EcoTip("Compost your food waste if possible.", "🍃", "Waste Reduction"),
        EcoTip("Avoid single-use plastic straws and utensils.", "🥤", "Plastic Free"),
        EcoTip("Use energy-efficient appliances at home.", "⚡", "Energy Saving"),
        EcoTip("Walk or cycle for short trips instead of driving.", "🚶", "Transportation"),
        EcoTip("Buy local and seasonal produce when possible.", "🥕", "Sustainable Living"),
        EcoTip("Unplug electronics when not in use.", "🔌", "Energy Saving"),
        EcoTip("Use natural cleaning products instead of chemicals.", "🧽", "Health & Environment"),
        EcoTip("Support companies with sustainable practices.", "🏢", "Conscious Consumerism"),
        EcoTip("Reduce meat consumption for environmental benefits.", "🥗", "Diet & Environment")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDailyTipBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupInitialTip()
        setupClickListeners()
    }

    private fun setupToolbar() {
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        // No close button functionality
    }

    private fun setupInitialTip() {
        currentTipIndex = Random.nextInt(tips.size)
        showTip(currentTipIndex)
    }

    private fun setupClickListeners() {
        binding.btnNextTip.setOnClickListener {
            animateToNextTip()
        }
    }

    private fun animateToNextTip() {
        binding.btnNextTip.isEnabled = false // disable button during animation

        // Animate out current tip
        val fadeOut = ObjectAnimator.ofFloat(binding.tvDailyTip, "alpha", 1f, 0f)
        val scaleOut = ObjectAnimator.ofFloat(binding.tvDailyTip, "scaleX", 1f, 0.8f)
        val iconFadeOut = ObjectAnimator.ofFloat(binding.tvTipIcon, "alpha", 1f, 0f)

        fadeOut.duration = 200
        scaleOut.duration = 200
        iconFadeOut.duration = 200

        fadeOut.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                super.onAnimationEnd(animation)

                // Move to next tip
                currentTipIndex = (currentTipIndex + 1) % tips.size
                showTip(currentTipIndex)

                // Animate in new tip
                val fadeIn = ObjectAnimator.ofFloat(binding.tvDailyTip, "alpha", 0f, 1f)
                val scaleIn = ObjectAnimator.ofFloat(binding.tvDailyTip, "scaleX", 0.8f, 1f)
                val iconFadeIn = ObjectAnimator.ofFloat(binding.tvTipIcon, "alpha", 0f, 1f)

                fadeIn.duration = 300
                scaleIn.duration = 300
                iconFadeIn.duration = 300

                fadeIn.interpolator = AccelerateDecelerateInterpolator()
                scaleIn.interpolator = AccelerateDecelerateInterpolator()
                iconFadeIn.interpolator = AccelerateDecelerateInterpolator()

                fadeIn.addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        super.onAnimationEnd(animation)
                        binding.btnNextTip.isEnabled = true // re-enable after animation
                    }
                })

                fadeIn.start()
                scaleIn.start()
                iconFadeIn.start()
            }
        })

        fadeOut.start()
        scaleOut.start()
        iconFadeOut.start()

        // Button press animation
        val buttonScaleX = PropertyValuesHolder.ofFloat("scaleX", 1f, 0.95f, 1f)
        val buttonScaleY = PropertyValuesHolder.ofFloat("scaleY", 1f, 0.95f, 1f)
        val buttonAnimator = ObjectAnimator.ofPropertyValuesHolder(binding.btnNextTip, buttonScaleX, buttonScaleY)
        buttonAnimator.duration = 150
        buttonAnimator.start()
    }

    private fun showTip(index: Int) {
        val tip = tips[index]

        binding.tvDailyTip.text = tip.text
        binding.tvTipIcon.text = tip.icon
        binding.tvTipCategory.text = tip.category
        binding.tvTipCounter.text = "Tip ${index + 1} of ${tips.size}"

        // Subtle entrance animation
        binding.tvDailyTip.alpha = 0f
        binding.tvTipIcon.alpha = 0f

        binding.tvDailyTip.animate()
            .alpha(1f)
            .setDuration(300)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()

        binding.tvTipIcon.animate()
            .alpha(1f)
            .setDuration(300)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
    }
}
