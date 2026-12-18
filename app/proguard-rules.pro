# R8 / ProGuard rules for iXZT Production Release

# Preserve Firebase Firestore / AI Logic / Auth data models
-keepclassmembers class com.example.model.** { *; }
-keep class com.example.model.** { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Preserve Google Play Services, Credential Manager & Biometric callbacks
-keep class com.google.firebase.** { *; }
-keep class androidx.biometric.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.errorprone.annotations.**

# Strip verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
