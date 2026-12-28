package cc.novoline.modules.move;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.*;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.exploits.Damage;
import cc.novoline.utils.notifications.NotificationType;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S27PacketExplosion;
import org.lwjgl.input.Keyboard;

public final class LegitSpeed extends AbstractModule {
    @Property("lag-back")
    private final BooleanProperty lag_back = PropertyFactory.booleanFalse();


    public LegitSpeed(ModuleManager moduleManager) {
        super(moduleManager, "LegitSpeed", "LegitSpeed", Keyboard.KEY_NONE, EnumModuleType.MOVEMENT, "Increases your in-game speed");
        Manager.put(new Setting("SPEED_LAG_CHECK", "Lagback check", SettingType.CHECKBOX, this, lag_back));
    }

    @Override
    public void onEnable() {
        checkModule(Flight.class, Damage.class);
        novoline.getNotificationManager().pop("Enabled LegitSpeed.", NotificationType.SUCCESS);
    }

    public void onTick(TickUpdateEvent event) {
        //if (mc.player != null && mc.world != null && mc.inGameHasFocus) {
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindJump.getKeyCode(), true);
        //}

    }


    @EventTarget
    public void onUpdate(PlayerUpdateEvent event) {
        if (mc.player == null) {
            return;
        }

        if (mc.player.isMoving()) {
            if (mc.player.onGround) {
                KeyBinding.setKeyBindState(mc.gameSettings.keyBindJump.getKeyCode(), true);
            }
        } else {
            if (mc.player.onGround) {
                KeyBinding.setKeyBindState(mc.gameSettings.keyBindJump.getKeyCode(), false);
            } else {
                KeyBinding.setKeyBindState(mc.gameSettings.keyBindJump.getKeyCode(), true);
            }



        }
    }
    @Override
    public void onDisable() {
        final int jumpKeyCode = mc.gameSettings.keyBindJump.getKeyCode();
        final boolean physicallyDown = jumpKeyCode < 0
                ? org.lwjgl.input.Mouse.isButtonDown(jumpKeyCode + 100)
                : jumpKeyCode > 0 && org.lwjgl.input.Keyboard.isKeyDown(jumpKeyCode);
        KeyBinding.setKeyBindState(jumpKeyCode, physicallyDown);
        novoline.getNotificationManager().pop("Disabled LegitSpeed.", NotificationType.ERROR);
    }
}
