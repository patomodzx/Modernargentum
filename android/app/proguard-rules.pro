# ─────────────────────────────────────────────────────────────
#  ARGENTUM · R8 — ofuscación del código propio
#  © PatoModzX · Team ModzX — Todos los derechos reservados.
#  Las librerías de terceros usan reflexión/JNI: se conservan enteras.
# ─────────────────────────────────────────────────────────────
-optimizationpasses 5
-allowaccessmodification
-overloadaggressively

# Terceros (ADB inalámbrico, TLS, Shizuku)
-keep class io.github.muntashirakon.** { *; }
-keep class org.conscrypt.** { *; }
-keep class android.sun.** { *; }
-keep class sun.security.** { *; }
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-keep class aidl.** { *; }
-keepclasseswithmembernames class * { native <methods>; }
-dontwarn io.github.muntashirakon.**
-dontwarn org.conscrypt.**
-dontwarn sun.security.**
-dontwarn android.sun.**
-dontwarn javax.**
-dontwarn java.lang.**
-dontwarn android.os.**
-dontwarn android.app.**
-dontwarn rikka.**
-dontwarn moe.shizuku.**

# Receptor invocado por el sistema desde la notificación de emparejamiento
-keep class com.argentum.tuner.PairingReceiver { *; }
