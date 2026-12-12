# Keep framework-instantiated components and Room's generated metadata stable under R8.
-keep public class * extends android.app.Application
-keep public class * extends android.app.Activity
-keep public class * extends android.service.notification.NotificationListenerService
-keep public class * extends android.accessibilityservice.AccessibilityService
-keep @androidx.room.Entity class * { *; }
-keepclassmembers class * { @androidx.room.* <fields>; }
-keep class **_Impl { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn androidx.profileinstaller.**
