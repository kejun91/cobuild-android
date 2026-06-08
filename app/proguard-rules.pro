# Default ProGuard rules
-keep class kotlinx.serialization.** { *; }
-keepclasseswithmembers class * { @kotlinx.serialization.Serializable <fields>; }
