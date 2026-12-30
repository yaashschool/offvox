# Keep JNI bridge methods called from/to native code
-keep class com.yaash.offvox.engine.TinyAsrNative { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
