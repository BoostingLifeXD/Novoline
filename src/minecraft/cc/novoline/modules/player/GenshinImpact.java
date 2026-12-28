package cc.novoline.modules.player;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.ModuleManager;
import cc.novoline.utils.notifications.NotificationType;
import org.checkerframework.checker.nullness.qual.NonNull;

import static cc.novoline.gui.screen.setting.SettingType.SLIDER;
import static cc.novoline.modules.EnumModuleType.PLAYER;

public final class GenshinImpact extends AbstractModule {

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        setSuffix("IQBOOST");
    }
    public GenshinImpact(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "GenshinImpact", "Genshin Impact", PLAYER, "我超!OP!");

    }

    public void onEnable(){
        setSuffix("我超!OP!");
        novoline.getNotificationManager().pop(getDisplayName(),"原神?启动! Enabled GenshinImpact",NotificationType.SUCCESS);

    }
    public void onDisable() {
        novoline.getNotificationManager().pop(getDisplayName(), "原神?关闭! Disabled GenshinImpact", NotificationType.ERROR);
    }
}