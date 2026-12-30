package com.yaash.offvox.engine

/**
 * Thread-confined TinyASR implementation of [SpeechEngine].
 * Callers should invoke session operations from a single dedicated worker thread.
 */
class TinyAsrEngine : SpeechEngine {
    @Volatile
    private var modelHandle: Long = 0L

    @Volatile
    private var sessionHandle: Long = 0L

    @Volatile
    override var loadedPackPath: String? = null
        private set

    @Volatile
    override var supportedLanguages: List<String> = emptyList()
        private set

    override val isModelLoaded: Boolean
        get() = modelHandle != 0L

    override fun loadModel(
        asrPath: String,
        vadPath: String,
        paraPath: String?,
        pinBigCores: Boolean
    ) {
        check(TinyAsrNative.isAvailable) {
            "TinyASR native library unavailable: ${TinyAsrNative.getLoadError() ?: "unknown error"}"
        }
        release()
        val handle = TinyAsrNative.nativeLoadModel(asrPath, vadPath, paraPath, pinBigCores)
        check(handle != 0L) { "Failed to load TinyASR model from $asrPath" }
        modelHandle = handle
        loadedPackPath = asrPath
        supportedLanguages = TinyAsrNative.nativeGetLanguages(handle).toList()
    }

    override fun setParagraphModel(paraPath: String?): Boolean {
        val handle = modelHandle
        if (handle == 0L) return false
        return TinyAsrNative.nativeSetParaFile(handle, paraPath)
    }

    override fun startSession(language: String, beamWidth: Int, lowCpu: Boolean) {
        val handle = modelHandle
        check(handle != 0L) { "No TinyASR model loaded" }
        cancelSession()
        val session = TinyAsrNative.nativeSessionNew(handle, language, beamWidth, lowCpu)
        check(session != 0L) { "Failed to start TinyASR session for '$language'" }
        sessionHandle = session
    }

    override fun pushAudio(samples: FloatArray, count: Int): List<SpeechEvent> {
        val session = sessionHandle
        if (session == 0L || count <= 0) return emptyList()
        val json = TinyAsrNative.nativeSessionPush(session, samples, count)
        return TinyAsrEventParser.parse(json)
    }

    override fun finishSession(): List<SpeechEvent> {
        val session = sessionHandle
        if (session == 0L) return emptyList()
        val json = TinyAsrNative.nativeSessionFinish(session)
        TinyAsrNative.nativeSessionFree(session)
        sessionHandle = 0L
        return TinyAsrEventParser.parse(json)
    }

    override fun cancelSession() {
        val session = sessionHandle
        if (session != 0L) {
            TinyAsrNative.nativeSessionFree(session)
            sessionHandle = 0L
        }
    }

    override fun release() {
        cancelSession()
        val handle = modelHandle
        if (handle != 0L) {
            TinyAsrNative.nativeFreeModel(handle)
            modelHandle = 0L
        }
        loadedPackPath = null
        supportedLanguages = emptyList()
    }
}
