package cc.novoline.modules.move;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import org.jetbrains.annotations.NotNull;

public final class AutoJump extends AbstractModule {

    public AutoJump(@NotNull ModuleManager moduleManager) {
        super(moduleManager, EnumModuleType.MOVEMENT, "AutoJump", "Auto Jump");
    }

    @EventTarget
    public void onMotion(MotionUpdateEvent event) {
        if (event.isPre() && !event.isCancelled() && mc.world != null && mc.player != null
                && mc.player.onGround && mc.player.isEntityAlive() && !mc.player.isRiding()) {
            mc.player.jump();
        }
    }
}
