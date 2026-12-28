# Novoline

Novoline is a Minecraft 1.8.9 client project.

## Project layout

- `src/minecraft/cc/novoline/` contains the client code.
- `src/minecraft/Start.java` is the launcher entry point; Minecraft and bundled support source also live under `src/minecraft/`.
- `src/minecraft/assets/` contains bundled runtime resources.
- `resources/pack.png` is the pack icon included in the output JAR.
- `libs/` is for local dependency JARs and is not checked in.

## Build

Use JDK 8 from PowerShell at the repository root. Put the Minecraft 1.8.9 JARs and their required dependency JARs directly in the root `libs/` directory. There is no Gradle or Maven build wrapper.

```powershell
New-Item -ItemType Directory -Force out/classes/assets | Out-Null
Get-ChildItem src/minecraft -Recurse -Filter *.java |
  ForEach-Object { '"' + (Resolve-Path -Relative $_.FullName).Replace('\', '/') + '"' } |
  Set-Content -Encoding ASCII out/sources.txt
javac -encoding UTF-8 -source 1.8 -target 1.8 -cp "libs/*" -d out/classes '@out/sources.txt'
Copy-Item src/minecraft/assets/* out/classes/assets -Recurse -Force
Copy-Item resources/pack.png out/classes/pack.png -Force
jar cfe out/Novoline.jar Start -C out/classes .
```

The JAR contains the compiled classes, bundled `assets/` resources, and `pack.png`. The dependency JARs remain external.

## Run and develop

Run the launcher from the repository root with JDK 8 and the dependency JARs on the classpath:

```powershell
java -cp "out/Novoline.jar;libs/*" Start
```

`Start` launches Minecraft 1.8.9 and sets its asset directory to `assets`. A working runtime also needs that Minecraft asset directory and the LWJGL native libraries for the host platform. For development, edit client code under `src/minecraft/cc/novoline/`, then rerun the build commands. See [TODO.md](TODO.md) for tracked follow-up work.
