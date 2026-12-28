package cc.novoline.modules.player;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.utils.notifications.NotificationType;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.jetbrains.annotations.NotNull;

import static cc.novoline.gui.screen.setting.SettingType.SLIDER;
import static cc.novoline.modules.EnumModuleType.PLAYER;


public final class FullDisabler extends AbstractModule {

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        setSuffix("MoonCookie");
    }
    public FullDisabler(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "FullDisabler", "FullDisabler", EnumModuleType.EXPLOITS, "FullDisabler");

    }

    public void onEnable(){
        setSuffix("");
        novoline.getNotificationManager().pop(getDisplayName(),"Really? Enabled FullDisabler",NotificationType.SUCCESS);

    }
    public void onDisable() {
        novoline.getNotificationManager().pop(getDisplayName(), "Disabled FullDisabler", NotificationType.ERROR);
    }
}