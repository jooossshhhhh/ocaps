# Ocaps R8 / ProGuard rules

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve Kotlin coroutines & metadata
-dontwarn kotlinx.coroutines.**
-dontwarn android.os.SystemProperties

# Preserve Hilt / Dagger entrypoints and services
-keep class * extends android.app.Service { *; }
-keep class * extends android.app.job.JobService { *; }
-keep class * extends android.accessibilityservice.AccessibilityService { *; }
-keep class * extends android.service.notification.NotificationListenerService { *; }
-keep class * extends android.content.BroadcastReceiver { *; }

# Preserve enum values/valueOf methods
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

