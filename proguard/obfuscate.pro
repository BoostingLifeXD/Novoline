# ProGuard configuration for obfuscating the Novoline client.
#
# Run from the project root (E:\SRC\novoline-eclipse-ready):
#   java -cp proguard-base-6.2.2.jar proguard.ProGuard @proguard/obfuscate.pro
#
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
-injars  E:\SRC\novoline-eclipse-ready\out\production\novoline
-libraryjars E:\SRC\novoline-eclipse-ready\libs\annotations-18.0.0.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\api-4.0.1.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\authlib-1.5.21.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\bungeecord_chat-1.16_R0.4.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\checker-3.1.0.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\codecjorbis-20101023.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\codecwav-20101023.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\commons-codec-1.9.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\commons-compress-1.8.1.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\commons-io-2.4.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\commons-lang3-3.3.2.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\commons-logging-1.1.3.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\config-1.3.1.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\fastutil-8.3.0.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\gson-2.8.6.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\gson-2.8.9.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\guava-17.0.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\httpclient-4.3.3.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\httpcore-4.3.2.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\icu4j-core-mojang-51.2.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\Intent-HWID-API-v1.1.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\jinput-2.0.5.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\jinput-platform-2.0.5-natives-windows.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\jna-3.4.0.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\jopt-simple-4.6.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\json-20190722.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\jutils-1.0.0.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\kotlin-reflect-1.4.0.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\kotlin-stdlib-1.4.0.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\kotlin-stdlib-jdk7-1.4.0.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\kotlin-stdlib-jdk8-1.4.0.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\libraryjavasound-20101123.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\librarylwjglopenal-20100824.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\log4j-api-2.0-beta9.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\log4j-core-2.0-beta9.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\lwjgl_util-2.9.4-nightly-20150209.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\lwjgl-2.9.4-nightly-20150209.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\lwjgl-platform-2.9.4-nightly-20150209-natives-windows.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\netty-all-4.0.23.Final.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\opennbt-1.2_SNAPSHOT.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\oshi-core-1.1.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\platform-3.4.0.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\realms-1.7.39.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\slf4j-api-1.7.25.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\slf4j-simple-1.8.0.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\snakeyaml-1.18.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\soundsystem-20120107.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\twitch-6.5.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\twitch-external-platform-4.5-natives-windows-64.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\twitch-platform-6.5-natives-windows-64.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\vecmath-1.5.3.jar
-libraryjars E:\SRC\novoline-eclipse-ready\libs\websockets-1.4.1.jar
-outjars E:\SRC\novoline-eclipse-ready\out\production\novoline-obf

# Do not shrink / optimize. Shrinking can delete reflection-reachable code, and
# optimizing a game client is risky.
-dontshrink
# Preverification is ON: the JDK rt.jar is injected into -libraryjars at build time
# (build-obf.ps1) so ProGuard can recompute the Java 8 stack maps.
# Without it a plain 6.2.2 run throws 'Can't find common super class'.
-dontoptimize

-dontnote
-dontwarn
-printmapping E:\SRC\novoline-eclipse-ready\out\production\novoline-obf.map
-ignorewarnings

# Obfuscation dictionaries ----------------------------------------------------
-obfuscationdictionary         E:\SRC\novoline-eclipse-ready\proguard\dictionary.txt
-packageobfuscationdictionary  E:\SRC\novoline-eclipse-ready\proguard\dictionary.txt
-classobfuscationdictionary    E:\SRC\novoline-eclipse-ready\proguard\dictionary.txt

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



