# Widgets, activities, receivers are kept via the manifest. androidx.startup keeps its initializers.
-dontwarn org.jetbrains.annotations.**
# Ktor and OkHttp mention optional classes that aren't on Android.
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**
