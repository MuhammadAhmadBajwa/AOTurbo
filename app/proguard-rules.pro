# Keep libadb / conscrypt / bouncycastle classes intact for reflection & JNI
-keep class io.github.muntashirakon.adb.** { *; }
-keep class org.conscrypt.** { *; }
-keep class org.bouncycastle.** { *; }

# Strip debug/verbose logging in release builds so third-party internals never leak to logcat
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

-dontwarn io.github.muntashirakon.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn sun.**
-dontwarn javax.naming.**
-dontwarn javax.management.**
