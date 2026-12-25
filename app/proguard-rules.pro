# Keep kotlinx.serialization classes and generated serializers
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.notas.wlk.data.** { *; }
-keep,includedescriptorclasses class com.notas.wlk.data.**$$serializer { *; }
-keepclassmembers class com.notas.wlk.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.notas.wlk.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers enum com.notas.wlk.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    *** Companion;
}

# Google Sign-In & Play Services Auth
-keep class com.google.android.gms.auth.** { *; }
-keep class com.google.android.gms.common.** { *; }
-dontwarn com.google.android.gms.**
