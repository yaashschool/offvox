package com.yaash.offvox.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.yaash.offvox.OffVoxApp
import com.yaash.offvox.R
import com.yaash.offvox.models.DownloadStage
import com.yaash.offvox.models.LanguagePackSpec
import com.yaash.offvox.models.ModelDownloader
import com.yaash.offvox.models.ModelImporter
import com.yaash.offvox.models.ModelRepository
import com.yaash.offvox.prefs.OffVoxPreferences
import java.util.concurrent.Executors

class LanguagesActivity : AppCompatActivity() {

    private lateinit var modelRepo: ModelRepository
    private lateinit var prefs: OffVoxPreferences
    private lateinit var container: LinearLayout
    private lateinit var statusBanner: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvStorage: TextView

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private var busy = false

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null || busy) return@registerForActivityResult
        setBusy(true, getString(R.string.lang_importing))
        ioExecutor.execute {
            try {
                val res = ModelImporter.importFromUri(this, uri, modelRepo.modelsDir)
                runOnUiThread {
                    setBusy(false, getString(R.string.lang_import_success, res.installedFile.name))
                    renderList()
                }
            } catch (t: Throwable) {
                runOnUiThread {
                    setBusy(false, getString(R.string.lang_error, t.message ?: "Import failed"))
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_languages)
        EdgeToEdgeInsets.applySystemBarPadding(findViewById(R.id.root_scroll))

        val app = application as OffVoxApp
        modelRepo = app.modelRepository
        prefs = app.prefs

        container = findViewById(R.id.ll_packs_container)
        statusBanner = findViewById(R.id.tv_lang_status)
        progressBar = findViewById(R.id.pb_lang_download)
        tvStorage = findViewById(R.id.tv_storage_used)

        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<View>(R.id.btn_import_local).setOnClickListener {
            importLauncher.launch(arrayOf("*/*"))
        }

        renderList()
    }

    override fun onDestroy() {
        super.onDestroy()
        ioExecutor.shutdown()
    }

    private fun renderList() {
        container.removeAllViews()
        val usedMb = modelRepo.totalStorageBytes() / (1024.0 * 1024.0)
        val vadReady = modelRepo.isVadInstalled()
        val paraReady = modelRepo.isParaInstalled()
        tvStorage.text = getString(
            R.string.lang_storage_summary,
            usedMb,
            if (vadReady) getString(R.string.yes) else getString(R.string.no),
            if (paraReady) getString(R.string.yes) else getString(R.string.no)
        )

        val inflater = LayoutInflater.from(this)
        for (pack in modelRepo.manifest.packs) {
            val row = inflater.inflate(R.layout.item_language_pack, container, false)
            bindPackRow(row, pack)
            container.addView(row)
        }

        // Optional paragraph formatting model card
        modelRepo.manifest.para?.let { para ->
            val row = inflater.inflate(R.layout.item_language_pack, container, false)
            val installed = modelRepo.isParaInstalled()
            row.findViewById<TextView>(R.id.tv_pack_badge).apply {
                text = "¶"
                setBackgroundResource(
                    if (installed) R.drawable.bg_icon_circle_green else R.drawable.bg_icon_circle_slate
                )
            }
            row.findViewById<TextView>(R.id.tv_pack_title).text = getString(R.string.para_pack_title)
            row.findViewById<TextView>(R.id.tv_pack_meta).text = getString(
                R.string.para_pack_meta,
                para.compressedSizeBytes / (1024.0 * 1024.0)
            )
            val primaryBtn = row.findViewById<Button>(R.id.btn_pack_primary)
            val secondaryBtn = row.findViewById<Button>(R.id.btn_pack_secondary)
            if (installed) {
                primaryBtn.text = getString(R.string.installed)
                primaryBtn.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_check_circle, 0, 0, 0)
                primaryBtn.setBackgroundResource(R.drawable.bg_btn_secondary)
                primaryBtn.isEnabled = false
                secondaryBtn.visibility = View.VISIBLE
                secondaryBtn.text = getString(R.string.delete)
                secondaryBtn.setOnClickListener {
                    modelRepo.deleteCustomFile(para.installedName)
                    renderList()
                }
            } else {
                primaryBtn.text = getString(R.string.download)
                primaryBtn.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_download, 0, 0, 0)
                primaryBtn.setBackgroundResource(R.drawable.bg_btn_primary)
                primaryBtn.isEnabled = !busy
                primaryBtn.setOnClickListener { downloadParaModel() }
                secondaryBtn.visibility = View.GONE
            }
            container.addView(row)
        }
    }

    private fun bindPackRow(row: View, pack: LanguagePackSpec) {
        val installed = modelRepo.isPackInstalled(pack)
        val isActive = prefs.activePackId == pack.id
        val sizeMb = pack.compressedSizeBytes / (1024.0 * 1024.0)

        val badgeText = when (pack.id) {
            "en-es-it-pt" -> "EN"
            "hi-mr-ur" -> "हि"
            "ta-te-kn-ml" -> "த"
            "gu-bn-pa-si-or-as" -> "বা"
            "en-ru-uk" -> "RU"
            else -> pack.primaryLanguage.uppercase().take(2)
        }
        row.findViewById<TextView>(R.id.tv_pack_badge).apply {
            text = badgeText
            setBackgroundResource(
                when {
                    installed && isActive -> R.drawable.bg_icon_circle_green
                    installed -> R.drawable.bg_icon_circle_blue
                    else -> R.drawable.bg_icon_circle_slate
                }
            )
        }

        row.findViewById<TextView>(R.id.tv_pack_title).text = pack.nativeName
        row.findViewById<TextView>(R.id.tv_pack_meta).text = buildString {
            append(pack.displayName)
            append("\n")
            append(String.format("%.1f MiB", sizeMb))
            append(" • ")
            append(pack.languages.joinToString(", ") { it.uppercase() })
            if (installed && isActive) {
                append(" • Active")
            }
        }

        val primaryBtn = row.findViewById<Button>(R.id.btn_pack_primary)
        val secondaryBtn = row.findViewById<Button>(R.id.btn_pack_secondary)

        if (installed) {
            primaryBtn.text = if (isActive) getString(R.string.active) else getString(R.string.use_pack)
            primaryBtn.setCompoundDrawablesRelativeWithIntrinsicBounds(
                if (isActive) R.drawable.ic_check_circle else 0, 0, 0, 0
            )
            primaryBtn.setBackgroundResource(
                if (isActive) R.drawable.bg_btn_secondary else R.drawable.bg_btn_success
            )
            primaryBtn.setTextColor(
                if (isActive) 0xFF10B981.toInt() else 0xFF052E16.toInt()
            )
            primaryBtn.isEnabled = !busy && !isActive
            primaryBtn.setOnClickListener {
                prefs.activePackId = pack.id
                prefs.activeLanguage = pack.primaryLanguage
                statusBanner.text = getString(R.string.lang_selected, pack.nativeName)
                renderList()
            }
            secondaryBtn.visibility = View.VISIBLE
            secondaryBtn.text = getString(R.string.delete)
            secondaryBtn.isEnabled = !busy
            secondaryBtn.setOnClickListener {
                modelRepo.deletePack(pack)
                renderList()
            }
        } else {
            primaryBtn.text = getString(R.string.download)
            primaryBtn.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_download, 0, 0, 0)
            primaryBtn.setBackgroundResource(R.drawable.bg_btn_primary)
            primaryBtn.setTextColor(0xFFFFFFFF.toInt())
            primaryBtn.isEnabled = !busy
            primaryBtn.setOnClickListener { downloadPack(pack) }
            secondaryBtn.visibility = View.GONE
        }
    }

    private fun downloadPack(pack: LanguagePackSpec) {
        if (busy) return
        setBusy(true, getString(R.string.lang_downloading, pack.nativeName, 0))
        ioExecutor.execute {
            try {
                if (!modelRepo.isVadInstalled()) {
                    val vad = modelRepo.manifest.vad
                    ModelDownloader.downloadAndInstall(
                        url = vad.url,
                        expectedSha256 = vad.sha256Compressed,
                        expectedSizeBytes = vad.compressedSizeBytes,
                        targetDir = modelRepo.modelsDir,
                        installedName = vad.installedName
                    ) { p ->
                        runOnUiThread {
                            progressBar.progress = p.percent
                            statusBanner.text = getString(R.string.lang_downloading_vad, p.percent)
                        }
                    }
                }

                ModelDownloader.downloadAndInstall(
                    url = pack.url,
                    expectedSha256 = pack.sha256Compressed,
                    expectedSizeBytes = pack.compressedSizeBytes,
                    targetDir = modelRepo.modelsDir,
                    installedName = pack.installedName
                ) { p ->
                    runOnUiThread {
                        progressBar.progress = p.percent
                        statusBanner.text = when (p.stage) {
                            DownloadStage.DOWNLOADING ->
                                getString(R.string.lang_downloading, pack.nativeName, p.percent)
                            DownloadStage.VERIFYING ->
                                getString(R.string.lang_verifying, pack.nativeName)
                            DownloadStage.EXTRACTING ->
                                getString(R.string.lang_extracting, pack.nativeName)
                            DownloadStage.DONE ->
                                getString(R.string.lang_installed, pack.nativeName)
                        }
                    }
                }

                if (prefs.activePackId.isBlank()) {
                    prefs.activePackId = pack.id
                    prefs.activeLanguage = pack.primaryLanguage
                }

                runOnUiThread {
                    setBusy(false, getString(R.string.lang_installed, pack.nativeName))
                    renderList()
                }
            } catch (t: Throwable) {
                runOnUiThread {
                    setBusy(false, getString(R.string.lang_error, t.message ?: "Download failed"))
                    renderList()
                }
            }
        }
    }

    private fun downloadParaModel() {
        val para = modelRepo.manifest.para ?: return
        if (busy) return
        setBusy(true, getString(R.string.lang_downloading, para.id, 0))
        ioExecutor.execute {
            try {
                ModelDownloader.downloadAndInstall(
                    url = para.url,
                    expectedSha256 = para.sha256Compressed,
                    expectedSizeBytes = para.compressedSizeBytes,
                    targetDir = modelRepo.modelsDir,
                    installedName = para.installedName
                ) { p ->
                    runOnUiThread {
                        progressBar.progress = p.percent
                        statusBanner.text = getString(R.string.lang_downloading, "tinypar", p.percent)
                    }
                }
                prefs.paragraphModelEnabled = true
                runOnUiThread {
                    setBusy(false, getString(R.string.lang_installed, "tinypar"))
                    renderList()
                }
            } catch (t: Throwable) {
                runOnUiThread {
                    setBusy(false, getString(R.string.lang_error, t.message ?: "Download failed"))
                }
            }
        }
    }

    private fun setBusy(active: Boolean, message: String) {
        busy = active
        progressBar.visibility = if (active) View.VISIBLE else View.GONE
        if (!active) progressBar.progress = 0
        statusBanner.text = message
        renderList()
    }
}
