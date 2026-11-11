# Reglas ProGuard para kotlinx.serialization y Ktor / Supabase
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.planpareja.app.**$$serializer { *; }
-keepclassmembers class com.planpareja.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.planpareja.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

