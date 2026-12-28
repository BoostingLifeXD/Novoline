package cc.novoline.modules.player;

import cc.novoline.events.EventTarget;
import cc.novoline.modules.combat.Velocity;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.IntProperty;
import cc.novoline.modules.exploits.Blink;
import cc.novoline.modules.move.Flight;
import cc.novoline.utils.DebugUtil;
import cc.novoline.utils.notifications.NotificationType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.network.play.server.S27PacketExplosion;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.lwjgl.input.Keyboard;

import java.util.concurrent.ThreadLocalRandom;

import static cc.novoline.gui.screen.setting.Manager.put;
import static cc.novoline.modules.configurations.property.object.PropertyFactory.booleanFalse;
import static cc.novoline.modules.configurations.property.object.PropertyFactory.createInt;

public final class Velocity3 extends AbstractModule {

    /* properties @off */
    @Property("alerts")
    private final BooleanProperty alerts = booleanFalse();
    @Property("horizontal")
    private final IntProperty horizontal = createInt(0).minimum(0).maximum(100);
    @Property("vertical")
    private final IntProperty vertical = createInt(0).minimum(0).maximum(100);
    @Property("chance")
    private final IntProperty chance = createInt(100).minimum(0).maximum(100);

    /* constructors @on */
    public Velocity3(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "Velocity3", "Velocity3", Keyboard.KEY_NONE, EnumModuleType.COMBAT, "Don't take knockback");
        put(new Setting("ALERTS", "Alerts", SettingType.CHECKBOX, this, alerts));
        put(new Setting("VEL_HOR", "Horizontal", SettingType.SLIDER, this, horizontal, 5));
        put(new Setting("VEL_VER", "Vertical", SettingType.SLIDER, this, vertical, 5));
        put(new Setting("VEL_CHANCE", "Chance", SettingType.SLIDER, this, chance, 5));
    }

    /* methods */
    private int percent(IntProperty property) {
        final Integer value = property.get();
        return value == null ? 0 : Math.max(0, Math.min(100, value));
    }

    private int horizontalPercent() {
        return percent(horizontal);
    }

    private int verticalPercent() {
        return percent(vertical);
    }

    private int chancePercent() {
        return percent(chance);
    }

    public boolean shouldCancel() {
        return isEnabled(Blink.class) || (horizontalPercent() == 0 && verticalPercent() == 0) || isEnabled(Flight.class);
    }

    @EventTarget
    private void onVelocity(PacketEvent event) {
        if (event.getState() != PacketEvent.State.INCOMING || mc.player == null
                || !(event.getPacket() instanceof S12PacketEntityVelocity)) {
            return;
        }

        S12PacketEntityVelocity packet = (S12PacketEntityVelocity) event.getPacket();
        if (packet.getEntityID() != mc.player.getEntityID()) {
            return;
        }

        if (!shouldCancel()) {
            final int horizontal = horizontalPercent();
            final int vertical = verticalPercent();
            if (Math.random() < chancePercent() / 100.0D) {
                packet.setMotionX(packet.getMotionX() * horizontal / 100);
                packet.setMotionY(packet.getMotionY() * vertical / 100);
                packet.setMotionZ(packet.getMotionZ() * horizontal / 100);
            }
        } else {
            event.setCancelled(true);
        }

        if (alerts.get()) {
            DebugUtil.log("Velocity3", String.valueOf(ThreadLocalRandom.current().nextInt(1000, 10000)));
        }
    }

    @EventTarget
    private void onExplosion(PacketEvent event) {
        if (event.getState() == PacketEvent.State.INCOMING && shouldCancel()
                && event.getPacket() instanceof S27PacketExplosion) {
            event.setCancelled(true);
        }
    }

    public void handleExplosion(Minecraft gameController, S27PacketExplosion packet) {
        if (gameController == null || gameController.player == null || packet == null || shouldCancel()) {
            return;
        }

        final int horizontal = horizontalPercent();
        final int vertical = verticalPercent();
        if (Math.random() < chancePercent() / 100.0D) {
            gameController.player.motionX += packet.getMotionX() * horizontal / 100;
            gameController.player.motionY += packet.getMotionY() * vertical / 100;
            gameController.player.motionZ += packet.getMotionZ() * horizontal / 100;
        } else {
            gameController.player.motionX += packet.getMotionX();
            gameController.player.motionY += packet.getMotionY();
            gameController.player.motionZ += packet.getMotionZ();
        }
    }

    @EventTarget
    public void onUpdate(TickUpdateEvent event) {
        setSuffix(shouldCancel() ? "Cancel" : horizontalPercent() + "%" + " " + verticalPercent() + "%");
    }

    @Override
    public void onEnable() {
        setSuffix(shouldCancel() ? "Cancel" : horizontalPercent() + "%" + " " + verticalPercent() + "%");
        novoline.getNotificationManager().pop(getDisplayName(), "风雨不动安如山. Enabled Velocity3", NotificationType.SUCCESS);
        novoline.getNotificationManager().pop(getDisplayName(), "此Velocity可开启Disabler旁路Vulcan", NotificationType.INFO);
        checkModule(Velocity.class,Velocity2.class);
    }
    @Override
    public void onDisable() {
        setSuffix("");
        novoline.getNotificationManager().pop(getDisplayName(), "Disabled Velocity3", NotificationType.ERROR);
    }
}
