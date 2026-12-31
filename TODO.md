# TODO

> 勾选框在 GitHub 上可直接点。新增待办直接写 `- [ ]`.

## 当前待办

- [ ] `combat/KillAura.java` — 重写 AutoBlock，绕过 OldNCP 且不空刀。已改用游戏控制器管理格挡，持剑自动格挡时只对准星命中的当前目标挥剑。OldNCP 绕过未实现。
- [ ] `move/` — 移植 [OpenNovoline 的移动模块](https://github.com/GzSakura1338/OpenNovoline/tree/872ba19fec518144b494e0cc5578ec4c1c7bdfbe/src/main/java/wtf/novoline/module/movement)。已补 AutoJump、本地创造模式 HClip、FastSneak 与 Scaffold 的互斥，以及 Sprint、Speed、Flight、Step、WaterWalk 的部分模式。沿用本仓库的 NoSlow 和 LongJump，尚未完整移植上游的服务器专用模式。
- [ ] `move/LongJump.java` — 修复 OldNCP 模式的反作弊绕过问题。已修复切换玩家或世界时的状态清理，绕过部分未实现。

## 已完成

- [x] `exploits/StaffAnalyzer.java` — 移植 [上游设置](https://github.com/GzSakura1338/OpenNovoline/blob/872ba19fec518144b494e0cc5578ec4c1c7bdfbe/src/main/java/wtf/novoline/module/misc/StaffAnalyzer.java) 并注册模块。延迟范围为 10–180 秒，默认 60 秒，步长 5 秒。该版本上游没有后台分析逻辑。
- [x] `move/FBFly.java` — 修复火焰弹选择、手动换槽、跨世界清理、爆炸效果过滤和斜向移动速度。
- [x] `move/Scaffold.java` — 重写方块计数、图标选择和背景绘制，按字体及图标尺寸居中布局。

## 备注

- 代码里的 // TODO: 标记会被 IDE 的 TODO 面板收集；本文件用于记录较大的计划。
- 用 git grep -n TODO 可以快速列出代码里所有 TODO。
