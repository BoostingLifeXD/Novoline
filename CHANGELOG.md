# CHANGELOG

## 2027-01-01

- 增加本机网页调参面板。可按分类和关键词浏览模块，切换开关，调整数值、选项、文本、颜色和按键。网页与 ClickGUI 共用设置，若编辑期间客户端改动了同一项，页面会提示冲突并刷新。
- 服务随客户端启动和退出，默认只监听 `127.0.0.1:18878`。可通过 JVM 参数 `-Dnovoline.web.port` 更换端口，设为 `0` 可关闭。

## 2026-12-30

- 注册 StaffAnalyzer、AutoJump 和本地创造模式 HClip。新增 Sprint 的 Basic 模式、Speed / Flight / Step 的 Motion 模式和 WaterWalk 的 Solid、Bounce、Dolphin 模式，保留旧配置的默认行为。
- AutoBlock 保留手动用物品操作，LongJump 和 FBFly 在切换玩家时清理各自状态。修复 FBFly 方向和速度，重做 Scaffold 方块指示器。
- 增加玩家列表布局和延迟显示选项，修复 IPv6 地址解析、声音资源加载与登录失败信息。改善 SNBT 的读写、缩进和错误定位。
- 增加 `test.ps1`，让 Java 测试在独立进程中运行。混淆构建使用当前仓库的依赖和相对路径，完整打包只编译一次。

## 2026-12-29

### 修复

#### 命令、认证与账号

- todo/z-commands（89fad1a–71d4534，9 commits；合并提交 6140787，后续修复 0e90280）：统一命令注册、别名、帮助和用法，补强分派、参数校验与 bind 补全边界，并修正 teleport 坐标偏移。
- todo/irc-admin-toggle（99df7ac–1893a7a，12 commits；合并提交 af11ff0）：增加 IRC 管理命令、静音过滤和 IRC 聊天设置；加固认证响应、HWID fallback、角色颜色、roster/polling、IRC/ChatFilter 命令识别，并整理登录输入与异步回调。
- todo/z-alt（6195561–6b1ff85，5 commits；合并提交 215b1cd）：加固备用账号登录线程、凭据仓库、Hypixel 资料/封禁处理和配置页面行处理。

#### 玩家、游戏模块、事件与 hook

- todo/source-todos（22cf229–24d2d6a，5 commits；合并提交 56bc09d）：收紧 player 模块生命周期和边界状态处理，并清除 AbortBreaking.java、FastUse.java 等旧源文件。
- todo/z-combat（d1248e3–eaecddb，6 commits；合并提交 e9f4337）：修正 combat 目标选择、velocity、critical movement offset 和事件生命周期边界。
- todo/z-move（4a1ba7d–a0a37dd，5 commits；合并提交 4c2faef）：加固 movement 模块清理与状态切换，覆盖 LongJump、Speed、Scaffold、Sprint、Step、TargetStrafe 和 Flight。
- todo/z-misc-events（5ee1fbe–0f1fcb8，5 commits；合并提交 acd3c53）：调整 EventManager 并发派发，补充事件常量约束，修正 misc 模块边界并删除 GameSpeed.java。
- todo/z-misc2（81122e8–459e0ed，7 commits；合并提交 49138a9，后续修复 544fa81）：修正 anticheat 玩家状态、keybind 校验和序列化。
- todo/p-warm（7803bb7–6a73c2e，9 commits；合并提交 101a6c2）：保护 MoveEvent 和 StrafeEvent 的 motion 更新，修正 GUI 状态、通知渲染、shader 资源和 WAV clip 生命周期。
- todo/z12-hooks（b383e79–18a3ee2，6 commits；合并提交 fe31808）：加固 chat/IRC、disconnect/connection、entity/input 和 render hooks，并改善渲染状态恢复。

#### GUI、渲染与初始化

- todo/worker-4（e847fdc–89a8cdf，9 commits；合并提交 87c77cb）：修正视觉模块 render state、投影边界和事件处理，保护 font cache、client 初始化和管理器访问，并处理未知格式码和空 shopkeeper 名称。
- todo/z-guigroup（b4ba079–9e05262，5 commits；合并提交 d2bce81）：修正 GUI group 等值比较、标题组布局、按钮/元素 bounds 和绘制。
- todo/e-viaversion（26a7e3b–7eb5d87，4 commits；合并提交 168ac14）：修正协议选择器输入与导航、启动参数处理和资源加载。

### 重构

- todo/serializer-selectbox（1ead6fe–7334a5c，12 commits；合并提交 d9c548e）：重构 property field discovery/mapping、属性类型和 setting 变更流程；恢复 selectbox 值并过滤过时 list selection；加强 config load/save、module holder 校验和注册原子性，并新增属性与 selectbox 测试源码。
- todo/z-core（41face1–4905cfb，5 commits；合并提交 086a6df）：整理 AbstractModule 生命周期/defaults、ModuleArrayMap、ModuleManager 注册查找和 PlayerManager 状态。
- todo/irc-admin-toggle（99df7ac–1893a7a；合并提交 af11ff0）：将 IRC 消息编解码抽到 IrcCodec.java，并整理认证响应类型、登录 GUI 和 UIDField 的输入与回调边界。
- todo/p-warm（7803bb7–6a73c2e；合并提交 101a6c2）：抽出 RainbowShaderBase.java、ShaderProgram.java，统一 shader program 管理与渲染资源清理。
- todo/z-guigroup（b4ba079–9e05262；合并提交 d2bce81）：调整 AbstractGroupWithTitle、AbstractRoundedGroupWithTitle 等布局和字段接口。
- todo/worker-4（e847fdc–89a8cdf；合并提交 87c77cb）：封装 manager 访问并为 client 初始化增加保护。

### 清理

- todo/f-legacy（95ce865–1d4f4a5，7 commits；合并提交 413d896）：删除 BoatFly.java、EntityDesync.java，清理多处 exploits、visual、utility 和 shader 残余成员，并新增 PathInterpolation.java。
- todo/source-todos（22cf229–24d2d6a；合并提交 56bc09d）：移除旧 player 源文件并清理模块生命周期残余。
- todo/z-misc-events（5ee1fbe–0f1fcb8；合并提交 acd3c53）：删除 GameSpeed.java 和清理 Debug.java 残余实现。
- todo/z-misc2（81122e8–459e0ed；合并提交 49138a9）：清理 Debug、Spammer 等无用代码并收敛 keybind 处理。
- todo/worker-4（e847fdc–89a8cdf；合并提交 87c77cb）：删除 legacy startup dead code，并清理视觉与字体处理路径。
- todo/p-warm（7803bb7–6a73c2e；合并提交 101a6c2）：移除 hot-path debug output，合并重复 shader 基础处理。
- todo/z-move（4a1ba7d–a0a37dd；合并提交 4c2faef）：清理 move 包死代码并改善模块退出和切换时清理。

### 构建与文档

- todo/e-viaversion（26a7e3b–7eb5d87；合并提交 168ac14）：更新 README.md、Start.java 和 proguard/obfuscate.pro，覆盖启动参数、资源打包与 reflection 规则。
- todo/p-warm（7803bb7–6a73c2e；合并提交 101a6c2）：调整 push.bat、push.ps1 和 .gitignore，强化推送脚本与忽略项。
- todo/worker-4（e847fdc–89a8cdf；合并提交 87c77cb）：更新 README.md，记录 JDK 8 构建流程。
- todo/z13-verify（e4ed4f0–6cc5799，5 commits；合并提交 c062a53）：调整 build.ps1 对 javac notes/无参数诊断的处理，审阅 Java 8 源码兼容性，并增加 BRANCH_MERGE_REPORT.md。

### TODO 收尾（todo2）

- todo2/noeffects（ff0e7cc；合并提交 3855e79）：NoEffects 支持 10 种可选有害药水效果，按本地实体过滤并取消对应效果包，修复空指针/优先级/Brightness 兼容问题；新增 tests/NoEffectsTest.java。
- todo2/legacy-cleanup（efd3b17；合并提交 fdcb579）：删除无引用的 TestScreen、PathfinderAI、PathInterpolation、Point、过期 IRC 启动注释和未使用 import，保留仍被引用的 Waypoints/TabType 等。
- todo2/guilogin-verify（cfdca13；合并提交 b445bd4）：抽出 LoginAttemptGate 并接入 GuiLogin，新增纯 JDK 回归测试覆盖失败回调、冷却、重试与关闭界面后的迟到回调。
- todo2/oldncp-verify（234337f；合并提交 e3a3e62）：加固 OldNCPDamage LongJump 蓄力输入锁定、运动系数恢复、lagback/velocity/死亡/世界切换处理与设置切换重启。
- todo2/blink-events（3976da4；合并提交 e2fa217）：修正 Blink HUD 显示真实缓冲大小并移除未使用的 toDispatch。
- todo2/blink-integration（7229fc7；合并提交 18ccad0）：完成 Blink 的 disabler/step/EventMovementInput 集成，加入冲突模块检查、MoveInputEvent 旋转同步和空状态清理，并让 GuiMove 一致派发 MoveInputEvent。

### TODO 收尾（todo3）

- todo3/damage-removal（3f3ec41；合并提交 b683760）：删除 Damage 模块源码及注册、冲突检查引用。
- todo3/lagback-detector（53b6a75；合并提交 813f1ac）：修复 LagbackDetector 默认开关与位置纠正通知，新增 LagbackDetectorTest。
- todo3/bedbreaker-whitelist（4c4ae58；合并提交 3c9a6fb）：修复 BedBreaker 白名单床头/床脚位置匹配，新增 BedBreakerWhitelistTest。
- todo3/fonts-resourcepack（616d7ff；合并提交 c0672a6）：资源包重载时刷新缓存字体并更新 HUD/TabGUI/TargetHUD/ClickGUI 字体显示，新增 FontReloadTest。
- todo3/targetstrafe-damagefly（b0a7e2a；合并提交 42cd3a2）：修复 DamageFly 模式下 TargetStrafe 的轨道与运动同步，新增 DamageFlyTargetStrafeTest。
- todo3/irc-mute-roles（079b13f；合并提交 69a8b6f）：加固 IRC mute/unmute 角色与目标校验（仅已验证 Admin、Admin 不可被 mute），新增 IrcMutes 与 IrcAdminCommandsTest。
- todo3/infiniteaura-rewrite（847c74a、ff49173；合并提交 860d38b）：重写 InfiniteAura 的目标选择、射程/墙后范围、APS 计时与路径回传保护，新增 InfiniteAuraLogic 及测试。

