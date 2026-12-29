# TODO

> 勾选框在 GitHub 上可直接点。新增待办直接写 `- [ ]`.

## 当前待办
- [ ] cc/novoline/modules/combat/KillAura.java - 重写AutoBlock, 能绕过OldNCP且不空刀
- [ ] cc/novoline/modules/combat/KillAura.java - 修复TargetHUD字体不跟随资源包的改变而改变的bug
- [ ] cc/novoline/modules/visual/HUD.java - 修复字体不跟随资源包的改变而改变的bug
- [ ] cc/novoline/modules/visual/TabGUI.java - 修复字体不跟随资源包的改变而改变的bug
- [ ] cc/novoline/modules/visual/ClickGUI.java - 修复字体不跟随资源包的改变而改变的bug
- [ ] cc/novoline/modules/exploits/LagbackDetector.java - 修复LagbackDetector不起作用的bug
- [ ] cc/novoline/modules/combat/InfiniteAura.java - 重写, 优化逻辑与距离
- [ ] cc/novoline/modules/exploits/Damage.java - 删除
- [ ] cc/novoline/modules/exploits/StaffAnalyzer.java - 移植项目"https://github.com/GzSakura1338/OpenNovoline/"
- [ ] cc/novoline/modules/move/ - 移植项目"https://github.com/GzSakura1338/OpenNovoline/"
- [ ] cc/novoline/modules/move/LongJump.java - 修复OldNCP模式不绕过OldNCP反作弊的bug
- [ ] cc/novoline/modules/move/TargetStrafe.java - 修复DamageFly无法使用TargetStrafe的bug
- [ ] cc/novoline/modules/player/BedBreaker.java - 修复WhiteList
- [ ] cc/novoline/auth/IrcClient.java - 修复IRCMute,设置只有Admin才能Mute其他权限组用户,并且Admin不能被Mute

## 源码里遗留的 TODO（cc/novoline 内）


- [ ] cc/novoline/modules/exploits/Blink.java:133 — disabler/step/EventMovementInput
  - 当前文件仍保留 //todo disabler, step, EventMovementInput，未发现对应实现。

- [ ] cc/novoline/modules/misc/NoEffects.java:38 — 待写
  - 当前文件仍保留 //todo，未发现对应实现。

## 备注

- 代码里的 // TODO: 标记会被 IDE 的 TODO 面板收集；本文件用于记录较大的计划。
- 用 git grep -n TODO 可以快速列出代码里所有 TODO。
