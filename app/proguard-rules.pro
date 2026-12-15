# BezelTV Helper R8 / ProGuard rules
# Preserve kotlinx.serialization metadata and IPC contract types.
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class dev.velkipo.bezeltv.helper.data.settings.** {
    *;
}
-keepclassmembers class dev.velkipo.bezeltv.helper.ipc.** {
    *;
}
