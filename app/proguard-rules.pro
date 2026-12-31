# Keep JNI bridge methods called from native Rust TinyASR library
-keep class com.animide.audiototext.asr.TinyAsrNative { *; }
-keep interface com.animide.audiototext.asr.TinyAsrProgressListener { *; }
-keep class com.animide.audiototext.asr.TinyAsrNative$* { *; }

# Keep Media3 & AdMob runtime reflection classes
-keep class com.google.android.gms.ads.** { *; }
