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

import static cc.novoline.gui.screen.setting.SettingType.SLIDER;
import static cc.novoline.modules.EnumModuleType.PLAYER;

public final class ServerCrasher extends AbstractModule {

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        setSuffix("MoonCookie");
    }
    public ServerCrasher(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "ServerCrasher", "ServerCrasher", EnumModuleType.EXPLOITS, "ServerCrasher");

    }

    public void onEnable(){
        setSuffix("");
        novoline.getNotificationManager().pop(getDisplayName(),"Just a joke lol. Enabled ServerCrasher",NotificationType.SUCCESS);

    }
    public void onDisable() {
        novoline.getNotificationManager().pop(getDisplayName(), "Disabled ServerCrasher", NotificationType.ERROR);
    }
}