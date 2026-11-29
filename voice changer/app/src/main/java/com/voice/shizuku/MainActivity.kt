package com.voice.shizuku

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.switchmaterial.SwitchMaterial
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private lateinit var switchShizuku: SwitchMaterial
    private lateinit var chipGroupVoices: ChipGroup
    private lateinit var btnToggleService: MaterialButton

    private val SHIZUKU_PERMISSION_REQUEST_CODE = 1001
    private val AUDIO_PERMISSION_REQUEST_CODE = 1002

    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                switchShizuku.isChecked = true
                Toast.makeText(this, "Shizuku Granted Successfully", Toast.LENGTH_SHORT).show()
            } else {
                switchShizuku.isChecked = false
                Toast.makeText(this, "Shizuku Permission Denied", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        switchShizuku = findViewById(R.id.switchShizuku)
        chipGroupVoices = findViewById(R.id.chipGroupVoices)
        btnToggleService = findViewById(R.id.btnToggleService)

        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)

        checkPermissions()

        switchShizuku.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && !checkShizukuPermission()) {
                requestShizukuPermission()
            }
        }

        chipGroupVoices.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                R.id.chipFemale -> 1
                R.id.chipChild -> 2
                R.id.chipRobot -> 3
                else -> 0
            }
            val intent = Intent(this, RealtimeAudioService::class.java).apply {
                action = "ACTION_SET_MODE"
                putExtra("KEY_MODE", mode)
            }
            startService(intent)
        }

        btnToggleService.setOnClickListener {
            val serviceIntent = Intent(this, RealtimeAudioService::class.java)
            if (!RealtimeAudioService.isRunning) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), AUDIO_PERMISSION_REQUEST_CODE)
                    return@setOnClickListener
                }
                ContextCompat.startForegroundService(this, serviceIntent)
                btnToggleService.text = "Stop Audio Injector"
                btnToggleService.setBackgroundColor(getColor(android.R.color.holo_red_dark))
            } else {
                stopService(serviceIntent)
                btnToggleService.text = "Start Audio Injector"
                btnToggleService.setBackgroundColor(getColor(android.R.color.holo_green_dark))
            }
        }
    }

    private fun checkPermissions() {
        if (checkShizukuPermission()) {
            switchShizuku.isChecked = true
        }
    }

    private fun checkShizukuPermission(): Boolean {
        return try {
            if (Shizuku.isPreV11() || Shizuku.getVersion() < 11) {
                false
            } else {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun requestShizukuPermission() {
        try {
            if (Shizuku.isPreV11()) {
                Toast.makeText(this, "Shizuku version too old", Toast.LENGTH_SHORT).show()
            } else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Shizuku service not running!", Toast.LENGTH_LONG).show()
            switchShizuku.isChecked = false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
    }
}