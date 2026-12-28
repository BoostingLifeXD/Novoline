# TODO

> 勾选框在 GitHub 上可直接点。新增待办直接写 `- [ ]`.

## 当前待办

- [ ] 验证 OldNCPDamage LongJump 在目标服务器上的实际效果（蓄力时需站定不动）
- [ ] GuiLogin：登录失败后确认不再刷屏（修复已部署，待实测）
- [ ] IRC：加管理员命令（清屏 / 禁言）
- [ ] 设置里给 IRC 一个开关（可隐藏频道消息）
- [ ] 清理从 OpenNovoline / FDPClient 移植过来后遗留的无用代码
- [ ] TODO.md 与实际待办保持同步

## 源码里遗留的 TODO（`cc/novoline` 内）

- [ ] `cc/novoline/Novoline.java:50` — managers 字段待整理为 public
- [ ] `cc/novoline/commands/impl/RenameCommand.java:20` — 待写
- [ ] `cc/novoline/commands/impl/TeleportCommand.java:165` — 发传送包应发 x+0.5, y+0.0125, z+0.5 而不是直接到点
- [ ] `cc/novoline/modules/exploits/Blink.java:133` — disabler/step/EventMovementInput
- [ ] `cc/novoline/modules/misc/NoEffects.java:38` — 待写
- [ ] `cc/novoline/modules/serializers/ModuleMapSerializer.java:54` — selectbox 选中值不保存
- [ ] `cc/novoline/modules/visual/Arrows.java:220` — 重写 target 有效性检查
- [ ] `cc/novoline/utils/fonts/impl/SimpleFontRenderer.java:209` — 检查 § 是否能正常绘制

## 备注

- 代码里的 `// TODO:` 标记会被 IDE 的 TODO 面板收集；本文件用于记录较大的计划。
- 用 `git grep -n TODO` 可以快速列出代码里所有 TODO。
