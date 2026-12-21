# Keep line numbers readable in release crash stack traces.
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# Generic signatures and annotations required by Retrofit and kotlinx.serialization.
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault

# Retrofit service interface.
-keep interface io.github.ambatucodedev.betah.core.data.weather.OpenMeteoApi { *; }

# Keep kotlinx.serialization companions, serializers, and generated $$serializer classes
# (Navigation Compose routes, SavedStateHandle JSON, Open-Meteo, bundle.json, and ML metadata).
-keep,includedescriptorclasses class io.github.ambatucodedev.betah.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class io.github.ambatucodedev.betah.** {
    static *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class io.github.ambatucodedev.betah.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
