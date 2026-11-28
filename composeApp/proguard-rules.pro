# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.aimfirststudios.walkrpg.**$$serializer { *; }
-keepclassmembers class com.aimfirststudios.walkrpg.** {
    *** Companion;
}
-keepclasseswithmembers class com.aimfirststudios.walkrpg.** {
    kotlinx.serialization.KSerializer serializer(...);
}
