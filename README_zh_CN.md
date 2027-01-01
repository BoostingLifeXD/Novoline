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

## 本机网页调参

进入主菜单后，用同一台电脑上的浏览器打开 `http://127.0.0.1:18878/`。页面资源随客户端打包，可离线使用，退出客户端时服务停止。按分类筛选或搜索模块名、设置名。切换开关、选择选项或松开滑块即可应用更改。文本和数值输入框按回车或移开焦点后提交。按键绑定使用 LWJGL 键码 1–255，填 0 解绑，鼠标键填按钮编号减 100。

网页与 ClickGUI 共用设置，每 700 毫秒刷新一次。隐藏的模块和当前不可用的设置不会显示。如果编辑期间同一项已被修改，页面会提示冲突，请核对刷新后的值再操作。部分模块需要进入游戏世界才能使用。

服务仅监听 IPv4 回环地址，本机程序无需登录即可修改设置。请在可信电脑上使用，不要输入敏感信息或转发端口。端口被占用时客户端会继续启动，网页服务不可用。在启动命令的 `-cp` 前加入 JVM 参数 `-Dnovoline.web.port=18879` 可更换端口，加入 `-Dnovoline.web.port=0` 可禁用服务。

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
