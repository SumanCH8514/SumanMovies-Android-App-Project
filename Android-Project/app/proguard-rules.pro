-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @androidx.room.* *;
}
-keep class com.sumanonline.sumanmovies.data.local.** { *; }
-keep class com.sumanonline.sumanmovies.data.models.** { *; }
-keep class com.sumanonline.sumanmovies.data.remote.** { *; }
-keep class com.sumanonline.sumanmovies.cast.CastOptionsProvider { *; }
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn javax.annotation.**
