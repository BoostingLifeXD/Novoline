package cc.novoline.modules.move;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.*;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.exploits.ClickTeleport;
import cc.novoline.modules.exploits.Phase;
import cc.novoline.modules.exploits.Teleport;
import cc.novoline.utils.notifications.NotificationType;
import net.minecraft.init.Items;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C03PacketPlayer.C06PacketPlayerPosLook;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.potion.Potion;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import org.jetbrains.annotations.NotNull;

public class Freeze extends AbstractModule {

    public Freeze(@NotNull ModuleManager novoline) {
        super(novoline, EnumModuleType.MOVEMENT, "Freeze", "Freeze");
    }

    private int tick;
    private boolean shouldBoost, wait;
    private int originalSlot = -1;
    private double lastDist, baseSpeed, moveSpeed;

    private int bowSlot() {
        return mc.player.getSlotByItem(Items.bow);
    }

    @Override
    public void onEnable() {
        if (mc.player == null) {
            toggle();
            return;
        }

        //novoline.getNotificationManager().pop(getDisplayName(), "Enabled Freeze", NotificationType.SUCCESS);
        wait = true;
        setSuffix("");
        checkModule(Speed.class, Scaffold.class, Flight.class, Teleport.class, ClickTeleport.class, Phase.class);
    }

    @Override
    public void onDisable() {
        if (originalSlot >= 0 && originalSlot < 9 && mc.player != null) {
            sendPacketNoEvent(new C09PacketHeldItemChange(originalSlot));
        }
        originalSlot = -1;
        tick = 0;
        wait = false;
        shouldBoost = false;
        lastDist = 0;
        baseSpeed = 0;
        moveSpeed = 0;
        //novoline.getNotificationManager().pop(getDisplayName(), "Disabled Freeze", NotificationType.ERROR);
    }

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        if (mc.player == null) {
            return;
        }
        setSuffix("");
        tick++;
    }

    @EventTarget
    public void onUpdate(PlayerUpdateEvent event) {
        if (mc.player == null) {
            return;
        }

        lastDist = mc.player.getLastTickDistance();
        baseSpeed = mc.player.getBaseMoveSpeed(0.16);

        if (mc.player.hurtResistantTime == 19) {
            wait = true;
        }
    }

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (event.getState() == PacketEvent.State.INCOMING && event.getPacket() instanceof S08PacketPlayerPosLook) {
            checkModule(getClass());
            return;
        }

        if (event.getState() == PacketEvent.State.OUTGOING && wait) {
            if (event.getPacket() instanceof C03PacketPlayer || event.getPacket() instanceof C08PacketPlayerBlockPlacement
                    || event.getPacket() instanceof C07PacketPlayerDigging || event.getPacket() instanceof C09PacketHeldItemChange) {
                event.setCancelled(true);
            }
        }
    }

    @EventTarget
    public void onMotion(MotionUpdateEvent event) {
        if (mc.player == null || event.getState() != MotionUpdateEvent.State.PRE) {
            return;
        }

        if (tick == 1) {
            final int slot = bowSlot();
            if (slot < 0 || slot >= 9) {
                checkModule(getClass());
                return;
            }
            originalSlot = mc.player.inventory.currentItem;
            sendPacketNoEvent(new C03PacketPlayer());
            sendPacketNoEvent(new C09PacketHeldItemChange(slot));
            sendPacketNoEvent(new C08PacketPlayerBlockPlacement(mc.player.inventory.getStackInSlot(slot)));
        } else if (tick == 2) {
            sendPacketNoEvent(new C03PacketPlayer());
        } else if (tick == 3) {
            sendPacketNoEvent(new C03PacketPlayer());
        } else if (tick == 4) {
            sendPacketNoEvent(new C06PacketPlayerPosLook(event.getX(), event.getY(), event.getZ(), event.getYaw(), -90, event.isOnGround()));
            sendPacketNoEvent(new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, EnumFacing.DOWN));
            if (originalSlot >= 0 && originalSlot < 9) {
                sendPacketNoEvent(new C09PacketHeldItemChange(originalSlot));
            }
            originalSlot = -1;
        }

        if (tick > 35) {
            if (mc.player.onGround) {
                checkModule(getClass());
            }
        }
    }

    @EventTarget
    public void onMove(MoveEvent event) {
        if (mc.player == null) {
            return;
        }

        if (wait) {
            event.setMoveSpeed(0);
        } else if (mc.player.isMoving()) {
            if (mc.player.onGround) {
                if (shouldBoost) {
                    event.setY(mc.player.motionY = mc.player.getBaseMotionY() + 0.1 * (4 - (mc.player.isPotionActive(Potion.jump) ?
                            mc.player.getActivePotionEffect(Potion.jump).getAmplifier() + 1 : 0)));
                    moveSpeed *= 0.9;
                } else {
                    moveSpeed = mc.player.getBySprinting() * 2;
                }
            } else {
                print(mc.player.motionY);
                if(mc.player.motionY == 0.03196443960654492){
                    mc.player.motionY = -0.13;
                }
                moveSpeed = lastDist - lastDist / 55;
            }

            event.setMoveSpeed(Math.max(moveSpeed, baseSpeed));
            shouldBoost = mc.player.onGround;
        }
    }
}
