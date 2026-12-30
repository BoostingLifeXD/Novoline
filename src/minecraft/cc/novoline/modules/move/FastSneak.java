package cc.novoline.modules.move;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import org.checkerframework.checker.nullness.qual.NonNull;

public class FastSneak extends AbstractModule {

    private boolean stoppedSneaking;

    public FastSneak(@NonNull ModuleManager novoline) {
        super(novoline, EnumModuleType.MOVEMENT, "FastSneak", "Fast Sneak");
    }

    @EventTarget
    public void onPre(MotionUpdateEvent event) {
        if (mc.player == null || mc.player.connection == null || mc.world == null || event.getState() == null
                || (event.getState() != MotionUpdateEvent.State.PRE
                && event.getState() != MotionUpdateEvent.State.POST)) {
            return;
        }

        if (event.getState() == MotionUpdateEvent.State.PRE) {
            if (!stoppedSneaking && !event.isCancelled() && !isEnabled(Scaffold.class)
                    && mc.player.movementInput() != null && mc.player.movementInput().sneak() && mc.player.isMoving()) {
                sendPacketNoEvent(new C0BPacketEntityAction(mc.player, C0BPacketEntityAction.Action.STOP_SNEAKING));
                stoppedSneaking = true;
            }
        } else if (stoppedSneaking) {
            sendPacketNoEvent(new C0BPacketEntityAction(mc.player, C0BPacketEntityAction.Action.START_SNEAKING));
            stoppedSneaking = false;
        }
    }

    @Override
    public void onDisable() {
        if (stoppedSneaking && mc.player != null && mc.player.connection != null && mc.world != null) {
            sendPacketNoEvent(new C0BPacketEntityAction(mc.player, C0BPacketEntityAction.Action.START_SNEAKING));
        }
        stoppedSneaking = false;
    }
}
