# Regras ProGuard/R8 específicas do MeuPonto.
#
# Objetivo:
# - permitir minify/shrink em release;
# - preservar pontos usados por reflection/serialização;
# - manter stack traces úteis no Crashlytics;
# - evitar warnings ruidosos de bibliotecas Google/OkHttp/Retrofit.

# Stack traces úteis no Crashlytics.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin metadata/anotações usadas por reflection, Hilt, Room, Retrofit e serialização.
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault,Signature,InnerClasses,EnclosingMethod
-keep class kotlin.Metadata { *; }

# Hilt / Dagger.
# O plugin do Hilt já adiciona a maior parte das regras, mas estas reduzem risco em Workers e entry points.
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends androidx.hilt.work.HiltWorker { *; }
-keep class * extends androidx.work.ListenableWorker { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }

# Room.
# O plugin/Room já gera regras, mas preservamos Database/DAO/Entities do domínio do app.
-keep class br.com.tlmacedo.meuponto.data.local.database.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**

# Retrofit/Gson DTOs.
# DTOs usam @SerializedName e Gson, então manter nomes/fields evita quebra em JSON de chamados/feriados.
-keep class br.com.tlmacedo.meuponto.data.remote.dto.** { *; }
-keepclassmembers class br.com.tlmacedo.meuponto.data.remote.dto.** { *; }
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# Kotlinx Serialization usado por widgets/modelos serializáveis.
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}

# Firebase / Crashlytics / Analytics.
# Bibliotecas Firebase já trazem regras, mas mantemos a árvore de logging do app.
-keep class br.com.tlmacedo.meuponto.util.logging.** { *; }
-dontwarn com.google.firebase.**

# Google APIs / Drive / Auth.
-keep class com.google.api.services.drive.** { *; }
-keep class com.google.api.client.** { *; }
-keep class com.google.android.gms.auth.** { *; }
-dontwarn com.google.api.client.**
-dontwarn com.google.api.services.drive.**
-dontwarn org.apache.http.**

# ML Kit / Document Scanner / CameraX / Maps.
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**
-dontwarn androidx.camera.**
-dontwarn com.google.maps.**

# OkHttp/Retrofit.
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keep interface retrofit2.** { *; }
-keepattributes Exceptions

# Modelos principais do app que podem aparecer em Gson/DataStore/auditoria.
-keep class br.com.tlmacedo.meuponto.domain.model.** { *; }
-keep class br.com.tlmacedo.meuponto.data.local.database.entity.** { *; }

# Enums: preserva valueOf/values, útil em Room/Gson/serialização.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
