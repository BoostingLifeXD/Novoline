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

public final class AntiYukiEnd extends AbstractModule {

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        setSuffix("L");
    }
    public AntiYukiEnd(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "AntiYukiEnd", "YukiEnd", PLAYER, "AntiYukiEnd");

    }

    public void onEnable(){

        novoline.getNotificationManager().pop(getDisplayName(),"YukiEnd: 请你吃口球. Enabled AntiYukiEnd",NotificationType.SUCCESS);

    }
    public void onDisable() {
        novoline.getNotificationManager().pop(getDisplayName(), "操你妈. Disabled AntiYukiEnd", NotificationType.ERROR);
    }
}