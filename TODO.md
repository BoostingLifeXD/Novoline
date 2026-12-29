# TODO

> 勾选框在 GitHub 上可直接点。新增待办直接写 `- [ ]`.

## 当前待办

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

- [x] cc/novoline/Novoline.java:50 — managers 字段待整理为 public
  - 当前实现改为私有 manager 字段并提供 getter，同时保留分阶段初始化保护；对应 todo/worker-4（合并提交 87c77cb）。

- [x] cc/novoline/commands/impl/RenameCommand.java:20 — 待写
  - 当前实现已覆盖 reset、单模块重命名、下划线转空格和颜色码转换；对应 todo/z-commands（合并提交 6140787）。

- [x] cc/novoline/commands/impl/TeleportCommand.java:165 — 发传送包应发 x+0.5, y+0.0125, z+0.5 而不是直接到点
  - 当前坐标目标路径使用 0.5、0.0125、0.5 偏移并同步本地位置，玩家目标路径保留直接坐标；对应 todo/z-commands（合并提交 6140787）。

- [ ] cc/novoline/modules/exploits/Blink.java:129 — disabler/step/EventMovementInput
  - todo2/blink-events（3976da4，合并提交 e2fa217）修正 HUD 显示实际 packetList 缓冲大小并删除未使用的 toDispatch；disabler/step/EventMovementInput 的 TODO 仍保留，后续任务 todo2/blink-integration 处理中。

- [x] cc/novoline/modules/misc/NoEffects.java — 待写
  - todo2/noeffects（ff0e7cc，合并提交 3855e79）移除 TODO：效果选项扩展到 10 种（保留原默认三项），仅取消本地玩家的 S1DPacketEntityEffect，修复空玩家/未解码 effect 与运算符优先级问题，并统一 Brightness 兼容逻辑；新增 tests/NoEffectsTest.java 通过。

- [x] cc/novoline/modules/serializers/ModuleMapSerializer.java:54 — selectbox 选中值不保存
  - 当前 PropertySerializer、ListProperty 和相关配置恢复流程已处理 selectbox 值恢复及过时选项过滤；对应 todo/serializer-selectbox（合并提交 d9c548e）。

- [x] cc/novoline/modules/visual/Arrows.java:220 — 重写 target 有效性检查
  - 当前 Arrows.java 使用 isValidTarget、队伍/玩家类型判断、空名称保护和安全的 Bed Wars shopkeeper 判断；对应 todo/worker-4（合并提交 87c77cb）。

- [x] cc/novoline/utils/fonts/impl/SimpleFontRenderer.java:209 — 检查 § 是否能正常绘制
  - 当前实现通过 formattingCodeAfter 处理尾部或未知格式码前的 section sign；对应 todo/worker-4（合并提交 87c77cb）。

## 备注

- 代码里的 // TODO: 标记会被 IDE 的 TODO 面板收集；本文件用于记录较大的计划。
- 用 git grep -n TODO 可以快速列出代码里所有 TODO。
