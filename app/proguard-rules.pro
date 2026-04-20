# This is a configuration file for ProGuard.
# http://proguard.sourceforge.net/index.html#manual/usage.html

-keep class com.escom.party.model.** { *; }
-keep class com.escom.party.network.** { *; }
-keep class com.escom.party.minigames.** { *; }

# Keep Kotlin metadata
-keep class kotlin.Metadata { *; }

# Preserve line numbers for debugging
-keepattributes SourceFile,LineNumberTable
