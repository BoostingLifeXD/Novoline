# TODO

> 勾选框在 GitHub 上可直接点。新增待办直接写 `- [ ]`.

## 当前待办
- [ ] cc/novoline/modules/combat/KillAura.java - 重写AutoBlock, 能绕过OldNCP且不空刀
- [x] cc/novoline/modules/combat/KillAura.java - 修复TargetHUD字体不跟随资源包的改变而改变的bug
  - todo3/fonts-resourcepack（616d7ff，合并提交 c0672a6）：注册资源重载监听，SimpleFontManager 按资源包刷新/回退字体并保持缓存引用；同步修复 HUD、TabGUI 及公共字体渲染，覆盖 TargetHUD/ClickGUI 字体。
- [x] cc/novoline/modules/visual/HUD.java - 修复字体不跟随资源包的改变而改变的bug
  - 同上（616d7ff，合并提交 c0672a6）；FontReloadTest 通过。
- [x] cc/novoline/modules/visual/TabGUI.java - 修复字体不跟随资源包的改变而改变的bug
  - 同上（616d7ff，合并提交 c0672a6）；TabModule/TabSetting 宽度计算改用当前字体渲染器。
- [x] cc/novoline/modules/visual/ClickGUI.java - 修复字体不跟随资源包的改变而改变的bug
  - 同上（616d7ff，合并提交 c0672a6）；共享字体重载后 ClickGUI 使用刷新后的字体。
- [x] cc/novoline/modules/exploits/LagbackDetector.java - 修复LagbackDetector不起作用的bug
  - todo3/lagback-detector（53b6a75，合并提交 813f1ac）：默认开启检测/提示，收到 S08PacketPlayerPosLook 时写日志并按需弹出警告通知；新增 tests/LagbackDetectorTest.java 通过。
- [x] cc/novoline/modules/combat/InfiniteAura.java - 重写, 优化逻辑与距离
  - todo3/infiniteaura-rewrite（847c74a、ff49173，合并提交 860d38b）：重写目标选择/保留、射程与墙后范围、APS 计时、路径构造与回传保护，新增 InfiniteAuraLogic 与 InfiniteAuraLogicTest 通过。
- [x] cc/novoline/modules/exploits/Damage.java - 删除
  - todo3/damage-removal（3f3ec41，合并提交 b683760）：删除 Damage.java 及 Initializer、LegitSpeed、Speed、ScaffoldOld 中的注册/冲突检查引用。
- [ ] cc/novoline/modules/exploits/StaffAnalyzer.java - 移植项目"https://github.com/GzSakura1338/OpenNovoline/"
- [ ] cc/novoline/modules/move/ - 移植项目"https://github.com/GzSakura1338/OpenNovoline/"
- [ ] cc/novoline/modules/move/LongJump.java - 修复OldNCP模式不绕过OldNCP反作弊的bug
- [x] cc/novoline/modules/move/TargetStrafe.java - 修复DamageFly无法使用TargetStrafe的bug
  - todo3/targetstrafe-damagefly（b0a7e2a，合并提交 42cd3a2）：重写轨道点选择逻辑，修复 DamageFly 下运动被覆盖/方向错误并保留物理运动；新增 DamageFlyTargetStrafeTest 通过。
- [x] cc/novoline/modules/player/BedBreaker.java - 修复WhiteList
  - todo3/bedbreaker-whitelist（4c4ae58，合并提交 3c9a6fb）：床脚/床头统一解析为床头 BlockPos 匹配白名单，setWhiteListed 同样归一化；新增 BedBreakerWhitelistTest 通过。
- [x] cc/novoline/auth/IrcClient.java - 修复IRCMute,设置只有Admin才能Mute其他权限组用户,并且Admin不能被Mute
  - todo3/irc-mute-roles（079b13f，合并提交 69a8b6f）：客户端基于已验证 Admin 身份与 IRC 角色表校验，禁止 Admin 目标/自身，增加 pending 去重、接口确认解析和角色缓存；IrcAdminCommandsTest 通过（服务端仍需按相同规则强制校验）。

- [ ] 验证 OldNCPDamage LongJump 在目标服务器上的实际效果（蓄力时需站定不动）
  - 当前 main 已包含 OldNCPDamage 的蓄力位置固定、运动清零和未完成伤害仪式期间拦截 C03PacketPlayer 的实现；对应合并来自 todo/z-move（合并提交 4c2faef）。todo2/oldncp-verify（234337f，合并提交 e3a3e62）进一步补强蓄力输入锁定、jumpMovementFactor 恢复、lagback/velocity/死亡/切换世界处理和设置切换重启；离线状态流与 36 包伤害仪式数学验证通过。仍需在目标服务器完成实际效果验证。

- [ ] GuiLogin：登录失败后确认不再刷屏（修复已部署，待实测）
  - 当前 GuiLogin.java 已包含登录冷却、禁用登录按钮、loginThread 身份检查和单次错误回调；对应 todo/irc-admin-toggle（合并提交 af11ff0）。todo2/guilogin-verify（cfdca13，合并提交 b445bd4）新增 LoginAttemptGate 与纯 JDK 回归测试（单次错误回调、按钮恢复、1500ms 冷却、重试、重复完成、关闭界面后忽略迟到回调）。仍需在真实 Minecraft 环境执行实际登录失败场景测试。

- [x] IRC：加管理员命令（清屏 / 禁言）
  - 当前 IrcAdminCommands.java 和 IrcClient.java 已实现 .irc clear、.irc mute、.irc unmute、权限判断、服务端请求和本地静音过滤；对应 todo/irc-admin-toggle（99df7ac–1893a7a，合并提交 af11ff0）。

- [x] 设置里给 IRC 一个开关（可隐藏频道消息）
  - 当前 IrcChat.java 提供 IRC_SHOW 和 IRC_SEND 设置，Initializer.java 已注册模块，IrcClient.java 使用设置控制显示和发送；对应 todo/irc-admin-toggle（4f26345–1893a7a，合并提交 af11ff0）。

- [x] 清理从 OpenNovoline / FDPClient 移植过来后遗留的无用代码
  - 已完成清理：todo/f-legacy 删除 BoatFly.java、EntityDesync.java 并清理多处 utility、visual 和 exploits 代码；todo/source-todos 删除 AbortBreaking.java、FastUse.java；todo/z-misc-events 删除 GameSpeed.java；todo/worker-4 和 todo/p-warm 继续清理启动、渲染、shader 和热路径代码；todo2/legacy-cleanup（efd3b17，合并提交 fdcb579）删除无引用的 TestScreen、PathfinderAI、PathInterpolation、Point、未使用 import 和过期注释掉的 IRC 启动代码。Waypoints.java、TabType.java、BanDurationParser.java、A* 和 Vec3 经核对仍被注册或调用，保留。

- [x] TODO.md 与实际待办保持同步
  - 本次在全部分支合入后的 main 上重新核对源码和实测状态，并更新本文件。

## 源码里遗留的 TODO（cc/novoline 内）


- [x] cc/novoline/modules/exploits/Blink.java — disabler/step/EventMovementInput
  - todo2/blink-events（3976da4，合并提交 e2fa217）修正 HUD 显示实际 packetList 缓冲大小并删除未使用的 toDispatch；todo2/blink-integration（7229fc7，合并提交 18ccad0）移除 TODO：启用时检查并关闭冲突的 Step/Disabler（Disabler 未注册时安全跳过），通过 MoveInputEvent 同步假玩家旋转，补齐启用/禁用空状态与清理保护，并让 GuiMove 一致派发可取消的 MoveInputEvent。未做真实游戏内实测。

- [x] cc/novoline/modules/misc/NoEffects.java — 待写
  - todo2/noeffects（ff0e7cc，合并提交 3855e79）移除 TODO：效果选项扩展到 10 种（保留原默认三项），仅取消本地玩家的 S1DPacketEntityEffect，修复空玩家/未解码 effect 与运算符优先级问题，并统一 Brightness 兼容逻辑；新增 tests/NoEffectsTest.java 通过。

## 备注

- 代码里的 // TODO: 标记会被 IDE 的 TODO 面板收集；本文件用于记录较大的计划。
- 用 git grep -n TODO 可以快速列出代码里所有 TODO。
