#ifndef _GNU_SOURCE
#define _GNU_SOURCE
#endif

#include <jni.h>
#include <android/log.h>
#include <sched.h>
#include <cstdio>
#include <cstring>
#include <cstdint>
#include <ctime>
#include <string>

#include "tinyasr.h"

#define LOG_TAG "OffVoxJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

double monotonic_seconds() {
    struct timespec ts{};
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return static_cast<double>(ts.tv_sec) + static_cast<double>(ts.tv_nsec) * 1e-9;
}

int pin_to_big_cores() {
    int cap[CPU_SETSIZE]{};
    int n = 0;
    int max_cap = 0;
    int big = 0;

    for (; n < CPU_SETSIZE; ++n) {
        char path[64];
        std::snprintf(path, sizeof(path), "/sys/devices/system/cpu/cpu%d/cpu_capacity", n);
        FILE *f = std::fopen(path, "r");
        if (f == nullptr) break;
        if (std::fscanf(f, "%d", &cap[n]) != 1) cap[n] = 0;
        std::fclose(f);
        if (cap[n] > max_cap) max_cap = cap[n];
    }

    if (max_cap <= 0 || n <= 1) return 1;

    cpu_set_t set;
    CPU_ZERO(&set);
    for (int i = 0; i < n; ++i) {
        if (cap[i] * 10 >= max_cap * 9) {
            CPU_SET(i, &set);
            ++big;
        }
    }

    if (big > 0) {
        if (sched_setaffinity(0, sizeof(set), &set) != 0) {
            return 1;
        }
        return big > 4 ? 4 : big;
    }
    return 1;
}

std::string jstring_to_utf8(JNIEnv *env, jstring str) {
    if (str == nullptr) return {};
    const char *chars = env->GetStringUTFChars(str, nullptr);
    if (chars == nullptr) return {};
    std::string result(chars);
    env->ReleaseStringUTFChars(str, chars);
    return result;
}

void throw_illegal_state(JNIEnv *env, const char *msg) {
    jclass cls = env->FindClass("java/lang/IllegalStateException");
    if (cls != nullptr) {
        env->ThrowNew(cls, msg ? msg : "TinyASR error");
        env->DeleteLocalRef(cls);
    }
}

} // namespace

extern "C" {

JNIEXPORT jint JNICALL
Java_com_yaash_offvox_engine_TinyAsrNative_nativeVersion(JNIEnv *, jclass) {
    return static_cast<jint>(tinyasr_version());
}

JNIEXPORT jlong JNICALL
Java_com_yaash_offvox_engine_TinyAsrNative_nativeLoadModel(
        JNIEnv *env, jclass, jstring asrPath, jstring vadPath, jstring paraPath, jboolean pinBigCores) {
    std::string asr = jstring_to_utf8(env, asrPath);
    std::string vad = jstring_to_utf8(env, vadPath);
    if (asr.empty() || vad.empty()) {
        throw_illegal_state(env, "ASR or VAD model path is empty");
        return 0;
    }

    char err[512]{};
    tinyasr_models *models = tinyasr_load_file(asr.c_str(), vad.c_str(), err, sizeof(err));
    if (models == nullptr) {
        LOGE("tinyasr_load_file failed: %s", err);
        throw_illegal_state(env, err[0] ? err : "Failed to load TinyASR model");
        return 0;
    }

    if (paraPath != nullptr) {
        std::string para = jstring_to_utf8(env, paraPath);
        if (!para.empty()) {
            char paraErr[512]{};
            if (tinyasr_set_para_file(models, para.c_str(), paraErr, sizeof(paraErr)) != 1) {
                LOGE("tinyasr_set_para_file warning: %s", paraErr);
            } else {
                LOGI("Loaded paragraph model: %s", para.c_str());
            }
        }
    }

    if (pinBigCores) {
        int threads = pin_to_big_cores();
        tinyasr_set_threads(models, static_cast<uint32_t>(threads));
        LOGI("Configured TinyASR threads=%d (chunk_ms=%u)", threads, tinyasr_chunk_ms(models));
    }

    return reinterpret_cast<jlong>(models);
}

JNIEXPORT void JNICALL
Java_com_yaash_offvox_engine_TinyAsrNative_nativeFreeModel(JNIEnv *, jclass, jlong handle) {
    auto *models = reinterpret_cast<tinyasr_models *>(handle);
    if (models != nullptr) {
        tinyasr_free(models);
    }
}

JNIEXPORT jint JNICALL
Java_com_yaash_offvox_engine_TinyAsrNative_nativeChunkMs(JNIEnv *, jclass, jlong handle) {
    auto *models = reinterpret_cast<const tinyasr_models *>(handle);
    return static_cast<jint>(tinyasr_chunk_ms(models));
}

JNIEXPORT jobjectArray JNICALL
Java_com_yaash_offvox_engine_TinyAsrNative_nativeGetLanguages(JNIEnv *env, jclass, jlong handle) {
    auto *models = reinterpret_cast<const tinyasr_models *>(handle);
    uint32_t count = tinyasr_lang_count(models);
    jclass strClass = env->FindClass("java/lang/String");
    jobjectArray arr = env->NewObjectArray(static_cast<jsize>(count), strClass, nullptr);
    for (uint32_t i = 0; i < count; ++i) {
        const char *lang = tinyasr_lang(models, i);
        jstring jlang = env->NewStringUTF(lang ? lang : "");
        env->SetObjectArrayElement(arr, static_cast<jsize>(i), jlang);
        env->DeleteLocalRef(jlang);
    }
    env->DeleteLocalRef(strClass);
    return arr;
}

JNIEXPORT jboolean JNICALL
Java_com_yaash_offvox_engine_TinyAsrNative_nativeSetParaFile(
        JNIEnv *env, jclass, jlong handle, jstring paraPath) {
    auto *models = reinterpret_cast<tinyasr_models *>(handle);
    if (models == nullptr) return JNI_FALSE;
    if (paraPath == nullptr) {
        tinyasr_set_para(models, nullptr, 0, nullptr, 0);
        return JNI_TRUE;
    }
    std::string para = jstring_to_utf8(env, paraPath);
    char err[512]{};
    int ok = tinyasr_set_para_file(models, para.c_str(), err, sizeof(err));
    if (ok != 1) {
        LOGE("tinyasr_set_para_file failed: %s", err);
    }
    return ok == 1 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jlong JNICALL
Java_com_yaash_offvox_engine_TinyAsrNative_nativeSessionNew(
        JNIEnv *env, jclass, jlong modelHandle, jstring lang, jint beam, jboolean lowCpu) {
    auto *models = reinterpret_cast<const tinyasr_models *>(modelHandle);
    if (models == nullptr) {
        throw_illegal_state(env, "Model not loaded");
        return 0;
    }
    std::string langStr = jstring_to_utf8(env, lang);
    char err[512]{};
    tinyasr_session *session = tinyasr_session_new(
            models,
            langStr.c_str(),
            monotonic_seconds,
            static_cast<uint32_t>(beam < 0 ? 0 : beam),
            lowCpu ? 1 : 0,
            err,
            sizeof(err)
    );
    if (session == nullptr) {
        LOGE("tinyasr_session_new failed: %s", err);
        throw_illegal_state(env, err[0] ? err : "Failed to create TinyASR session");
        return 0;
    }
    return reinterpret_cast<jlong>(session);
}

JNIEXPORT jstring JNICALL
Java_com_yaash_offvox_engine_TinyAsrNative_nativeSessionPush(
        JNIEnv *env, jclass, jlong sessionHandle, jfloatArray pcm, jint length) {
    auto *session = reinterpret_cast<tinyasr_session *>(sessionHandle);
    if (session == nullptr || pcm == nullptr || length <= 0) {
        return env->NewStringUTF("[]");
    }
    jfloat *buf = env->GetFloatArrayElements(pcm, nullptr);
    if (buf == nullptr) {
        return env->NewStringUTF("[]");
    }
    const char *json = tinyasr_session_push(session, buf, static_cast<size_t>(length));
    env->ReleaseFloatArrayElements(pcm, buf, JNI_ABORT);
    return env->NewStringUTF(json ? json : "[]");
}

JNIEXPORT jstring JNICALL
Java_com_yaash_offvox_engine_TinyAsrNative_nativeSessionFinish(
        JNIEnv *env, jclass, jlong sessionHandle) {
    auto *session = reinterpret_cast<tinyasr_session *>(sessionHandle);
    if (session == nullptr) {
        return env->NewStringUTF("[]");
    }
    const char *json = tinyasr_session_finish(session);
    return env->NewStringUTF(json ? json : "[]");
}

JNIEXPORT jstring JNICALL
Java_com_yaash_offvox_engine_TinyAsrNative_nativeSessionLang(
        JNIEnv *env, jclass, jlong sessionHandle) {
    auto *session = reinterpret_cast<const tinyasr_session *>(sessionHandle);
    if (session == nullptr) return env->NewStringUTF("");
    const char *lang = tinyasr_session_lang(session);
    return env->NewStringUTF(lang ? lang : "");
}

JNIEXPORT void JNICALL
Java_com_yaash_offvox_engine_TinyAsrNative_nativeSessionSetContext(
        JNIEnv *env, jclass, jlong sessionHandle,
        jstring title, jstring description, jstring caption, jfloat score) {
    auto *session = reinterpret_cast<tinyasr_session *>(sessionHandle);
    if (session == nullptr) return;
    std::string t = jstring_to_utf8(env, title);
    std::string d = jstring_to_utf8(env, description);
    std::string c = jstring_to_utf8(env, caption);
    tinyasr_session_set_context(
            session,
            t.empty() ? nullptr : t.c_str(),
            d.empty() ? nullptr : d.c_str(),
            c.empty() ? nullptr : c.c_str(),
            score
    );
}

JNIEXPORT void JNICALL
Java_com_yaash_offvox_engine_TinyAsrNative_nativeSessionFree(JNIEnv *, jclass, jlong sessionHandle) {
    auto *session = reinterpret_cast<tinyasr_session *>(sessionHandle);
    if (session != nullptr) {
        tinyasr_session_free(session);
    }
}

} // extern "C"
