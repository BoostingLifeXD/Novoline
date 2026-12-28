# TODO

> 勾选框在 GitHub 上可直接点。新增待办直接写 `- [ ]`.

## 当前待办

- [ ] 验证 OldNCPDamage LongJump 在目标服务器上的实际效果（蓄力时需站定不动）
  - 当前 main 已包含 OldNCPDamage 的蓄力位置固定、运动清零和未完成伤害仪式期间拦截 C03PacketPlayer 的实现；对应合并来自 todo/z-move（合并提交 4c2faef）。仍需在目标服务器完成实际效果验证。

- [ ] GuiLogin：登录失败后确认不再刷屏（修复已部署，待实测）
  - 当前 GuiLogin.java 已包含登录冷却、禁用登录按钮、loginThread 身份检查和单次错误回调；对应 todo/irc-admin-toggle（合并提交 af11ff0）。仍需执行实际登录失败场景测试。

- [x] IRC：加管理员命令（清屏 / 禁言）
  - 当前 IrcAdminCommands.java 和 IrcClient.java 已实现 .irc clear、.irc mute、.irc unmute、权限判断、服务端请求和本地静音过滤；对应 todo/irc-admin-toggle（99df7ac–1893a7a，合并提交 af11ff0）。

- [x] 设置里给 IRC 一个开关（可隐藏频道消息）
  - 当前 IrcChat.java 提供 IRC_SHOW 和 IRC_SEND 设置，Initializer.java 已注册模块，IrcClient.java 使用设置控制显示和发送；对应 todo/irc-admin-toggle（4f26345–1893a7a，合并提交 af11ff0）。

- [ ] 清理从 OpenNovoline / FDPClient 移植过来后遗留的无用代码
  - 已完成部分清理：todo/f-legacy 删除 BoatFly.java、EntityDesync.java 并清理多处 utility、visual 和 exploits 代码；todo/source-todos 删除 AbortBreaking.java、FastUse.java；todo/z-misc-events 删除 GameSpeed.java；todo/worker-4 和 todo/p-warm 继续清理启动、渲染、shader 和热路径代码。当前仓库仍保留 Waypoints.java、TabType.java 等移植代码，尚不能判定为全库收口。

- [x] TODO.md 与实际待办保持同步
  - 本次在全部分支合入后的 main 上重新核对源码和实测状态，并更新本文件。

## 源码里遗留的 TODO（cc/novoline 内）

- [x] cc/novoline/Novoline.java:50 — managers 字段待整理为 public
  - 当前实现改为私有 manager 字段并提供 getter，同时保留分阶段初始化保护；对应 todo/worker-4（合并提交 87c77cb）。

- [x] cc/novoline/commands/impl/RenameCommand.java:20 — 待写
  - 当前实现已覆盖 reset、单模块重命名、下划线转空格和颜色码转换；对应 todo/z-commands（合并提交 6140787）。

- [x] cc/novoline/commands/impl/TeleportCommand.java:165 — 发传送包应发 x+0.5, y+0.0125, z+0.5 而不是直接到点
  - 当前坐标目标路径使用 0.5、0.0125、0.5 偏移并同步本地位置，玩家目标路径保留直接坐标；对应 todo/z-commands（合并提交 6140787）。

- [ ] cc/novoline/modules/exploits/Blink.java:133 — disabler/step/EventMovementInput
  - 当前文件仍保留 //todo disabler, step, EventMovementInput，未发现对应实现。

- [ ] cc/novoline/modules/misc/NoEffects.java:38 — 待写
  - 当前文件仍保留 //todo，未发现对应实现。

- [x] cc/novoline/modules/serializers/ModuleMapSerializer.java:54 — selectbox 选中值不保存
  - 当前 PropertySerializer、ListProperty 和相关配置恢复流程已处理 selectbox 值恢复及过时选项过滤；对应 todo/serializer-selectbox（合并提交 d9c548e）。

- [x] cc/novoline/modules/visual/Arrows.java:220 — 重写 target 有效性检查
  - 当前 Arrows.java 使用 isValidTarget、队伍/玩家类型判断、空名称保护和安全的 Bed Wars shopkeeper 判断；对应 todo/worker-4（合并提交 87c77cb）。

- [x] cc/novoline/utils/fonts/impl/SimpleFontRenderer.java:209 — 检查 § 是否能正常绘制
  - 当前实现通过 formattingCodeAfter 处理尾部或未知格式码前的 section sign；对应 todo/worker-4（合并提交 87c77cb）。

## 备注

- 代码里的 // TODO: 标记会被 IDE 的 TODO 面板收集；本文件用于记录较大的计划。
- 用 git grep -n TODO 可以快速列出代码里所有 TODO。
