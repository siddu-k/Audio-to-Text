# Keep JNI bridge methods called from native Rust TinyASR library
-keep class com.animide.audiototext.asr.TinyAsrNative { *; }
-keep interface com.animide.audiototext.asr.TinyAsrProgressListener { *; }
-keep class com.animide.audiototext.asr.TinyAsrNative$* { *; }

# Keep RoomDatabase & WorkManager (pulled in by play-services-ads; R8 full mode strips WorkDatabase_Impl)
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class androidx.work.impl.WorkDatabase { *; }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class androidx.work.** { *; }
-keep class androidx.startup.** { *; }

# Keep Media3, AdMob, UMP & Firebase runtime reflection classes
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.android.ump.** { *; }
-keep class com.google.firebase.** { *; }
-keep class androidx.media3.** { *; }
