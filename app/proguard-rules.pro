# Retrofit
-keepattributes Signature
-keepattributes Annotation
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * { @retrofit2.http.* <methods>; }

# Gson
-keep class com.clever.data.model.** { *; }
-keep class com.clever.api.AnthropicApiClient$* { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
