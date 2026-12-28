package cc.novoline.modules.misc;

import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import org.checkerframework.checker.nullness.qual.NonNull;

public final class IrcChat extends AbstractModule {

    @Property("show")
    private final BooleanProperty show = PropertyFactory.booleanTrue();

    @Property("send")
    private final BooleanProperty send = PropertyFactory.booleanTrue();

    public IrcChat(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "IrcChat", "IRC Chat", EnumModuleType.MISC,
                "Controls messages in the shared IRC channel");
        Manager.put(new Setting("IRC_SHOW", "Show Messages", SettingType.CHECKBOX, this, show));
        Manager.put(new Setting("IRC_SEND", "Allow Sending", SettingType.CHECKBOX, this, send));
    }

    public boolean shouldShowMessages() {
        return show.get();
    }

    public boolean canSendMessages() {
        return send.get();
    }
}
