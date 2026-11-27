# conscrypt-android references pre-KitKat platform classes that don't exist at minSdk 30.
-dontwarn com.android.org.conscrypt.SSLParametersImpl
-dontwarn org.apache.harmony.xnet.provider.jsse.SSLParametersImpl
-keep class org.conscrypt.** { *; }
-keep class io.github.muntashirakon.** { *; }
