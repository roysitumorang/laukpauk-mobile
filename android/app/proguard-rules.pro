# Rules for R8 (release builds); the libraries bring their own.
# The JSON models and their generated Moshi adapters, which Moshi finds by name.
-keep class id.laukpauk.data.model.** { *; }
-keepclassmembers class * { @com.squareup.moshi.Json <fields>; }
