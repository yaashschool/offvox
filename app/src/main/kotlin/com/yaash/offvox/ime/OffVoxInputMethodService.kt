package com.yaash.offvox.ime

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.ImageViewCompat
import com.yaash.offvox.OffVoxApp
import com.yaash.offvox.R
import com.yaash.offvox.audio.AudioRecorder
import com.yaash.offvox.commands.ConfigAssetLoader
import com.yaash.offvox.commands.DictionaryReplacer
import com.yaash.offvox.commands.UndoStack
import com.yaash.offvox.commands.VoiceCommand
import com.yaash.offvox.commands.VoiceCommandParser
import com.yaash.offvox.engine.SpeechEngine
import com.yaash.offvox.engine.SpeechEvent
import com.yaash.offvox.engine.TinyAsrEngine
import com.yaash.offvox.models.LanguageNames
import com.yaash.offvox.models.ModelRepository
import com.yaash.offvox.prefs.OffVoxPreferences
import com.yaash.offvox.ui.LanguagesActivity
import com.yaash.offvox.ui.MainActivity
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class OffVoxInputMethodService : InputMethodService() {

    private lateinit var prefs: OffVoxPreferences
    private lateinit var modelRepo: ModelRepository

    private val mainHandler = Handler(Looper.getMainLooper())
    private val engineExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "OffVoxTinyAsrWorker").apply { priority = Thread.MAX_PRIORITY - 1 }
    }

    private val engine: SpeechEngine = TinyAsrEngine()
    private val undoStack = UndoStack()
    private val isListening = AtomicBoolean(false)
    private val isFinishing = AtomicBoolean(false)

    private var audioRecorder: AudioRecorder? = null
    private var commandParser = VoiceCommandParser(emptyMap())
    private var dictionaryReplacer = DictionaryReplacer(emptyMap())
    private var currentSessionCommittedChars = 0

    // Bumped whenever Android moves us to another text box, so late speech results are dropped
    private var inputGeneration = 0

    // Bound views
    private var rootView: View? = null
    private var statusText: TextView? = null
    private var partialText: TextView? = null
    private var audioLevelBar: ProgressBar? = null
    private var openAppButton: View? = null
    private var openAppIcon: ImageView? = null
    private var micButton: View? = null
    private var micIcon: ImageView? = null
    private var micTitle: TextView? = null
    private var micSubtitle: TextView? = null
    private var undoButton: View? = null
    private var undoLabel: TextView? = null
    private var undoIcon: ImageView? = null
    private var deleteButton: View? = null
    private var deleteLabel: TextView? = null
    private var deleteIcon: ImageView? = null
    private var newlineButton: View? = null
    private var newlineLabel: TextView? = null
    private var newlineIcon: ImageView? = null
    private var sendButton: View? = null
    private var sendLabel: TextView? = null
    private var sendIcon: ImageView? = null
    private var quickLangsContainer: LinearLayout? = null
    private var langMoreButton: View? = null
    private var langMoreLabel: TextView? = null
    private var langMoreIcon: ImageView? = null
    private var langPickerPanel: View? = null
    private var allLangChipsContainer: LinearLayout? = null
    private var qwertyButton: View? = null
    private var qwertyLabel: TextView? = null
    private var qwertyIcon: ImageView? = null

    private data class LanguageChoice(
        val code: String,
        val packId: String,
        val packFile: File,
        val isPrimary: Boolean
    )

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        mainHandler.post {
            reloadConfigs()
            applyThemeAndScale()
            refreshLanguageUI()
        }
    }

    override fun onCreate() {
        super.onCreate()
        val app = application as OffVoxApp
        prefs = app.prefs
        modelRepo = app.modelRepository
        prefs.registerListener(prefsListener)
        reloadConfigs()
    }

    override fun onEvaluateInputViewShown(): Boolean {
        super.onEvaluateInputViewShown()
        return true
    }

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.ime_voice_pad, null)
        rootView = view
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val d = resources.displayMetrics.density
            v.setPadding(
                (8 * d).toInt() + nav.left,
                (6 * d).toInt(),
                (8 * d).toInt() + nav.right,
                (8 * d).toInt() + nav.bottom
            )
            insets
        }

        statusText = view.findViewById(R.id.tv_ime_status)
        partialText = view.findViewById(R.id.tv_ime_partial)
        audioLevelBar = view.findViewById(R.id.pb_audio_level)
        openAppButton = view.findViewById(R.id.btn_open_app)
        openAppIcon = view.findViewById(R.id.iv_open_app)

        micButton = view.findViewById(R.id.btn_mic)
        micIcon = view.findViewById(R.id.iv_mic_icon)
        micTitle = view.findViewById(R.id.tv_mic_title)
        micSubtitle = view.findViewById(R.id.tv_mic_subtitle)

        undoButton = view.findViewById(R.id.btn_undo)
        undoLabel = view.findViewById(R.id.tv_undo)
        undoIcon = view.findViewById(R.id.iv_undo)
        deleteButton = view.findViewById(R.id.btn_delete)
        deleteLabel = view.findViewById(R.id.tv_delete)
        deleteIcon = view.findViewById(R.id.iv_delete)
        newlineButton = view.findViewById(R.id.btn_newline)
        newlineLabel = view.findViewById(R.id.tv_newline)
        newlineIcon = view.findViewById(R.id.iv_newline)
        sendButton = view.findViewById(R.id.btn_send)
        sendLabel = view.findViewById(R.id.tv_send)
        sendIcon = view.findViewById(R.id.iv_send)

        quickLangsContainer = view.findViewById(R.id.ll_quick_langs)
        langMoreButton = view.findViewById(R.id.btn_lang_more)
        langMoreLabel = view.findViewById(R.id.tv_lang_more)
        langMoreIcon = view.findViewById(R.id.iv_lang_more)
        langPickerPanel = view.findViewById(R.id.ll_lang_picker_panel)
        allLangChipsContainer = view.findViewById(R.id.ll_all_lang_chips)

        qwertyButton = view.findViewById(R.id.btn_qwerty)
        qwertyLabel = view.findViewById(R.id.tv_qwerty)
        qwertyIcon = view.findViewById(R.id.iv_qwerty)

        openAppButton?.setOnClickListener {
            hapticTick()
            launchActivity(MainActivity::class.java)
        }
        view.findViewById<View>(R.id.btn_manage_packs_ime)?.setOnClickListener {
            hapticTick()
            langPickerPanel?.visibility = View.GONE
            launchActivity(LanguagesActivity::class.java)
        }
        micButton?.setOnClickListener { onMicPressed() }
        undoButton?.setOnClickListener {
            hapticTick()
            performUndo()
        }
        deleteButton?.setOnClickListener {
            hapticTick()
            performDeleteLastWord()
        }
        newlineButton?.setOnClickListener {
            hapticTick()
            performNewline()
        }
        sendButton?.setOnClickListener {
            hapticTick()
            performSendAction()
        }
        langMoreButton?.setOnClickListener {
            hapticTick()
            toggleLanguagePicker()
        }
        qwertyButton?.setOnClickListener {
            hapticTick()
            switchToQwerty()
        }

        applyThemeAndScale()
        refreshLanguageUI()
        updateIdleStatus()
        return view
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        // Also on restarts: web views reuse one Android view for many different text boxes
        forgetPreviousInput()
    }

    override fun onFinishInput() {
        super.onFinishInput()
        forgetPreviousInput()
    }

    /** Text dictated or deleted in one box must never reach the next one. */
    private fun forgetPreviousInput() {
        inputGeneration++
        undoStack.clear()
        currentSessionCommittedChars = 0
        if (isListening.get()) {
            stopListening(commitPending = false)
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        langPickerPanel?.visibility = View.GONE
        reloadConfigs()
        applyThemeAndScale()
        refreshLanguageUI()
        updateSendButtonLabel(info)
        if (!isListening.get()) {
            updateIdleStatus()
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        langPickerPanel?.visibility = View.GONE
        if (isListening.get()) {
            stopListening(commitPending = true)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        prefs.unregisterListener(prefsListener)
        stopListening(commitPending = false)
        engineExecutor.execute { engine.release() }
        engineExecutor.shutdown()
    }

    private fun reloadConfigs() {
        val lang = prefs.activeLanguage
        commandParser = ConfigAssetLoader.loadVoiceCommandParser(this, lang)
        dictionaryReplacer = ConfigAssetLoader.loadDictionaryReplacer(
            this,
            lang,
            prefs.getCustomReplacements(lang)
        )
    }

    private fun updateSendButtonLabel(info: EditorInfo?) {
        val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val label = when (action) {
            EditorInfo.IME_ACTION_SEARCH -> getString(R.string.key_search)
            EditorInfo.IME_ACTION_GO -> getString(R.string.key_go)
            EditorInfo.IME_ACTION_DONE -> getString(R.string.key_done)
            EditorInfo.IME_ACTION_NEXT -> getString(R.string.key_next)
            else -> getString(R.string.key_send)
        }
        sendLabel?.text = label
        sendButton?.contentDescription = label
    }

    private fun updateIdleStatus() {
        when {
            !hasMicPermission() -> {
                setStatus("Mic permission needed")
                setMicContent("Allow Microphone", "Tap to grant permission", R.drawable.ic_mic, false)
                micButton?.contentDescription = getString(R.string.status_mic_permission_needed)
            }
            !modelRepo.hasAnyModelInstalled() -> {
                setStatus("No language pack installed")
                setMicContent("Setup Language Pack", "Download English, Hindi, or Tamil", R.drawable.ic_download, false)
                micButton?.contentDescription = getString(R.string.status_no_model)
            }
            else -> {
                setStatus("Ready • ${LanguageNames.display(prefs.activeLanguage)}")
                setMicContent("Tap to Speak", "100% offline • On-device CPU", R.drawable.ic_mic, false)
                micButton?.contentDescription = getString(R.string.cd_mic_start)
            }
        }
        setPartialPreview("")
        audioLevelBar?.progress = 0
        styleMicButton(listening = false)
    }

    private fun setPartialPreview(text: String) {
        partialText?.text = text
        partialText?.visibility = if (text.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun setMicContent(title: String, subtitle: String, iconRes: Int, darkContent: Boolean) {
        micTitle?.text = title
        micSubtitle?.text = subtitle
        micIcon?.setImageResource(iconRes)
        val fg = if (darkContent) Color.parseColor("#000000") else Color.parseColor("#FFFFFF")
        val sub = if (darkContent) Color.parseColor("#27272A") else Color.parseColor("#DBEAFE")
        micTitle?.setTextColor(fg)
        micSubtitle?.setTextColor(sub)
        micIcon?.let { ImageViewCompat.setImageTintList(it, ColorStateList.valueOf(fg)) }
    }

    private fun onMicPressed() {
        langPickerPanel?.visibility = View.GONE
        if (!hasMicPermission()) {
            hapticTick()
            launchActivity(MainActivity::class.java)
            return
        }
        if (!modelRepo.hasAnyModelInstalled()) {
            hapticTick()
            launchActivity(LanguagesActivity::class.java)
            return
        }

        if (isListening.get()) {
            hapticStop()
            stopListening(commitPending = true)
        } else {
            hapticStart()
            startListening()
        }
    }

    private fun startListening() {
        if (isFinishing.get()) return
        if (!isListening.compareAndSet(false, true)) return

        val resolved = modelRepo.resolvePackFile(prefs.activePackId, prefs.activeLanguage)
        if (resolved == null || !modelRepo.isVadInstalled()) {
            isListening.set(false)
            setStatus(getString(R.string.status_no_model))
            return
        }

        val (packFile, packSpec) = resolved
        val vadFile = modelRepo.getVadFile()
        val paraFile = if (prefs.paragraphModelEnabled && modelRepo.isParaInstalled()) {
            modelRepo.getParaFile()
        } else {
            null
        }
        val activeLang = prefs.activeLanguage
        val beamWidth = prefs.beamWidth
        val lowCpu = prefs.lowCpuMode

        currentSessionCommittedChars = 0
        setStatus(getString(R.string.status_loading_model))
        setMicContent("Listening… Tap to Stop", LanguageNames.display(activeLang), R.drawable.ic_stop, true)
        micButton?.contentDescription = getString(R.string.cd_mic_stop)
        styleMicButton(listening = true)

        engineExecutor.execute {
            try {
                if (engine.loadedPackPath != packFile.absolutePath) {
                    engine.loadModel(
                        asrPath = packFile.absolutePath,
                        vadPath = vadFile.absolutePath,
                        paraPath = paraFile?.absolutePath,
                        pinBigCores = true
                    )
                } else {
                    engine.setParagraphModel(paraFile?.absolutePath)
                }

                val supported = engine.supportedLanguages
                val sessionLang = supported.firstOrNull { it.equals(activeLang, ignoreCase = true) }
                    ?: packSpec?.languages?.firstOrNull { it.equals(activeLang, ignoreCase = true) }
                    ?: supported.firstOrNull()
                    ?: activeLang

                if (!sessionLang.equals(activeLang, ignoreCase = true)) {
                    prefs.activeLanguage = sessionLang
                    mainHandler.post {
                        reloadConfigs()
                        refreshLanguageUI()
                    }
                }

                engine.startSession(sessionLang, beamWidth = beamWidth, lowCpu = lowCpu)

                if (!isListening.get()) {
                    engine.cancelSession()
                    return@execute
                }

                mainHandler.post {
                    if (isListening.get()) {
                        setStatus(getString(R.string.status_listening, LanguageNames.display(sessionLang)))
                        setMicContent("Listening… Tap to Stop", LanguageNames.display(sessionLang), R.drawable.ic_stop, true)
                        startAudioCapture()
                    }
                }
            } catch (t: Throwable) {
                isListening.set(false)
                mainHandler.post {
                    setStatus(getString(R.string.status_error, t.message ?: "Model load error"))
                    updateIdleStatus()
                }
            }
        }
    }

    private fun startAudioCapture() {
        val generation = inputGeneration
        val recorder = AudioRecorder(
            onAudioChunk = { samples, count, rms ->
                mainHandler.post {
                    if (isListening.get()) {
                        val level = (rms * 400f).toInt().coerceIn(0, 100)
                        audioLevelBar?.progress = level
                    }
                }
                engineExecutor.execute {
                    if (!isListening.get()) return@execute
                    val events = engine.pushAudio(samples, count)
                    if (events.isNotEmpty()) {
                        mainHandler.post {
                            if (generation == inputGeneration) handleSpeechEvents(events)
                        }
                    }
                }
            },
            onError = { message ->
                mainHandler.post {
                    setStatus(getString(R.string.status_error, message))
                    stopListening(commitPending = false)
                }
            }
        )
        audioRecorder = recorder
        if (!recorder.start()) {
            isListening.set(false)
            updateIdleStatus()
        }
    }

    private fun stopListening(commitPending: Boolean) {
        val wasListening = isListening.getAndSet(false)
        audioRecorder?.stop()
        audioRecorder = null
        audioLevelBar?.progress = 0

        if (!wasListening) return

        if (commitPending) {
            isFinishing.set(true)
            setStatus(getString(R.string.status_processing))
            setMicContent("Finalizing…", "Punctuating transcript", R.drawable.ic_mic, false)
            styleMicButton(listening = false)
            val generation = inputGeneration
            engineExecutor.execute {
                val finalEvents = try {
                    engine.finishSession()
                } catch (_: Throwable) {
                    emptyList()
                }
                mainHandler.post {
                    if (generation == inputGeneration) {
                        handleSpeechEvents(finalEvents)
                        currentInputConnection?.finishComposingText()
                    }
                    setPartialPreview("")
                    isFinishing.set(false)
                    updateIdleStatus()
                }
            }
        } else {
            engineExecutor.execute { engine.cancelSession() }
            currentInputConnection?.finishComposingText()
            setPartialPreview("")
            updateIdleStatus()
        }
    }

    private fun handleSpeechEvents(events: List<SpeechEvent>) {
        val ic = currentInputConnection ?: return
        for (event in events) {
            when (event) {
                is SpeechEvent.Partial -> {
                    val preview = event.text.trim()
                    setPartialPreview(preview)
                    if (preview.isNotEmpty()) {
                        val needsSpace = needsLeadingSpace()
                        ic.setComposingText(if (needsSpace) " $preview" else preview, 1)
                    } else {
                        ic.setComposingText("", 1)
                    }
                }
                is SpeechEvent.Commit -> {
                    setPartialPreview("")
                    ic.setComposingText("", 1)
                    val trimmed = event.text.trim()
                    if (trimmed.isEmpty()) continue

                    if (prefs.voiceCommandsEnabled) {
                        val cmd = commandParser.parse(trimmed)
                        if (cmd != null) {
                            hapticTick()
                            executeVoiceCommand(cmd)
                            continue
                        }
                    }

                    val replaced = dictionaryReplacer.apply(trimmed)
                    commitWithSmartSpacing(replaced)
                }
                is SpeechEvent.Replace -> {
                    if (currentSessionCommittedChars > 0) {
                        ic.deleteSurroundingText(currentSessionCommittedChars, 0)
                        currentSessionCommittedChars = 0
                    }
                    val replaced = dictionaryReplacer.apply(event.text.trim())
                    if (replaced.isNotEmpty()) {
                        commitWithSmartSpacing(replaced)
                    }
                }
                is SpeechEvent.EndOfUtterance -> Unit
            }
        }
    }

    private fun executeVoiceCommand(command: VoiceCommand) {
        when (command) {
            VoiceCommand.UNDO -> performUndo()
            VoiceCommand.DELETE -> performDeleteLastWord()
            VoiceCommand.NEWLINE -> performNewline()
            VoiceCommand.SEND -> performSendAction()
            VoiceCommand.CLEAR_ALL -> performClearAll()
        }
    }

    private fun commitWithSmartSpacing(text: String) {
        val ic = currentInputConnection ?: return
        val startsWithPunctuation = text.firstOrNull() in setOf('.', ',', '!', '?', '।', ':', ';', ')')
        val toInsert = if (!startsWithPunctuation && needsLeadingSpace()) " $text" else text
        ic.commitText(toInsert, 1)
        undoStack.recordInsert(toInsert)
        currentSessionCommittedChars += toInsert.length
    }

    private fun needsLeadingSpace(): Boolean {
        val before = currentInputConnection?.getTextBeforeCursor(2, 0) ?: return false
        if (before.isEmpty()) return false
        val last = before.last()
        return !last.isWhitespace() && last != '(' && last != '[' && last != '"'
    }

    private fun performUndo() {
        val ic = currentInputConnection ?: return
        ic.finishComposingText()
        when (val action = undoStack.pop()) {
            is UndoStack.Action.Inserted -> {
                ic.deleteSurroundingText(action.text.length, 0)
                setStatus(getString(R.string.status_undone))
            }
            is UndoStack.Action.Deleted -> {
                ic.commitText(action.text, 1)
                setStatus(getString(R.string.status_restored))
            }
            null -> setStatus(getString(R.string.status_nothing_to_undo))
        }
    }

    private fun performDeleteLastWord() {
        val ic = currentInputConnection ?: return
        ic.finishComposingText()
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            undoStack.recordDelete(selected.toString())
            ic.commitText("", 1)
            return
        }
        val before = ic.getTextBeforeCursor(64, 0)?.toString() ?: ""
        if (before.isEmpty()) return

        var end = before.length
        while (end > 0 && before[end - 1].isWhitespace()) end--
        var start = end
        while (start > 0 && !before[start - 1].isWhitespace()) start--
        val deleteCount = if (start < before.length) before.length - start else 1
        val deletedText = before.substring(before.length - deleteCount)
        undoStack.recordDelete(deletedText)
        ic.deleteSurroundingText(deleteCount, 0)
    }

    private fun performNewline() {
        val ic = currentInputConnection ?: return
        ic.finishComposingText()
        ic.commitText("\n", 1)
        undoStack.recordInsert("\n")
    }

    private fun performClearAll() {
        val ic = currentInputConnection ?: return
        ic.finishComposingText()
        val before = ic.getTextBeforeCursor(5_000, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(5_000, 0)?.toString().orEmpty()
        if (before.isNotEmpty() || after.isNotEmpty()) {
            undoStack.recordDelete(before + after)
            ic.deleteSurroundingText(before.length, after.length)
        }
    }

    private fun performSendAction() {
        val ic = currentInputConnection ?: return
        ic.finishComposingText()
        if (isListening.get()) {
            stopListening(commitPending = true)
            return
        }
        val info = currentInputEditorInfo
        val actionId = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val noEnterAction = (info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0
        if (!noEnterAction && actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
            if (ic.performEditorAction(actionId)) return
        }
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
    }

    private fun toggleLanguagePicker() {
        val panel = langPickerPanel ?: return
        if (panel.visibility == View.VISIBLE) {
            panel.visibility = View.GONE
        } else {
            refreshLanguageUI()
            panel.visibility = View.VISIBLE
        }
    }

    private fun selectLanguage(choice: LanguageChoice) {
        if (isListening.get()) stopListening(commitPending = false)
        prefs.activeLanguage = choice.code
        prefs.activePackId = choice.packId
        langPickerPanel?.visibility = View.GONE
        reloadConfigs()
        refreshLanguageUI()
        setStatus(getString(R.string.status_language_switched, LanguageNames.display(choice.code)))
    }

    private fun buildLanguageChoices(): List<LanguageChoice> {
        val list = mutableListOf<LanguageChoice>()
        for (pack in modelRepo.getInstalledPacks()) {
            val file = modelRepo.getPackFile(pack)
            list.add(LanguageChoice(pack.primaryLanguage, pack.id, file, isPrimary = true))
            for (lang in pack.languages) {
                if (!lang.equals(pack.primaryLanguage, ignoreCase = true)) {
                    list.add(LanguageChoice(lang, pack.id, file, isPrimary = false))
                }
            }
        }
        for (file in modelRepo.getCustomImportedPackFiles()) {
            list.add(LanguageChoice(prefs.activeLanguage, file.name, file, isPrimary = true))
        }
        return list
    }

    private fun refreshLanguageUI() {
        val quick = quickLangsContainer ?: return
        val all = allLangChipsContainer ?: return
        quick.removeAllViews()
        all.removeAllViews()

        val choices = buildLanguageChoices()
        val d = resources.displayMetrics.density
        val light = prefs.highContrastLight

        // Quick 1-tap row: primary language of each installed pack + active language if non-primary
        val quickList = choices.filter {
            it.isPrimary || (it.code.equals(prefs.activeLanguage, ignoreCase = true) && it.packId == prefs.activePackId)
        }.distinctBy { "${it.packId}:${it.code}" }

        if (quickList.isEmpty()) {
            val chip = buildLangChip(
                label = "Add Pack",
                active = false,
                light = light,
                compact = true
            ) {
                launchActivity(LanguagesActivity::class.java)
            }
            quick.addView(chip)
        } else {
            for (choice in quickList) {
                val active = choice.code.equals(prefs.activeLanguage, ignoreCase = true) &&
                    (prefs.activePackId.isBlank() || choice.packId == prefs.activePackId)
                val chip = buildLangChip(
                    label = choice.code.uppercase(),
                    active = active,
                    light = light,
                    compact = true
                ) {
                    hapticTick()
                    selectLanguage(choice)
                }
                chip.contentDescription = LanguageNames.display(choice.code)
                quick.addView(chip)
            }
        }

        // Expanded in-pad drawer: ALL languages across installed packs with full native names
        for (choice in choices.sortedWith(compareByDescending<LanguageChoice> { it.isPrimary }.thenBy { it.code })) {
            val active = choice.code.equals(prefs.activeLanguage, ignoreCase = true) &&
                (prefs.activePackId.isBlank() || choice.packId == prefs.activePackId)
            val chip = buildLangChip(
                label = LanguageNames.display(choice.code),
                active = active,
                light = light,
                compact = false
            ) {
                hapticTick()
                selectLanguage(choice)
            }
            all.addView(chip)
        }

        langMoreLabel?.text = if (langPickerPanel?.visibility == View.VISIBLE) "Hide ▴" else "All ▾"
    }

    private fun buildLangChip(
        label: String,
        active: Boolean,
        light: Boolean,
        compact: Boolean,
        onClick: () -> Unit
    ): TextView {
        val d = resources.displayMetrics.density
        val bgColor = when {
            active -> Color.parseColor("#2563EB")
            light -> Color.parseColor("#FFFFFF")
            else -> Color.parseColor("#131722")
        }
        val strokeColor = when {
            active -> Color.parseColor("#60A5FA")
            light -> Color.parseColor("#94A3B8")
            else -> Color.parseColor("#262D40")
        }
        val textColor = when {
            active -> Color.parseColor("#FFFFFF")
            light -> Color.parseColor("#0F172A")
            else -> Color.parseColor("#E2E8F0")
        }
        val ripple = if (active || !light) Color.parseColor("#33FFFFFF") else Color.parseColor("#22000000")

        return TextView(this).apply {
            text = label
            setTextColor(textColor)
            textSize = if (compact) 12f else 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            val hPad = ((if (compact) 12 else 14) * d).toInt()
            setPadding(hPad, 0, hPad, 0)
            background = rippledCard(bgColor, strokeColor, 12f, ripple)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ((if (compact) 38 else 40) * d).toInt()
            ).apply {
                marginEnd = (5 * d).toInt()
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
    }

    private fun switchToQwerty() {
        langPickerPanel?.visibility = View.GONE
        if (isListening.get()) stopListening(commitPending = true)
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    private fun applyThemeAndScale() {
        val light = prefs.highContrastLight
        val bgColor = if (light) Color.parseColor("#EEF2F6") else Color.parseColor("#0B0F19")
        val cardColor = if (light) Color.parseColor("#FFFFFF") else Color.parseColor("#131722")
        val textColor = if (light) Color.parseColor("#0F172A") else Color.parseColor("#F8FAFC")
        val mutedText = if (light) Color.parseColor("#334155") else Color.parseColor("#CBD5E1")
        val strokeColor = if (light) Color.parseColor("#94A3B8") else Color.parseColor("#262D40")
        val rippleColor = if (light) Color.parseColor("#22000000") else Color.parseColor("#33FFFFFF")

        rootView?.setBackgroundColor(bgColor)
        statusText?.setTextColor(mutedText)
        partialText?.setTextColor(textColor)

        val tilePairs = listOf(
            Triple(undoButton, undoLabel, undoIcon),
            Triple(deleteButton, deleteLabel, deleteIcon),
            Triple(newlineButton, newlineLabel, newlineIcon),
            Triple(langMoreButton, langMoreLabel, langMoreIcon),
            Triple(qwertyButton, qwertyLabel, qwertyIcon)
        )
        for ((container, label, icon) in tilePairs) {
            container?.background = rippledCard(cardColor, strokeColor, 14f, rippleColor)
            label?.setTextColor(textColor)
            icon?.let { ImageViewCompat.setImageTintList(it, ColorStateList.valueOf(textColor)) }
        }

        openAppButton?.background = rippledCard(cardColor, strokeColor, 10f, rippleColor)
        openAppIcon?.let { ImageViewCompat.setImageTintList(it, ColorStateList.valueOf(textColor)) }

        val sendFg = Color.parseColor("#052E16")
        sendButton?.setBackgroundResource(R.drawable.bg_send_pill)
        sendLabel?.setTextColor(sendFg)
        sendIcon?.let { ImageViewCompat.setImageTintList(it, ColorStateList.valueOf(sendFg)) }

        val scale = prefs.buttonScalePercent / 100f
        val d = resources.displayMetrics.density
        micButton?.let { btn ->
            val lp = btn.layoutParams
            lp.height = (76f * scale * d).toInt()
            btn.layoutParams = lp
        }
        listOf(undoButton, deleteButton, newlineButton, sendButton).forEach { btn ->
            btn?.let {
                val lp: ViewGroup.LayoutParams = it.layoutParams
                lp.height = (48f * scale * d).toInt()
                it.layoutParams = lp
            }
        }
        styleMicButton(listening = isListening.get())
    }

    private fun styleMicButton(listening: Boolean) {
        micButton?.setBackgroundResource(
            if (listening) R.drawable.bg_mic_listening else R.drawable.bg_mic_idle
        )
    }

    private fun rippledCard(fill: Int, stroke: Int, radiusDp: Float, ripple: Int): RippleDrawable {
        val d = resources.displayMetrics.density
        val shape = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp * d
            setColor(fill)
            setStroke((1.25f * d).toInt(), stroke)
        }
        return RippleDrawable(ColorStateList.valueOf(ripple), shape, null)
    }

    private fun setStatus(text: String) {
        statusText?.text = text
    }

    private fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun launchActivity(cls: Class<*>) {
        val intent = Intent(this, cls).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!prefs.hapticsEnabled) return
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() == true) {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        }
    }

    private fun hapticTick() = vibrate(20L, 120)
    private fun hapticStart() = vibrate(35L, 200)
    private fun hapticStop() = vibrate(25L, 150)
}
