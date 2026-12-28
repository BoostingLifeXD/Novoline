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

public final class StarRail extends AbstractModule {

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        setSuffix("YukiEnd loves it.");
    }
    public StarRail(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "StarRail", "Star Rail", PLAYER, "YukiEnd loves it.");

    }

    public void onEnable(){
        setSuffix("YukiEnd loves it");
        novoline.getNotificationManager().pop(getDisplayName(),"你要当我星怒吗? Enabled StarRail",NotificationType.SUCCESS);

    }
    public void onDisable() {
        novoline.getNotificationManager().pop(getDisplayName(), "星怒不要跑! Disabled Star Rail", NotificationType.ERROR);
    }
}