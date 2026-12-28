package cc.novoline.modules.player;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.ModuleManager;
import cc.novoline.utils.notifications.NotificationType;
import org.checkerframework.checker.nullness.qual.NonNull;

import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.*;

import static cc.novoline.gui.screen.setting.SettingType.SLIDER;
import static cc.novoline.modules.EnumModuleType.PLAYER;

public final class AntiBan extends AbstractModule {

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        setSuffix("MoonCookie");
    }
    public AntiBan(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "AntiBan", "AutoBan", PLAYER, "BANNED");

    }

    public void onEnable(){
        setSuffix("");
        novoline.getNotificationManager().pop(getDisplayName(),"⚡AutoBAN⚡ Enabled AntiBan",NotificationType.SUCCESS);

        if (mc.player == null || mc.world == null) {
            return;
        }

        sendPacketNoEvent(new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, EnumFacing.DOWN));
        sendPacket(new C08PacketPlayerBlockPlacement(mc.player.inventory.getCurrentItem()));
        sendPacketNoEvent(new C00PacketKeepAlive());
        sendPacketNoEvent(new C08PacketPlayerBlockPlacement(mc.player.getHeldItem()));
        if (mc.objectMouseOver != null && mc.objectMouseOver.entityHit != null) {
            sendPacket(new C02PacketUseEntity(mc.objectMouseOver.entityHit, C02PacketUseEntity.Action.INTERACT));
        }
    }
    public void onDisable() {
        novoline.getNotificationManager().pop(getDisplayName(), "Disabled AntiBan", NotificationType.ERROR);
    }
}
