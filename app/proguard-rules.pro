-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

-keep class page.touched.shell.NativeBridge { *; }
-keepclassmembers class page.touched.shell.NativeBridge {
    @android.webkit.JavascriptInterface <methods>;
}

-keep class androidx.credentials.playservices.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
