# Proguard rules for Hanky

-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.**
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
