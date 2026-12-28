# Branch merge simulation report

Snapshot captured: 12/29/2026 03:15:17
Main: 6776fc66f79bfd7a8bafec47c1863b01b5da6791
Branches inspected: 17
Ref stability: confirmed; main and every refs/heads/todo/* tip matched before and after the read-only scan.

The scan used these read-only operations:

- git for-each-ref --format="%(refname:short) %(objectname)" refs/heads/todo
- git rev-list --count main..<branch>
- git diff --name-only main...<branch>
- git merge-tree --write-tree main <branch>

For the stable pass, captured main and branch tip object IDs were used as immutable arguments while the live refs were checked for movement. git merge-tree --write-tree does not modify the working tree or branch refs.

## Per-branch results

### todo/e-viaversion

- Captured tip: d4f18fc379be4d0f7ee6fed02edbb588e9032dc4
- Commits ahead of main: 0
- Merge simulation: clean (exit 0; resulting tree a779450ec765c6b744ec274aa2c3cb18caf04250)
- Files touched: none

### todo/f-legacy

- Captured tip: d4f18fc379be4d0f7ee6fed02edbb588e9032dc4
- Commits ahead of main: 0
- Merge simulation: clean (exit 0; resulting tree a779450ec765c6b744ec274aa2c3cb18caf04250)
- Files touched: none

### todo/irc-admin-toggle

- Captured tip: 169fea1aac6d9e6d870cc54343f8dd9615827654
- Commits ahead of main: 7
- Merge simulation: clean (exit 0; resulting tree b28aa4e2d18dba513c9ba56ad63623e20f6abfc5)
- Files touched:
  - src/minecraft/cc/novoline/Initializer.java
  - src/minecraft/cc/novoline/auth/AuthResponses.java
  - src/minecraft/cc/novoline/auth/HwId.java
  - src/minecraft/cc/novoline/auth/IrcAdminCommands.java
  - src/minecraft/cc/novoline/auth/IrcClient.java
  - src/minecraft/cc/novoline/auth/IrcCodec.java
  - src/minecraft/cc/novoline/auth/UserAuth.java
  - src/minecraft/cc/novoline/auth/UserRole.java
  - src/minecraft/cc/novoline/gui/screen/login/GuiLogin.java
  - src/minecraft/cc/novoline/modules/misc/IrcChat.java

### todo/p-warm

- Captured tip: dfda61ff924d951a3f0adb535b78ecc68b500280
- Commits ahead of main: 3
- Merge simulation: clean (exit 0; resulting tree 476e612cd4421f681ffff2cd977671b8754ac6ec)
- Files touched:
  - src/minecraft/cc/novoline/events/events/MoveEvent.java
  - src/minecraft/cc/novoline/events/events/StrafeEvent.java
  - src/minecraft/cc/novoline/utils/messages/EmptyMessage.java
  - src/minecraft/cc/novoline/utils/messages/Message.java
  - src/minecraft/cc/novoline/utils/messages/TextMessage.java
  - src/minecraft/cc/novoline/utils/notifications/Notification.java
  - src/minecraft/cc/novoline/utils/notifications/NotificationManager.java
  - src/minecraft/cc/novoline/utils/notifications/NotificationRenderer.java

### todo/serializer-selectbox

- Captured tip: eb25f10bbc4c23aed02f442fccb207240dfbf283
- Commits ahead of main: 6
- Merge simulation: clean (exit 0; resulting tree 742a29dd7686d8822a33ec629a39add6eb5b2789)
- Files touched:
  - src/minecraft/cc/novoline/modules/configurations/ClientConfig.java
  - src/minecraft/cc/novoline/modules/configurations/ConfigManager.java
  - src/minecraft/cc/novoline/modules/configurations/holder/CreatingModuleHolder.java
  - src/minecraft/cc/novoline/modules/configurations/property/Property.java
  - src/minecraft/cc/novoline/modules/configurations/property/mapper/PropertyFieldData.java
  - src/minecraft/cc/novoline/modules/configurations/property/mapper/PropertyMapper.java
  - src/minecraft/cc/novoline/modules/configurations/property/mapper/PropertyMapperFactory.java
  - src/minecraft/cc/novoline/modules/configurations/property/object/BooleanProperty.java
  - src/minecraft/cc/novoline/modules/configurations/property/object/ColorProperty.java
  - src/minecraft/cc/novoline/modules/configurations/property/object/DoubleProperty.java
  - src/minecraft/cc/novoline/modules/configurations/property/object/FloatProperty.java
  - src/minecraft/cc/novoline/modules/configurations/property/object/IntProperty.java
  - src/minecraft/cc/novoline/modules/configurations/property/object/KeyBindProperty.java
  - src/minecraft/cc/novoline/modules/configurations/property/object/ListProperty.java
  - src/minecraft/cc/novoline/modules/configurations/property/object/LongProperty.java
  - src/minecraft/cc/novoline/modules/configurations/property/object/StringProperty.java
  - src/minecraft/cc/novoline/modules/serializers/ModuleMapSerializer.java
  - src/minecraft/cc/novoline/modules/serializers/PropertySerializer.java
  - tests/PropertyMapperTest.java
  - tests/PropertyObjectTest.java
  - tests/SelectboxSerializationTest.java

### todo/source-todos

- Captured tip: 604dcd453299c999fb5ebf1551d696d09ef56a52
- Commits ahead of main: 3
- Merge simulation: clean (exit 0; resulting tree a5b9ba0d7ebd38b382ef85188305df425c2a14d4)
- Files touched:
  - src/minecraft/cc/novoline/modules/player/AbortBreaking.java
  - src/minecraft/cc/novoline/modules/player/AntiBan.java
  - src/minecraft/cc/novoline/modules/player/AntiObbyTrap.java
  - src/minecraft/cc/novoline/modules/player/AntiStaff.java
  - src/minecraft/cc/novoline/modules/player/AntiVoid.java
  - src/minecraft/cc/novoline/modules/player/AntiYukiEnd.java
  - src/minecraft/cc/novoline/modules/player/AutoArmor.java
  - src/minecraft/cc/novoline/modules/player/AutoHead.java
  - src/minecraft/cc/novoline/modules/player/BedBreaker.java
  - src/minecraft/cc/novoline/modules/player/ChestStealer.java
  - src/minecraft/cc/novoline/modules/player/ClickTeleport.java
  - src/minecraft/cc/novoline/modules/player/DingZhen.java
  - src/minecraft/cc/novoline/modules/player/FastUse.java
  - src/minecraft/cc/novoline/modules/player/Freecam.java
  - src/minecraft/cc/novoline/modules/player/FullDisabler.java
  - src/minecraft/cc/novoline/modules/player/GenshinImpact.java
  - src/minecraft/cc/novoline/modules/player/InvManager.java
  - src/minecraft/cc/novoline/modules/player/NoRotate.java
  - src/minecraft/cc/novoline/modules/player/ServerCrasher.java
  - src/minecraft/cc/novoline/modules/player/SpeedMine.java
  - src/minecraft/cc/novoline/modules/player/StarRail.java
  - src/minecraft/cc/novoline/modules/player/Velocity2.java
  - src/minecraft/cc/novoline/modules/player/Velocity3.java

### todo/worker-4

- Captured tip: f7368d8b1cd9ed3c23ef56a87758600e506911db
- Commits ahead of main: 4
- Merge simulation: clean (exit 0; resulting tree 3a44a11e9df4f146b9a91fbf46d09185ce1f0764)
- Files touched:
  - src/minecraft/cc/novoline/Initializer.java
  - src/minecraft/cc/novoline/Novoline.java
  - src/minecraft/cc/novoline/modules/visual/Arrows.java
  - src/minecraft/cc/novoline/modules/visual/PlayerESP.java
  - src/minecraft/cc/novoline/modules/visual/Radar.java
  - src/minecraft/cc/novoline/utils/fonts/impl/SimpleFontRenderer.java

### todo/z-alt

- Captured tip: 907016e8c515112ac9725af001f9e2a57a9348a7
- Commits ahead of main: 2
- Merge simulation: clean (exit 0; resulting tree aa7fbd4354872a83b040dfc6b85106f6f32f4268)
- Files touched:
  - src/minecraft/cc/novoline/gui/screen/alt/login/AltLoginListener.java
  - src/minecraft/cc/novoline/gui/screen/alt/login/AltLoginThread.java
  - src/minecraft/cc/novoline/gui/screen/alt/login/SessionUpdatingAltLoginListener.java
  - src/minecraft/cc/novoline/gui/screen/alt/login/exception/AltLoginException.java
  - src/minecraft/cc/novoline/gui/screen/alt/repository/Alt.java
  - src/minecraft/cc/novoline/gui/screen/alt/repository/AltRepositoryGUI.java
  - src/minecraft/cc/novoline/gui/screen/alt/repository/GuiAddAlt.java
  - src/minecraft/cc/novoline/gui/screen/alt/repository/credential/AltCredential.java
  - src/minecraft/cc/novoline/gui/screen/alt/repository/credential/AlteningAltCredential.java
  - src/minecraft/cc/novoline/gui/screen/alt/repository/hypixel/HypixelBan.java
  - src/minecraft/cc/novoline/gui/screen/alt/repository/hypixel/HypixelProfileFactory.java
  - src/minecraft/cc/novoline/gui/screen/alt/repository/tclient/TClient.java

### todo/z-combat

- Captured tip: e462fcbbbd69ed09da5203e637966e920318283b
- Commits ahead of main: 2
- Merge simulation: clean (exit 0; resulting tree 4e70d0f9b22ef76003d9a28dbc7d7005457f978d)
- Files touched:
  - src/minecraft/cc/novoline/modules/combat/AimAssist.java
  - src/minecraft/cc/novoline/modules/combat/AntiBot.java
  - src/minecraft/cc/novoline/modules/combat/AutoClicker.java
  - src/minecraft/cc/novoline/modules/combat/AutoPot.java
  - src/minecraft/cc/novoline/modules/combat/Criticals.java
  - src/minecraft/cc/novoline/modules/combat/InfiniteAura.java
  - src/minecraft/cc/novoline/modules/combat/KillAura.java
  - src/minecraft/cc/novoline/modules/combat/Velocity.java

### todo/z-commands

- Captured tip: 7253aa90522695298e34c53a1fb452492d9420ec
- Commits ahead of main: 4
- Merge simulation: clean (exit 0; resulting tree 78df965405068cdd0fa71018dbcb5826d46a1499)
- Files touched:
  - src/minecraft/cc/novoline/commands/impl/BindCommand.java
  - src/minecraft/cc/novoline/commands/impl/ConfigCommand.java
  - src/minecraft/cc/novoline/commands/impl/FriendCommand.java
  - src/minecraft/cc/novoline/commands/impl/KillsultsCommand.java
  - src/minecraft/cc/novoline/commands/impl/NameCommand.java
  - src/minecraft/cc/novoline/commands/impl/PanicCommand.java
  - src/minecraft/cc/novoline/commands/impl/RenameCommand.java
  - src/minecraft/cc/novoline/commands/impl/StatusCommand.java
  - src/minecraft/cc/novoline/commands/impl/TargetCommand.java
  - src/minecraft/cc/novoline/commands/impl/TeleportCommand.java
  - src/minecraft/cc/novoline/commands/impl/TestCommand.java
  - src/minecraft/cc/novoline/commands/impl/ToggleCommand.java
  - src/minecraft/cc/novoline/commands/impl/VClipCommand.java
  - src/minecraft/cc/novoline/commands/impl/WaypointCommand.java

### todo/z-core

- Captured tip: f705f8fe22550502cb14c2defedf241453335b66
- Commits ahead of main: 3
- Merge simulation: clean (exit 0; resulting tree 1f0506e6c655280393e27dde14db07050f2b559f)
- Files touched:
  - src/minecraft/cc/novoline/commands/impl/FriendCommand.java
  - src/minecraft/cc/novoline/commands/impl/TargetCommand.java
  - src/minecraft/cc/novoline/modules/AbstractModule.java
  - src/minecraft/cc/novoline/modules/Config.java
  - src/minecraft/cc/novoline/modules/ModuleArrayMap.java
  - src/minecraft/cc/novoline/modules/ModuleManager.java
  - src/minecraft/cc/novoline/modules/PlayerManager.java

### todo/z-guigroup

- Captured tip: 9e05262f81904e8388a9ecd4d65e3837884c44a1
- Commits ahead of main: 5
- Merge simulation: clean (exit 0; resulting tree abffabca916e568fa7483580422150d06a22b600)
- Files touched:
  - src/minecraft/cc/novoline/gui/AbstractElementWithBody.java
  - src/minecraft/cc/novoline/gui/NovoGuiScreen.java
  - src/minecraft/cc/novoline/gui/button/AbstractButton.java
  - src/minecraft/cc/novoline/gui/button/HydraButton.java
  - src/minecraft/cc/novoline/gui/button/RoundedButton.java
  - src/minecraft/cc/novoline/gui/field/Field.java
  - src/minecraft/cc/novoline/gui/group/GuiGroupPlayerBox.java
  - src/minecraft/cc/novoline/gui/group/GuiRoundedGroupWithLines.java
  - src/minecraft/cc/novoline/gui/group2/AbstractGroup.java
  - src/minecraft/cc/novoline/gui/group2/AbstractGroupWithTitle.java
  - src/minecraft/cc/novoline/gui/group2/AbstractRoundedGroupWithTitle.java
  - src/minecraft/cc/novoline/gui/group2/BasicRoundedGroupWithTitle.java
  - src/minecraft/cc/novoline/utils/RenderUtils.java

### todo/z-misc-events

- Captured tip: 0f1fcb88ff22f72a49ff3f188c3238b20825aafa
- Commits ahead of main: 5
- Merge simulation: clean (exit 0; resulting tree 449f9fcb6a4080c570ddbcc78beb0c37b8c48eba)
- Files touched:
  - src/minecraft/cc/novoline/events/EventManager.java
  - src/minecraft/cc/novoline/events/types/EventType.java
  - src/minecraft/cc/novoline/events/types/Priority.java
  - src/minecraft/cc/novoline/modules/misc/AntiAtlas.java
  - src/minecraft/cc/novoline/modules/misc/Anticheat.java
  - src/minecraft/cc/novoline/modules/misc/AutoHypixel.java
  - src/minecraft/cc/novoline/modules/misc/AutoTool.java
  - src/minecraft/cc/novoline/modules/misc/Debug.java
  - src/minecraft/cc/novoline/modules/misc/GameSpeed.java
  - src/minecraft/cc/novoline/modules/misc/GuiMove.java

### todo/z-misc2

- Captured tip: fdaa793b839c58d8a6a2e6e6be0bcd71af91adca
- Commits ahead of main: 5
- Merge simulation: clean (exit 0; resulting tree dbc930f399f371ab8f10ef3681e131580e991d5a)
- Files touched:
  - src/minecraft/cc/novoline/modules/ModuleManager.java
  - src/minecraft/cc/novoline/modules/anticheat/AnticheatUtils.java
  - src/minecraft/cc/novoline/modules/anticheat/PlayerData.java
  - src/minecraft/cc/novoline/modules/binds/BindManager.java
  - src/minecraft/cc/novoline/modules/binds/MouseKeybind.java
  - src/minecraft/cc/novoline/modules/misc/Anticheat.java
  - src/minecraft/cc/novoline/modules/misc/Debug.java
  - src/minecraft/cc/novoline/modules/misc/Killsults.java
  - src/minecraft/cc/novoline/modules/misc/MiddleClick.java
  - src/minecraft/cc/novoline/modules/misc/Spammer.java

### todo/z-move

- Captured tip: 4a1ba7d99e5f8b33449ee2ce1960c33a66551dd7
- Commits ahead of main: 1
- Merge simulation: clean (exit 0; resulting tree a2d49e2d1109258a187692823d77c5ff953fdd05)
- Files touched:
  - src/minecraft/cc/novoline/modules/move/FBFly.java
  - src/minecraft/cc/novoline/modules/move/FastSneak.java
  - src/minecraft/cc/novoline/modules/move/Flight.java
  - src/minecraft/cc/novoline/modules/move/Freeze.java
  - src/minecraft/cc/novoline/modules/move/KeepSprint.java
  - src/minecraft/cc/novoline/modules/move/LegitSpeed.java
  - src/minecraft/cc/novoline/modules/move/LongJump.java
  - src/minecraft/cc/novoline/modules/move/NoSlow.java

### todo/z12-hooks

- Captured tip: b383e79594875bb196a69b5f069e9ad52d195a0e
- Commits ahead of main: 1
- Merge simulation: clean (exit 0; resulting tree 82c98d164d58e1ebdbea900cb264ba71852d8356)
- Files touched:
  - src/minecraft/cc/novoline/auth/IrcClient.java
  - src/minecraft/net/minecraft/client/Minecraft.java
  - src/minecraft/net/minecraft/client/entity/EntityPlayerSP.java

### todo/z13-verify

- Captured tip: 1b52801789206e6dbeb05136dfe5a7f4bad5643d
- Commits ahead of main: 0
- Merge simulation: clean (exit 0; resulting tree a779450ec765c6b744ec274aa2c3cb18caf04250)
- Files touched: none

## Duplicate paths across branches

- src/minecraft/cc/novoline/auth/IrcClient.java — todo/irc-admin-toggle, todo/z12-hooks
- src/minecraft/cc/novoline/commands/impl/FriendCommand.java — todo/z-commands, todo/z-core
- src/minecraft/cc/novoline/commands/impl/TargetCommand.java — todo/z-commands, todo/z-core
- src/minecraft/cc/novoline/Initializer.java — todo/irc-admin-toggle, todo/worker-4
- src/minecraft/cc/novoline/modules/misc/Anticheat.java — todo/z-misc-events, todo/z-misc2
- src/minecraft/cc/novoline/modules/misc/Debug.java — todo/z-misc-events, todo/z-misc2
- src/minecraft/cc/novoline/modules/ModuleManager.java — todo/z-core, todo/z-misc2

## Conflicts

No branch conflicted when simulated individually against main; all 17 simulations exited 0 and returned a tree ID.

The 7 duplicate paths above are manual review points when combining multiple branches, because each branch was simulated independently against main.

## Suspicious commits and files

Empty commits:
- todo/z-misc-events 0f1fcb88 — Audit misc event target states
WIP commits:
- todo/serializer-selectbox c6f21302 — wip: leftover changes before next subtask
- todo/worker-4 e847fdc2 — wip: leftover changes before next subtask
Leftover debug files: none found among branch-touched paths. The filename heuristic matched src/minecraft/cc/novoline/modules/misc/Debug.java on todo/z-misc-events and todo/z-misc2; inspection shows normal production dead-code cleanup, not a standalone debug artifact. The touched TestCommand.java and tests/*.java paths are source/test files.

## Verification scope and limitations

- The report covers the local refs present in this worktree; no fetch was performed.
- Merge simulations were independent main versus branch checks. The duplicate-path list identifies possible conflicts when multiple branches are combined, but it is not a sequential multi-branch merge.
- A later live-ref check observed todo/irc-admin-toggle advancing from 169fea1aac6d9e6d870cc54343f8dd9615827654 to a8fa31eb9e564a134e93784da9f96a7cc78dd880 after the captured scan; the per-branch results remain pinned to the stable snapshot above.
- This branch changes only this Markdown report, so Java compilation is not applicable. The shared E:\playground\repos\Novoline\libs directory exists but was not needed.
