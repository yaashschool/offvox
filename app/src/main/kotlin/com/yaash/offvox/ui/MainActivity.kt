package com.yaash.offvox.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.yaash.offvox.OffVoxApp
import com.yaash.offvox.R
import com.yaash.offvox.models.LanguageNames

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatusSummary: TextView
    private lateinit var tvSetupCount: TextView
    private lateinit var tvStepMic: TextView
    private lateinit var tvStepModel: TextView
    private lateinit var tvStepEnable: TextView
    private lateinit var iconBgMic: FrameLayout
    private lateinit var iconBgModel: FrameLayout
    private lateinit var iconBgEnable: FrameLayout
    private lateinit var ivCheckMic: ImageView
    private lateinit var ivCheckModel: ImageView
    private lateinit var ivCheckEnable: ImageView

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshStatus() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        EdgeToEdgeInsets.applySystemBarPadding(findViewById(R.id.root_scroll))

        tvStatusSummary = findViewById(R.id.tv_status_summary)
        tvSetupCount = findViewById(R.id.tv_setup_count)
        tvStepMic = findViewById(R.id.tv_step_mic)
        tvStepModel = findViewById(R.id.tv_step_model)
        tvStepEnable = findViewById(R.id.tv_step_enable)
        iconBgMic = findViewById(R.id.icon_bg_mic)
        iconBgModel = findViewById(R.id.icon_bg_model)
        iconBgEnable = findViewById(R.id.icon_bg_enable)
        ivCheckMic = findViewById(R.id.iv_check_mic)
        ivCheckModel = findViewById(R.id.iv_check_model)
        ivCheckEnable = findViewById(R.id.iv_check_enable)

        findViewById<View>(R.id.btn_grant_mic).setOnClickListener {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
        findViewById<View>(R.id.btn_open_languages).setOnClickListener {
            startActivity(Intent(this, LanguagesActivity::class.java))
        }
        findViewById<View>(R.id.btn_enable_ime).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        findViewById<View>(R.id.btn_switch_ime).setOnClickListener {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        }
        findViewById<View>(R.id.btn_open_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val app = application as OffVoxApp
        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val hasModel = app.modelRepository.hasAnyModelInstalled()
        val isEnabled = isOffVoxEnabled()
        val installedPacks = app.modelRepository.getInstalledPacks()

        val doneCount = listOf(hasMic, hasModel, isEnabled).count { it }
        tvSetupCount.text = "$doneCount / 3 Done"
        tvSetupCount.setTextColor(
            if (doneCount == 3) Color.parseColor("#10B981") else Color.parseColor("#FACC15")
        )

        // Step 1: Mic
        updateStepState(iconBgMic, ivCheckMic, hasMic)
        tvStepMic.text = if (hasMic) {
            "Permission granted — ready to listen"
        } else {
            "Tap to allow on-device voice input"
        }

        // Step 2: Models
        updateStepState(iconBgModel, ivCheckModel, hasModel)
        tvStepModel.text = if (hasModel) {
            val names = installedPacks.joinToString(", ") { it.nativeName }
                .ifEmpty { getString(R.string.custom_pack_label) }
            "Installed: $names"
        } else {
            "Download English, Hindi, Tamil or import local"
        }

        // Step 3: Enable IME
        updateStepState(iconBgEnable, ivCheckEnable, isEnabled)
        tvStepEnable.text = if (isEnabled) {
            "Enabled in Android keyboard settings"
        } else {
            "Turn on OffVox in system keyboard settings"
        }

        if (doneCount == 3) {
            tvStatusSummary.text = "● Ready • ${LanguageNames.display(app.prefs.activeLanguage)}"
            tvStatusSummary.setTextColor(Color.parseColor("#10B981"))
        } else {
            tvStatusSummary.text = "● Setup ${doneCount}/3 • Tap steps below"
            tvStatusSummary.setTextColor(Color.parseColor("#FACC15"))
        }
    }

    private fun updateStepState(iconBg: FrameLayout, statusIcon: ImageView, done: Boolean) {
        iconBg.setBackgroundResource(
            if (done) R.drawable.bg_icon_circle_green else R.drawable.bg_icon_circle_blue
        )
        statusIcon.setImageResource(
            if (done) R.drawable.ic_check_circle else R.drawable.ic_chevron_right
        )
    }

    private fun isOffVoxEnabled(): Boolean {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
        return imm.enabledInputMethodList.any { it.packageName == packageName }
    }
}
