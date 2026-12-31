package cc.novoline.modules.move;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.LoadWorldEvent;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.events.events.MoveEvent;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.configurations.property.object.StringProperty;
import cc.novoline.utils.notifications.NotificationType;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.integrated.IntegratedServer;

import java.util.UUID;

/** OpenNovoline Basic and Toggle movement for local creative worlds. */
public final class HClip extends AbstractModule {
    @Property("mode")
    private final StringProperty mode = PropertyFactory.createString("Basic").acceptableValues("Basic", "Toggle");
    private EntityPlayerSP owner;
    private int ticks;
    private float previousSpeed;
    private boolean slowed;

    public HClip(ModuleManager modules) {
        super(modules, EnumModuleType.MOVEMENT, "HClip", "HClip");
        Manager.put(new Setting("HCLIP_MODE", "Mode", SettingType.COMBOBOX, this, mode));
    }

    private boolean available() {
        return owner != null && owner == mc.player && mc.world != null && owner.worldObj == mc.world
                && mc.isSingleplayer() && owner.abilities.isCreative() && !owner.isDead && !owner.isRiding();
    }

    @Override
    public void onEnable() {
        owner = mc.player;
        if (!available()) {
            disable();
            novoline.getNotificationManager().pop(getDisplayName(), "Requires a local creative world", NotificationType.WARNING);
        }
    }

    @EventTarget public void onWorld(LoadWorldEvent event) { disable(); }
    @EventTarget public void onTick(TickUpdateEvent event) { if (!available()) disable(); }

    @Override
    public void onDisable() {
        if (slowed && mc.timer.timerSpeed == 0.5F) mc.timer.timerSpeed = previousSpeed;
        slowed = false;
        ticks = 0;
        owner = null;
    }

    @EventTarget
    public void onMove(MoveEvent event) {
        if (available()) event.setMoveSpeed(mode.get().equals("Toggle") ? 0 : owner.getBaseMoveSpeed(true) * 2);
    }

    @EventTarget
    public void onMotion(MotionUpdateEvent event) {
        if (!event.isPre() || event.isCancelled() || !available()) return;
        boolean once = mode.get().equals("Toggle");
        if (!once) {
            if (!slowed) {
                previousSpeed = mc.timer.timerSpeed;
                mc.timer.timerSpeed = 0.5F;
                slowed = true;
            }
            owner.motionY = 0;
            if (++ticks < 13) return;
            ticks = 0;
        }
        IntegratedServer server = mc.getIntegratedServer();
        UUID id = owner.getUniqueID();
        int dimension = owner.dimension;
        double yaw = Math.toRadians(owner.getMoveYaw());
        double distance = once ? 7.5 : 0;
        server.addScheduledTask(() -> {
            EntityPlayerMP player = server.getConfigurationManager().getPlayerByUUID(id);
            if (player != null && player.dimension == dimension && player.abilities.isCreative()
                    && player.isEntityAlive() && !player.isRiding() && player.posY >= 1.75) {
                player.setPositionAndUpdate(player.posX - Math.sin(yaw) * distance,
                        player.posY - 1.75, player.posZ + Math.cos(yaw) * distance);
            }
        });
        if (once) disable();
    }
}
