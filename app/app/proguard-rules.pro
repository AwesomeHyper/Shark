-keep class moe.shizuku.** { *; }
-keep class rikka.shizuku.** { *; }
-keep class com.shark.kty.MainActivity { *; }
-dontwarn moe.shizuku.**
-dontwarn rikka.shizuku.**
-keep class roro.stellar.** { *; }
-keep class com.stellar.** { *; }
-dontwarn roro.stellar.**
-dontwarn com.stellar.**

# Embedded shell server, loaded by class name through app_process.
-keep class com.shark.kty.shell.** { *; }
-keep class moe.shizuku.server.** { *; }
-keep class moe.shizuku.api.** { *; }
-keep class rikka.hidden.** { *; }

# JNI (adb pairing) resolves native methods by class/method name.
-keep class roro.stellar.manager.adb.** { *; }
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**
