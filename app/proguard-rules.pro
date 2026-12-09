# Strip debug and verbose Android logs in release builds (Constitution §7)
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}

# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.crossdrivemissions.crossdrive.**$$serializer { *; }
-keepclassmembers class com.crossdrivemissions.crossdrive.** {
    *** Companion;
}
-keepclasseswithmembers class com.crossdrivemissions.crossdrive.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Credential Manager (Sign in with Google) loads its Play services provider by reflection.
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** {
  *;
}
