package com.example.medicinereminder

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.example.medicinereminder.databinding.ActivitySplashBinding

class SplashActivity : BaseActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val openHome = Runnable {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets(binding.root)
    }

    override fun onStart() {
        super.onStart()
        handler.postDelayed(openHome, 1800)
    }

    override fun onStop() {
        handler.removeCallbacks(openHome)
        super.onStop()
    }
}
