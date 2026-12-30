## 语言选择

**其他语言版本: [English](README.md), [中文](README_zh_CN.md).**

# Novoline

该中文README.md为机器翻译, 不保证100%正确率!
Novoline是一个Minecraft 1.8.8外挂程序.

## 项目布局

- `src/minecraft/cc/novoline/` 包含客户端代码.
- `src/minecraft/Start.java` 是启动器的入口点; Minecraft 及其捆绑支持的源代码也位于 `src/minecraft/` 下.
- `src/minecraft/assets/` 包含捆绑的运行时资源.
- `resources/pack.png` 是输出 JAR 中包含的资源包图标.
- `libs/` 用于本地依赖的 JAR 文件, 不会被提交.

## 构建

在仓库根目录的 PowerShell 中使用 JDK 8. 将 Minecraft 1.8.8的 JAR 文件及其所需的依赖 JAR 文件放入根目录下的 `libs/` 目录中.没有 Gradle 或 Maven 构建封装.

运行仅编译检查而不打包:

```powershell
pwsh -NoProfile -File build.ps1 -CheckOnly
```

运行 `pwsh -NoProfile -File test.ps1` 编译项目，每个 Java 测试会在独立的 JVM 中运行。

完整的构建命令是 `pwsh -NoProfile -File build.ps1`. 它会生成 `out/production/Novoline.jar`，里面包含了编译好的类, 把 `src/minecraft/assets/` 放在 JAR 根目录下作为 `assets/`, 以及 `resources/pack.png` 作为 `pack.png`. 依赖的 JAR 文件仍然是外部的.

## 运行与开发

在存储库根目录下使用 JDK 8 并将依赖 JAR 文件添加到类路径中运行启动器：

```powershell
java -cp "out/production/Novoline.jar;libs/*" Start
```

## 混淆构建

要生成一个混淆的 JAR (仅 `cc.novoline` — 客户端自身的代码 — 被重命名; Minecraft/Forge/ViaVersion 类保持不变) 请执行:

```powershell
pwsh -NoProfile -File build-obf.ps1
```

它使用 `build.ps1` 进行编译, 运行 ProGuard（`tools/proguard-base-6.2.2.jar` + `proguard/obfuscate.pro`）, 并生成 `out/production/Novoline-obf.jar`.
反混淆映射文件输出到 `out/production/novoline-obf.map`.

### 一键构建

`build-all.ps1` 会检查环境 (JDK、源代码、库、ProGuard)，然后运行完整的编译 + 混淆流程:

```powershell
pwsh -NoProfile -File build-all.ps1 # 编译 + 混淆
pwsh -NoProfile -File build-all.ps1 -NoObfuscate # 仅编译
pwsh -NoProfile -File build-all.ps1 -Check # 仅检查环境
```

`Start` 会启动 Minecraft 1.8.8 并将其资源目录设置为 `assets`. 一个可用的运行环境还需要该 Minecraft 资源目录和针对主机平台的 LWJGL 本地库. 对于开发, 请在 `src/minecraft/cc/novoline/` 下编辑客户端代码, 然后重新运行构建命令. 有关后续跟踪工作, 请参阅 [TODO.md](TODO.md).
