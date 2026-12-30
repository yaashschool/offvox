package com.yaash.offvox.engine

/**
 * Decoupled speech recognition contract so additional engines or platform
 * backends can be plugged in without modifying the IME layer.
 */
interface SpeechEngine {
    val isModelLoaded: Boolean
    val loadedPackPath: String?
    val supportedLanguages: List<String>

    fun loadModel(
        asrPath: String,
        vadPath: String,
        paraPath: String? = null,
        pinBigCores: Boolean = true
    )

    fun setParagraphModel(paraPath: String?): Boolean

    fun startSession(language: String, beamWidth: Int = 4, lowCpu: Boolean = false)

    fun pushAudio(samples: FloatArray, count: Int): List<SpeechEvent>

    fun finishSession(): List<SpeechEvent>

    fun cancelSession()

    fun release()
}

sealed interface SpeechEvent {
    data class Commit(val text: String, val words: List<TimedWord>) : SpeechEvent
    data class Replace(val text: String, val words: List<TimedWord>) : SpeechEvent
    data class Partial(val text: String) : SpeechEvent
    data class EndOfUtterance(val atSeconds: Double, val probability: Double) : SpeechEvent
}

data class TimedWord(
    val text: String,
    val start: Double,
    val end: Double,
    val join: Boolean = false
)
