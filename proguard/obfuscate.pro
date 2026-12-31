# ProGuard configuration for obfuscating the Novoline client.
#
# Run build-obf.ps1 to supply the JDK and dependency jars.
# This file is -include'd from a generated config in out/production, so all
# paths here must be absolute (or pass through build-obf.ps1's path handling).
# build-obf.ps1 injects -injars/-outjars/-printmapping/... with absolute paths.

# What it does:
#   - renames classes/fields/methods under cc.novoline (the client's own code)
#   - Minecraft / Forge / libraries are only on the classpath, so they are not touched
#   - keeps everything reached through reflection:
#       * @EventTarget methods (EventManager scans them by annotation)
#       * @Property fields (the config serializer maps them by annotation value)
#       * Configurate @Setting fields and @ConfigSerializable types
#       * Gson @Expose fields
#   - removes line numbers/source file info (more work for reverse engineers)

# Input / output -------------------------------------------------------------
# -injars / -outjars / -printmapping are supplied by build-obf.ps1 as absolute
# paths (this config is -include'd from out/production, so relative paths here
# would resolve against the wrong directory).
# -injars  ../out/production/novoline
# -outjars ../out/production/novoline-obf

# Do not shrink / optimize. Shrinking can delete reflection-reachable code, and
# optimizing a game client is risky.
-dontshrink
# build-obf.ps1 runs ASM after ProGuard to rebuild stack map frames.
-dontoptimize

-dontnote
-dontwarn
# -printmapping ../out/production/novoline-obf.map

# Obfuscation dictionaries ----------------------------------------------------
# build-obf.ps1 supplies the dictionaries with absolute paths.
# -obfuscationdictionary         dictionary.txt
# -packageobfuscationdictionary  dictionary.txt
# -classobfuscationdictionary    dictionary.txt

# Entry point ----------------------------------------------------------------
-keep public class Start {
    public static void main(java.lang.String[]);
}

# Keep runtime annotations, annotation defaults, and generics (reflection reads them).
# AnnotationDefault is required for omitted values such as EventTarget.value() and
# Configurate Setting.comment().
-keepattributes RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations,AnnotationDefault,Signature,InnerClasses,EnclosingMethod,Deprecated,Exceptions

# @EventTarget methods are discovered with getDeclaredMethods() + isAnnotationPresent.
# Keep the annotated methods and their names for stable reflective dispatch metadata.
-keep @interface cc.novoline.events.EventTarget {
    *;
}
-keepclassmembers class * {
    @cc.novoline.events.EventTarget <methods>;
}

# @Property fields are discovered with getDeclaredFields() + getAnnotation(Property.class).
-keep @interface cc.novoline.modules.configurations.annotation.Property {
    *;
}
-keepclassmembers class * {
    @cc.novoline.modules.configurations.annotation.Property <fields>;
}

# Configurate scans these annotations at runtime and may instantiate mapped types.
-keep @interface cc.novoline.modules.configurations.annotation.DelsyConfig {
    *;
}
-keep @interface ninja.leaping.configurate.objectmapping.Setting {
    *;
}
-keep @interface ninja.leaping.configurate.objectmapping.serialize.ConfigSerializable {
    *;
}
-keepclassmembers class * {
    @ninja.leaping.configurate.objectmapping.Setting <fields>;
}
-keep @ninja.leaping.configurate.objectmapping.serialize.ConfigSerializable class * {
    *;
}

# Gson annotated fields
-keepclassmembers class * {
    @com.google.gson.annotations.Expose <fields>;
}
-keep class ninja.leaping.configurate.** { *; }

# Code that looks classes up by name
-keep class cc.novoline.utils.thealtening.service.FieldAdapter { *; }

# Preserve JNI entry points if an input class declares native methods.
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# Enum valueOf/values names are serialized in config texts
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Note: SourceFile/LineNumberTable are NOT listed in -keepattributes above, so
# they are stripped from the obfuscated output (no source/line hints left).






# Keep all non-client code un-obfuscated (Minecraft / Forge / ViaVersion / libraries).
# Only cc.novoline (our own client code) is renamed.
-keep class net.** { *; }
-keep class ninja.** { *; }
-keep class viaversion.** { *; }



