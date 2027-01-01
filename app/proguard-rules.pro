# =============================================================================
# Reglas ProGuard / R8 para PlanPareja Release
# =============================================================================

# Kotlinx Serialization + DTOs de Supabase
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.planpareja.app.data.remote.dto.** { *; }
-keep,includedescriptorclasses class com.planpareja.app.**$$serializer { *; }
-keepclassmembers class com.planpareja.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.planpareja.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Supabase-kt & Ktor
-keep class io.github.jan.supabase.** { *; }
-dontwarn io.github.jan.supabase.**
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn kotlinx.atomicfu.**

# Koin DI & ViewModels
-keep class org.koin.** { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# Google Credential Manager & Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**

# Jetpack Glance Widget & Firebase Messaging
-keep class com.planpareja.app.ui.widget.DibujosWidgetReceiver { *; }
-keep class com.planpareja.app.data.notification.PlanParejaFirebaseMessagingService { *; }
-keep class androidx.glance.** { *; }

# WorkManager & Room (requerido por Jetpack Glance en release)
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class androidx.work.** { *; }
-dontwarn androidx.room.paging.**

# Eliminar logs informativos/debug en release
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}
