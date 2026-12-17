package com.cyberpunk.launcher

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        val prefs = Prefs(this)

        val title = findViewById<View>(R.id.splash_title)
        title.scaleX = 0.7f
        title.scaleY = 0.7f
        title.alpha = 0f
        ObjectAnimator.ofFloat(title, "alpha", 0f, 1f).setDuration(350).start()
        ObjectAnimator.ofFloat(title, "scaleX", 0.7f, 1f).apply {
            duration = 450
            interpolator = AccelerateDecelerateInterpolator()
        }.start()
        ObjectAnimator.ofFloat(title, "scaleY", 0.7f, 1f).apply {
            duration = 450
            interpolator = AccelerateDecelerateInterpolator()
        }.start()

        title.animate().setStartDelay(900).setDuration(250).setListener(object : AnimatorListenerAdapter() {
            private var cancelled = false
            override fun onAnimationCancel(animation: Animator) { cancelled = true }
            override fun onAnimationEnd(animation: Animator) {
                if (cancelled || isFinishing) return
                val next = if (prefs.onboarded) MainActivity::class.java else OnboardingActivity::class.java
                startActivity(Intent(this@SplashActivity, next))
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                finish()
            }
        }).start()
    }
}
