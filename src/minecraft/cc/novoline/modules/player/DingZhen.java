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

public final class DingZhen extends AbstractModule {

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        setSuffix("SMOKE");
    }
    public DingZhen(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "DingZhen", "Ding Zhen", PLAYER, "我超!OP!");

    }

    public void onEnable(){
        setSuffix("电子烟我只抽锐克5代");
        novoline.getNotificationManager().pop(getDisplayName(),"⚡I got 我想走, I got 我想抽, 抽不了兜着走, 走走走走走走走⚡ Enabled 电子烟v5",NotificationType.SUCCESS);

    }
    public void onDisable() {
        novoline.getNotificationManager().pop(getDisplayName(), "假烟?跑路! Disabled 电子烟v5", NotificationType.ERROR);
    }
}