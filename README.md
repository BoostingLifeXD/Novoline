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

`Start` launches Minecraft 1.8.9 and sets its asset directory to `assets`. A working runtime also needs that Minecraft asset directory and the LWJGL native libraries for the host platform. For development, edit client code under `src/minecraft/cc/novoline/`, then rerun the build commands. See [TODO.md](TODO.md) for tracked follow-up work.
