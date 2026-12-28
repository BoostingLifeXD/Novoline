package cc.novoline.modules.player;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.configurations.property.object.StringProperty;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import org.checkerframework.checker.nullness.qual.NonNull;

import static cc.novoline.modules.EnumModuleType.PLAYER;

public final class NoRotate extends AbstractModule {

    @Property("mode")
    private final StringProperty mode = PropertyFactory.createString("Normal").acceptableValues("Normal", "Cancel");

    @Property("fake-update")
    private final BooleanProperty fake_update = PropertyFactory.booleanFalse();

    @Property("ground-check")
    private final BooleanProperty ground_check = PropertyFactory.booleanTrue();

    /* constructors */
    public NoRotate(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "NoRotate", "No Rotate", PLAYER, "Blocks server-sided rotate packets to prevent your head from rotating on flag");
        Manager.put(new Setting("NR_MODE", "Mode", SettingType.COMBOBOX, this, mode));
        Manager.put(new Setting("NR_FAKE", "Fake Update", SettingType.CHECKBOX, this, fake_update));
        Manager.put(new Setting("GROUND_CHECK", "On Ground", SettingType.CHECKBOX, this, ground_check));
    }

    /* events */
    @EventTarget
    public void onReceive(PacketEvent e) {
        if (e.getState().equals(PacketEvent.State.INCOMING)) {
            if (e.getPacket() instanceof S08PacketPlayerPosLook) {
                if (mc.player == null) {
                    return;
                }

                // The ground check only applies to Normal mode; Cancel must always drop the packet.
                if (!mode.get().equals("Cancel") && !mc.player.onGround && ground_check.get()) {
                    return;
                }

                S08PacketPlayerPosLook packet = (S08PacketPlayerPosLook) e.getPacket();

                if (mode.get().equals("Cancel")) {
                    e.setCancelled(true);
                } else {
                    packet.setPitch(mc.player.rotationPitch);
                    packet.setYaw(mc.player.rotationYaw);
                }

                if (fake_update.get()) {
                    sendPacketNoEvent(new C03PacketPlayer.C06PacketPlayerPosLook(
                            mc.player.posX, mc.player.posY, mc.player.posZ,
                            packet.getYaw(), packet.getPitch(), mc.player.onGround));
                }
            }
        }
    }
}
