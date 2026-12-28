package cc.novoline.modules.move;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import net.minecraft.block.BlockLiquid;
import net.minecraft.util.BlockPos;
import org.checkerframework.checker.nullness.qual.NonNull;

public final class WaterWalk extends AbstractModule {

    /* properties */

    /* constructors */
    public WaterWalk(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "WaterWalk", "Water Walk", EnumModuleType.MOVEMENT, "");
    }

    /* methods */
    @EventTarget
    public void onPreUpdate(MotionUpdateEvent event) {
        if (mc.player != null && mc.world != null && event.getState() == MotionUpdateEvent.State.PRE) {
            if (!mc.player.movementInput().sneak() && mc.player.isInLiquid() && neededLevel(event.getX(), event.getY(), event.getZ())) {
                mc.player.motionY = 0.12;
            }
        }
    }

    private boolean neededLevel(double x, double y, double z) {
        if (mc.world == null) {
            return false;
        }

        net.minecraft.block.state.IBlockState state = mc.world.getBlockState(new BlockPos(x, y, z));
        return state.getBlock() instanceof BlockLiquid
                && state.getValue(BlockLiquid.LEVEL) < (isEnabled(Speed.class) ? 2 : 4);
    }
}
