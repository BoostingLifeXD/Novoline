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

public final class AntiStaff extends AbstractModule {

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        setSuffix("MoonCookie");
    }
    public AntiStaff(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "AntiStaff", "AntiStaff", PLAYER, "MOCStaff");

    }

    public void onEnable(){
        setSuffix("");
        novoline.getNotificationManager().pop(getDisplayName(),"⚡AntiBAN⚡ Enabled AntiStaff",NotificationType.SUCCESS);

    }
    public void onDisable() {
        novoline.getNotificationManager().pop(getDisplayName(), "Disabled AntiStaff", NotificationType.ERROR);
    }
}