package cc.novoline.modules.move;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.PlayerUpdateEvent;
import cc.novoline.events.events.StepConfirmEvent;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.exploits.Phase;
import cc.novoline.utils.ServerUtils;
import net.minecraft.network.play.client.C03PacketPlayer.C04PacketPlayerPosition;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import org.checkerframework.checker.nullness.qual.NonNull;

import static cc.novoline.modules.EnumModuleType.MOVEMENT;

public class Step extends AbstractModule {

    private static final float STEP_TIMER_SPEED = 0.3F;
    private boolean timerSlowed;
    private float previousTimerSpeed;

    public Step(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "Step", MOVEMENT, "");
    }

    @Override
    public void onEnable() {
        timerSlowed = false;
        setSuffix("Watchdog");
    }

    @Override
    public void onDisable() {
        restoreTimer();
        if (mc.player != null) {
            mc.player.stepHeight = 0.625F;
        }
    }

    private void restoreTimer() {
        if (timerSlowed && mc.timer.timerSpeed == STEP_TIMER_SPEED) {
            mc.timer.timerSpeed = previousTimerSpeed;
        }
        timerSlowed = false;
    }

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        if (mc.player == null || mc.world == null) {
            restoreTimer();
        }
        setSuffix("Watchdog");
    }

    @EventTarget
    public void onUpdate(PlayerUpdateEvent event) {
        restoreTimer();

        if (mc.player == null) {
            return;
        }

        mc.player.stepHeight = mc.player.isInLiquid() || mc.player.isOnLiquid() || isEnabled(Speed.class) ||
                isEnabled(Phase.class) || !mc.player.onGround ? 0.625F : 1.0F;

    }


    @EventTarget
    public void onStepConfirm(StepConfirmEvent event) {
        if (mc.player == null || mc.world == null) {
            return;
        }

        double diffY = mc.player.getEntityBoundingBox().minY - mc.player.posY;
        double posX = mc.player.posX, posY = mc.player.posY, posZ = mc.player.posZ;

        if (diffY > 0.625 && diffY <= 1.0) {
            if (ServerUtils.isHypixel()) {
                sendPacketNoEvent(new C0BPacketEntityAction(mc.player, C0BPacketEntityAction.Action.START_SNEAKING));
                mc.player.setSprinting(false);
                mc.player.setSpeed(0);
            }

            if (!timerSlowed || mc.timer.timerSpeed != STEP_TIMER_SPEED) {
                previousTimerSpeed = mc.timer.timerSpeed;
            }
            mc.timer.timerSpeed = STEP_TIMER_SPEED;
            timerSlowed = true;

            double first = 0.41999998688698, second = 0.7531999805212;

            if (diffY != 1) {
                first *= diffY;
                second *= diffY;

                if (first > 0.425) {
                    first = 0.425;
                }

                if (second > 0.78) {
                    second = 0.78;
                } else if (second < 0.49) {
                    second = 0.49;
                }
            }

            sendPacket(new C04PacketPlayerPosition(posX, posY + first, posZ, false));
            sendPacket(new C04PacketPlayerPosition(posX, posY + second, posZ, false));

            if (ServerUtils.isHypixel()) {
                sendPacketNoEvent(new C0BPacketEntityAction(mc.player, C0BPacketEntityAction.Action.STOP_SNEAKING));
            }

            mc.player.stepHeight = 0.625f;
        }
    }
}
