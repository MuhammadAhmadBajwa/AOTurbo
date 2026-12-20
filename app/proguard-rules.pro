# Keep libadb / conscrypt / bouncycastle classes intact for reflection & JNI
-keep class io.github.muntashirakon.adb.** { *; }
-keep class org.conscrypt.** { *; }
-keep class org.bouncycastle.** { *; }

-dontwarn io.github.muntashirakon.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn sun.**
-dontwarn javax.naming.**
-dontwarn javax.management.**
