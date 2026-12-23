-keep class moe.shizuku.** { *; }
-keep class rikka.shizuku.** { *; }
-keep class com.shark.kty.MainActivity { *; }
-dontwarn moe.shizuku.**
-dontwarn rikka.shizuku.**
-keep class roro.stellar.** { *; }
-keep class com.stellar.** { *; }
-dontwarn roro.stellar.**
-dontwarn com.stellar.**

# Shizuku service/API used by shell.shizuku.
-keep class moe.shizuku.server.** { *; }
-keep class moe.shizuku.api.** { *; }
-keep class rikka.hidden.** { *; }

# Backend adapters are instantiated by class name from backend.json.
-keep class com.shark.kty.backend.adapter.** { *; }
-keepclassmembers class com.shark.kty.backend.adapter.** {
    <init>(...);
}
