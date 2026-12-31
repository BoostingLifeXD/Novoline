## Language select

**Read this in other languages: [English](README.md), [中文](README_zh_CN.md).**

# Novoline

Novoline is a Minecraft 1.8.9 client project.

## Project layout

- `src/minecraft/cc/novoline/` contains the client code.
- `src/minecraft/Start.java` is the launcher entry point; Minecraft and bundled support source also live under `src/minecraft/`.
- `src/minecraft/assets/` contains bundled runtime resources.
- `resources/pack.png` is the pack icon included in the output JAR.
- `libs/` is for local dependency JARs and is not checked in.

## Build

Use JDK 8 from PowerShell at the repository root. Put the Minecraft 1.8.9 JARs and their required dependency JARs under the root `libs/` directory. There is no Gradle or Maven build wrapper.

Run the compile-only check without packaging:

```powershell
pwsh -NoProfile -File build.ps1 -CheckOnly
```

Run `pwsh -NoProfile -File test.ps1` to compile the project and run each Java test in a separate JVM.

The full build command is `pwsh -NoProfile -File build.ps1`. It writes `out/production/Novoline.jar`, including the compiled classes, `src/minecraft/assets/` at the JAR root as `assets/`, and `resources/pack.png` as `pack.png`. Dependency JARs remain external.

## Run and develop

Run the launcher from the repository root with JDK 8 and the dependency JARs on the classpath:

```powershell
java -cp "out/production/Novoline.jar;libs/*" Start
```

## Obfuscated build

To produce an obfuscated JAR (only `cc.novoline` — the client's own code — is renamed;
Minecraft/Forge/ViaVersion classes stay as-is), run:

```powershell
pwsh -NoProfile -File build-obf.ps1
```

It compiles with `build.ps1`, runs ProGuard (`tools/proguard-base-6.2.2.jar` +
`proguard/obfuscate.pro`) and writes `out/production/Novoline-obf.jar`.
The deobfuscation map goes to `out/production/novoline-obf.map`.

### One-click build

`build-all.ps1` checks the environment (JDK, sources, libs, ProGuard) and then runs
the full compile + obfuscate pipeline:

```powershell
pwsh -NoProfile -File build-all.ps1              # compile + obfuscate
pwsh -NoProfile -File build-all.ps1 -NoObfuscate # compile only
pwsh -NoProfile -File build-all.ps1 -Check       # check environment only
```

`Start` launches Minecraft 1.8.9 and sets its asset directory to `assets`. A working runtime also needs that Minecraft asset directory and the LWJGL native libraries for the host platform. For development, edit client code under `src/minecraft/cc/novoline/`, then rerun the build commands. See [TODO.md](TODO.md) for tracked follow-up work.
