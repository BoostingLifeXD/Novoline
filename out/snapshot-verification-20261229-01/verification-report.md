# Compile snapshot verification

Date: 2026-12-29
Scope: diagnostic-only verification in the main checkout. No Java source or build script was changed.

## Compile

The dependency tree contained 50 jars, including the required Gson 2.8.5 and vecmath 1.5.2 jars. `src/minecraft` contained 2,860 Java sources; 371 are in `cc.novoline`.

A direct `javac` run using the check-only script's source list, Java 8 source/target flags, and dependency classpath exited 0 and produced 4,909 class files. It reported zero errors. It emitted only these six non-error notes: `compiler.note.deprecated.plural`, `compiler.note.deprecated.recompile`, `compiler.note.removal.plural`, `compiler.note.removal.recompile`, `compiler.note.unchecked.plural`, and `compiler.note.unchecked.recompile`.

Error counts are zero for `cc.novoline` and zero for every other package. There are no error categories and no distinct file:line error locations to list. No errors point to TODOs or broken port leftovers, so no source fix candidates were identified.

The `build.ps1 -CheckOnly` wrapper invocation exited 1 under Windows PowerShell 5.1 when javac emitted the notes above; PowerShell surfaced the first note as a terminating `NativeCommandError`. Running javac directly with the same arguments completed successfully. Candidate follow-up, report-only: make the script's native stderr capture tolerate javac notes under this PowerShell host.

## Packaging

The build script's jar command was reproduced into `out/check/Novoline.jar` from the successfully compiled classes, `resources/pack.png`, and `src/minecraft/assets`. `jar cf` and `jar tf` both exited 0. The archive is 15,880,538 bytes with 9,452 entries; it contains `pack.png`, `cc/novoline/Initializer$Singleton.class`, and 4,028 regular asset files.

## Edge checks

- Missing `libs` directory: rejected with exit 1 and the expected dependency-directory message.
- Empty `libs` directory: rejected with exit 1 and the expected no-jars message.
- One unrelated valid jar and no priority jars in check-only mode: accepted with exit 0; the probe class compiled.
- Normal build with a nonpriority jar but missing required Gson: rejected before replacing the existing production jar sentinel; the sentinel remained unchanged.

The normal build was not run against the real checkout because it clears `out/production`. Packaging was verified from the check-only class output instead.
