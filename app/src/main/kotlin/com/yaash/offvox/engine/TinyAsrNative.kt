package com.yaash.offvox.engine

/**
 * JNI declarations backed by `native/jni/offvox_jni.cpp` and `libtinyasr.a`.
 */
object TinyAsrNative {
    @Volatile
    private var loadError: Throwable? = null

    val isAvailable: Boolean by lazy {
        try {
            System.loadLibrary("offvox_jni")
            true
        } catch (t: Throwable) {
            loadError = t
            false
        }
    }

    fun getLoadError(): String? = loadError?.message

    @JvmStatic
    external fun nativeVersion(): Int

    @JvmStatic
    external fun nativeLoadModel(
        asrPath: String,
        vadPath: String,
        paraPath: String?,
        pinBigCores: Boolean
    ): Long

    @JvmStatic
    external fun nativeFreeModel(handle: Long)

    @JvmStatic
    external fun nativeChunkMs(handle: Long): Int

    @JvmStatic
    external fun nativeGetLanguages(handle: Long): Array<String>

    @JvmStatic
    external fun nativeSetParaFile(handle: Long, paraPath: String?): Boolean

    @JvmStatic
    external fun nativeSessionNew(
        modelHandle: Long,
        lang: String,
        beam: Int,
        lowCpu: Boolean
    ): Long

    @JvmStatic
    external fun nativeSessionPush(
        sessionHandle: Long,
        pcm: FloatArray,
        length: Int
    ): String

    @JvmStatic
    external fun nativeSessionFinish(sessionHandle: Long): String

    @JvmStatic
    external fun nativeSessionLang(sessionHandle: Long): String

    @JvmStatic
    external fun nativeSessionSetContext(
        sessionHandle: Long,
        title: String?,
        description: String?,
        caption: String?,
        score: Float
    )

    @JvmStatic
    external fun nativeSessionFree(sessionHandle: Long)
}
