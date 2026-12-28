package cc.novoline.modules.combat;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.utils.ServerUtils;
import cc.novoline.utils.Servers;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.play.server.S0CPacketSpawnPlayer;
import net.minecraft.network.play.server.S18PacketEntityTeleport;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.concurrent.ConcurrentLinkedQueue;

import static cc.novoline.modules.EnumModuleType.COMBAT;

public final class AntiBot extends AbstractModule {

    @Property("visible-check")
    private final BooleanProperty visible_check = PropertyFactory.booleanFalse();
    private final ConcurrentLinkedQueue<BotCheck> pendingChecks = new ConcurrentLinkedQueue<>();

    /* constructors */
    public AntiBot(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "AntiBot", "Anti Bot", COMBAT, "Removes server-sided anti-cheat bots to prevent you from getting banned");
        Manager.put(new Setting("VISIBLE_CHECK", "Visible Check", SettingType.CHECKBOX, this, visible_check));
    }

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (event.getState() != PacketEvent.State.INCOMING) return;

        if (event.getPacket() instanceof S18PacketEntityTeleport) {
            S18PacketEntityTeleport packet = (S18PacketEntityTeleport) event.getPacket();
            pendingChecks.add(new BotCheck(packet.getEntityId(), false, 0.0D, 0.0D, 0.0D));
        } else if (event.getPacket() instanceof S0CPacketSpawnPlayer) {
            S0CPacketSpawnPlayer packet = (S0CPacketSpawnPlayer) event.getPacket();
            double posX = packet.getX() / 32.0D, posY = packet.getY() / 32.0D, posZ = packet.getZ() / 32.0D;
            pendingChecks.add(new BotCheck(packet.getEntityID(), true, posX, posY, posZ));
        }
    }

    private void checkBot(BotCheck check) {
        if (!ServerUtils.isHypixel() || ServerUtils.serverIs(Servers.LOBBY)) return;

        Entity entity = mc.world.getEntityByID(check.entityId);
        if (!(entity instanceof EntityPlayer) || !mc.world.getPlayerEntities().contains(entity)) return;

        EntityPlayer player = (EntityPlayer) entity;
        if (check.spawn) {
            double difX = mc.player.posX - check.posX, difY = mc.player.posY - check.posY,
                    difZ = mc.player.posZ - check.posZ;
            double dist = Math.sqrt(difX * difX + difY * difY + difZ * difZ);

            if (dist <= 17.0D && player != mc.player && check.posX != mc.player.posX
                    && check.posY != mc.player.posY && check.posZ != mc.player.posZ
                    && (!visible_check.get() || mc.player.canEntityBeSeen(player))) {
                mc.world.removeEntity(player);
            }
        } else if (player.isInvisible() && player.ticksExisted > 3 && !isInTabList(player)
                && (!visible_check.get() || mc.player.canEntityBeSeen(player))) {
            mc.world.removeEntity(player);
        }
    }

    private boolean isInTabList(EntityPlayer player) {
        if (mc.getNetHandler() == null) return false;
        NetworkPlayerInfo playerInfo = NetHandlerPlayClient.getPlayerInfo(player.getGameProfile().getId());
        return playerInfo != null && mc.getNetHandler().getPlayerInfoMap().contains(playerInfo);
    }

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        setSuffix("Hypixel");
        if (mc.world == null || mc.player == null) {
            pendingChecks.clear();
            return;
        }

        BotCheck check;
        while ((check = pendingChecks.poll()) != null) {
            checkBot(check);
        }
    }

    @Override
    public void onEnable() {
        pendingChecks.clear();
        setSuffix("Hypixel");
    }

    @Override
    public void onDisable() {
        pendingChecks.clear();
    }

    private static final class BotCheck {
        private final int entityId;
        private final boolean spawn;
        private final double posX;
        private final double posY;
        private final double posZ;

        private BotCheck(int entityId, boolean spawn, double posX, double posY, double posZ) {
            this.entityId = entityId;
            this.spawn = spawn;
            this.posX = posX;
            this.posY = posY;
            this.posZ = posZ;
        }
    }
}
