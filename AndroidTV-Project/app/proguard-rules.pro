-keep class com.sumanonline.sumanmovies.tv.data.models.** { *; }
-keep class com.sumanonline.sumanmovies.tv.data.remote.** { *; }
-keep class com.sumanonline.sumanmovies.tv.data.local.entities.** { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-dontwarn com.google.zxing.**
-dontwarn org.jellyfin.media3.**
