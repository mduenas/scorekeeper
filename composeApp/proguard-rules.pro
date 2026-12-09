# Preserve stack trace line numbers and source file names for crash reporting
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# kotlinx.serialization (used by app models and GitLive Firebase SDK)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.markduenas.scorekeeper.**$$serializer { *; }
-keepclassmembers class com.markduenas.scorekeeper.** {
    *** Companion;
}
-keepclasseswithmembers class com.markduenas.scorekeeper.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Voyager Screen implementations (serialized via java.io.Serializable in Android state saving)
-keepclassmembers class * implements cafe.adriel.voyager.core.screen.Screen {
    private static final long serialVersionUID;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
