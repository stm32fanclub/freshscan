# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Keep rules for MediaPipe and Protobuf classes
-keep class com.google.mediapipe.** { *; }
-keep class com.google.protobuf.** { *; }

# Additional MediaPipe proto classes that R8 reports as missing
-dontwarn com.google.mediapipe.proto.CalculatorProfileProto$CalculatorProfile
-dontwarn com.google.mediapipe.proto.GraphTemplateProto$CalculatorGraphTemplate

# Keep rules for missing protobuf internal classes
-keep class com.google.protobuf.Internal$ProtoMethodMayReturnNull { *; }
-keep class com.google.protobuf.Internal$ProtoNonnullApi { *; }
-keep class com.google.protobuf.ProtoField { *; }
-keep class com.google.protobuf.ProtoPresenceBits { *; }
-keep class com.google.protobuf.ProtoPresenceCheckedField { *; }

# Keep rules for javax.lang.model classes (annotation processing related)
# These are R8 generated rules to suppress warnings for missing annotation processing classes
-dontwarn com.google.protobuf.Internal$ProtoMethodMayReturnNull
-dontwarn com.google.protobuf.Internal$ProtoNonnullApi
-dontwarn com.google.protobuf.ProtoField
-dontwarn com.google.protobuf.ProtoPresenceBits
-dontwarn com.google.protobuf.ProtoPresenceCheckedField
-dontwarn javax.lang.model.SourceVersion
-dontwarn javax.lang.model.element.Element
-dontwarn javax.lang.model.element.ElementKind
-dontwarn javax.lang.model.element.Modifier
-dontwarn javax.lang.model.type.TypeMirror
-dontwarn javax.lang.model.type.TypeVisitor
-dontwarn javax.lang.model.util.SimpleTypeVisitor8

# Keep rules for AutoValue and annotation processors
-dontwarn autovalue.shaded.**
-keep class autovalue.shaded.** { *; }
-dontwarn com.google.auto.value.**
-keep class com.google.auto.value.** { *; }

# Keep rules for Hilt
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.** { *; }
-keepclasseswithmembers class * {
    @dagger.hilt.* <methods>;
}

# Keep rules for AndroidX Startup
-keep class androidx.startup.** { *; }
-keep class * extends androidx.startup.Initializer
-keep class * implements androidx.startup.Initializer

# Keep rules for WorkManager
-keep class androidx.work.** { *; }
-keep class androidx.work.impl.** { *; }
-keep class androidx.work.impl.background.systemalarm.** { *; }
-keep class androidx.work.impl.background.systemjob.** { *; }
-keep class androidx.work.impl.foreground.** { *; }
-keep class androidx.work.impl.utils.futures.** { *; }
-keep class androidx.work.impl.workers.** { *; }
-keep class androidx.work.multiprocess.** { *; }

# Keep WorkManager database related classes
-keep class androidx.work.impl.model.** { *; }
-keep class androidx.work.Data { *; }
-keep class androidx.work.WorkRequest { *; }
-keep class androidx.work.Worker { *; }
-keep class androidx.work.ListenableWorker { *; }
-keep class androidx.work.OneTimeWorkRequest { *; }
-keep class androidx.work.PeriodicWorkRequest { *; }

# Keep WorkManager Initializer
-keep class androidx.work.WorkManagerInitializer { *; }

# Keep Room database classes (used by WorkManager)
-keep class androidx.room.** { *; }
-keep class androidx.sqlite.** { *; }
-dontwarn androidx.room.paging.**

# Keep all AndroidX lifecycle components
-keep class androidx.lifecycle.** { *; }

# Keep reflection-based initialization classes
-keep class * extends androidx.startup.Initializer {
    <init>();
}

# Keep ContentProvider classes
-keep class * extends android.content.ContentProvider { *; }

# Additional stability rules for initial release
# Keep all Fragment classes to prevent navigation issues
-keep class * extends androidx.fragment.app.Fragment { *; }

# Keep all ViewModel classes
-keep class * extends androidx.lifecycle.ViewModel { *; }

# Keep all Application classes
-keep class * extends android.app.Application { *; }

# Keep all Service classes
-keep class * extends android.app.Service { *; }

# Keep BroadcastReceiver classes
-keep class * extends android.content.BroadcastReceiver { *; }

# Keep all classes with @Keep annotation
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Keep serialization/deserialization related classes
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    !static !transient <fields>;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Keep rules for CameraX
-keep class androidx.camera.** { *; }

# Keep rules for TensorFlow Lite
-keep class org.tensorflow.lite.** { *; }
-keep class org.tensorflow.lite.gpu.** { *; }

# Keep rules for Firebase
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Keep rules for Gson
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
-keep class com.google.gson.** { *; }
-keep class * extends com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# Keep rules for Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.anupdas.freshscan.**$$serializer { *; }
-keepclassmembers class com.anupdas.freshscan.** {
    *** Companion;
}
-keepclasseswithmembers class com.anupdas.freshscan.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep rules for your app's models and data classes
-keep class com.anupdas.freshscan.** { *; }

# Additional rules for reflection-based libraries
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleTypeAnnotations
-keepattributes AnnotationDefault

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep enum classes
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Parcelable implementations
-keep class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Conservative R8 optimizations for stability (prioritizing reliability over size)
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*
-optimizationpasses 1

# Remove unnecessary classes and methods more aggressively
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}

# Remove unused resources more aggressively
-dontwarn org.xmlpull.v1.**
-dontwarn org.kxml2.io.**
-dontwarn org.slf4j.**

# Optimize string concatenation
-optimizations !code/simplification/string

# Remove debug information in release builds
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Additional aggressive size optimizations
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Conservative optimization - only remove basic logging (safer for initial release)
# Removed aggressive StringBuilder and assertion optimizations for stability

# Optimize string constants
-optimizations !code/simplification/string

# Additional unused library warnings to suppress
-dontwarn javax.annotation.**
-dontwarn org.checkerframework.**
-dontwarn com.google.errorprone.annotations.**