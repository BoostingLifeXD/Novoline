package cc.novoline.modules.player;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.utils.notifications.NotificationType;
import org.checkerframework.checker.nullness.qual.NonNull;

public final class ServerCrasher extends AbstractModule {

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        setSuffix("MoonCookie");
    }
    public ServerCrasher(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "ServerCrasher", "ServerCrasher", EnumModuleType.EXPLOITS, "ServerCrasher");

    }

    @Override
    public void onEnable(){
        setSuffix("");
        novoline.getNotificationManager().pop(getDisplayName(),"Just a joke lol. Enabled ServerCrasher",NotificationType.SUCCESS);

    }
    @Override
    public void onDisable() {
        setSuffix("");
        novoline.getNotificationManager().pop(getDisplayName(), "Disabled ServerCrasher", NotificationType.ERROR);
    }
}
