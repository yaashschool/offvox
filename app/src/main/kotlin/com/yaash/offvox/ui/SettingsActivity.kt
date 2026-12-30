package com.yaash.offvox.ui

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.yaash.offvox.OffVoxApp
import com.yaash.offvox.R
import com.yaash.offvox.prefs.OffVoxPreferences

class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: OffVoxPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        EdgeToEdgeInsets.applySystemBarPadding(findViewById(R.id.root_scroll))
        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }

        prefs = (application as OffVoxApp).prefs

        val swLight = findViewById<Switch>(R.id.sw_high_contrast_light)
        val swHaptics = findViewById<Switch>(R.id.sw_haptics)
        val swCommands = findViewById<Switch>(R.id.sw_voice_commands)
        val swPara = findViewById<Switch>(R.id.sw_para_model)
        val swLowCpu = findViewById<Switch>(R.id.sw_low_cpu)
        val rgScale = findViewById<RadioGroup>(R.id.rg_button_scale)
        val etDict = findViewById<EditText>(R.id.et_custom_dictionary)
        val btnSaveDict = findViewById<Button>(R.id.btn_save_dictionary)

        swLight.isChecked = prefs.highContrastLight
        swHaptics.isChecked = prefs.hapticsEnabled
        swCommands.isChecked = prefs.voiceCommandsEnabled
        swPara.isChecked = prefs.paragraphModelEnabled
        swLowCpu.isChecked = prefs.lowCpuMode

        when (prefs.buttonScalePercent) {
            in 130..150 -> rgScale.check(R.id.rb_scale_xl)
            in 110..129 -> rgScale.check(R.id.rb_scale_lg)
            else -> rgScale.check(R.id.rb_scale_normal)
        }

        swLight.setOnCheckedChangeListener { _, checked -> prefs.highContrastLight = checked }
        swHaptics.setOnCheckedChangeListener { _, checked -> prefs.hapticsEnabled = checked }
        swCommands.setOnCheckedChangeListener { _, checked -> prefs.voiceCommandsEnabled = checked }
        swPara.setOnCheckedChangeListener { _, checked -> prefs.paragraphModelEnabled = checked }
        swLowCpu.setOnCheckedChangeListener { _, checked -> prefs.lowCpuMode = checked }

        rgScale.setOnCheckedChangeListener { _, checkedId ->
            prefs.buttonScalePercent = when (checkedId) {
                R.id.rb_scale_xl -> 135
                R.id.rb_scale_lg -> 118
                else -> 100
            }
        }

        val currentLang = prefs.activeLanguage
        val currentMap = prefs.getCustomReplacements(currentLang)
        etDict.setText(currentMap.entries.joinToString("\n") { "${it.key} = ${it.value}" })

        btnSaveDict.setOnClickListener {
            val parsed = LinkedHashMap<String, String>()
            etDict.text.toString().lineSequence().forEach { line ->
                val idx = line.indexOf('=')
                if (idx > 0) {
                    val key = line.substring(0, idx).trim()
                    val value = line.substring(idx + 1).trim()
                    if (key.isNotEmpty() && value.isNotEmpty()) {
                        parsed[key] = value
                    }
                }
            }
            prefs.setCustomReplacements(currentLang, parsed)
            Toast.makeText(this, getString(R.string.dict_saved, parsed.size), Toast.LENGTH_SHORT).show()
        }
    }
}
