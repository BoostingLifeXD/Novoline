package cc.novoline.modules.move;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.CollideWithBlockEvent;
import cc.novoline.events.events.LoadWorldEvent;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.events.events.SettingEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.configurations.property.object.StringProperty;
import net.minecraft.block.BlockLiquid;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import org.checkerframework.checker.nullness.qual.NonNull;

public final class WaterWalk extends AbstractModule {

    @Property("mode")
    private final StringProperty mode = PropertyFactory.createString("Legacy")
            .acceptableValues("Legacy", "Solid", "Bounce", "Dolphin");
    private int surfaceTicks;
    private boolean rising;

    /* constructors */
    public WaterWalk(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "WaterWalk", "Water Walk", EnumModuleType.MOVEMENT, "");
        Manager.put(new Setting("WW_MODE", "Mode", SettingType.COMBOBOX, this, mode));
    }

    private void resetSurface() {
        surfaceTicks = 0;
        rising = false;
    }

    @Override public void onDisable() { resetSurface(); }
    @EventTarget public void onWorld(LoadWorldEvent event) { resetSurface(); }
    @EventTarget public void onSetting(SettingEvent event) {
        if ("WW_MODE".equals(event.getSettingName())) resetSurface();
    }

    private boolean active() {
        return mc.player != null && mc.world != null && mc.player.movementInput() != null
                && !mc.player.movementInput().sneak() && !mc.player.isRiding();
    }

    @EventTarget
    public void onCollision(CollideWithBlockEvent event) {
        if (!mode.get().equals("Solid") || event.isCancelled() || !(event.getBlock() instanceof BlockLiquid)
                || !active() || mc.player.fallDistance > 3 || mc.player.isInLiquid()) return;
        BlockPos pos = event.getPos();
        if (mc.player.getEntityBoundingBox().minY >= pos.getY() + 1.0) {
            event.setBoundingBox(new AxisAlignedBB(pos.getX(), pos.getY(), pos.getZ(),
                    pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1));
        }
    }

    @EventTarget
    public void onPreUpdate(MotionUpdateEvent event) {
        if (!event.isPre() || event.isCancelled()) return;
        if (!active()) {
            resetSurface();
            return;
        }
        if (!mode.get().equals("Dolphin")) {
            if (mc.player.isInLiquid() && (!mode.get().equals("Legacy") || neededLevel(event.getX(), event.getY(), event.getZ()))) {
                mc.player.motionY = 0.12;
            }
            return;
        }
        if (mc.player.onGround || mc.player.isOnLadder()) resetSurface();
        if (mc.player.isInLiquid()) {
            BlockPos upper = new BlockPos(event.getX(), mc.player.getEntityBoundingBox().maxY - 1.0, event.getZ());
            if (mc.world.getBlockState(upper).getBlock() instanceof BlockLiquid) {
                resetSurface();
                if (!mc.player.movementInput().jump()) mc.player.motionY = 0.09;
            } else {
                rising = ++surfaceTicks == 4;
                mc.player.motionY = rising ? 0.5 : 0.13;
                if (rising) surfaceTicks = 0;
            }
        } else if (rising && mc.player.motionY > 0) {
            if (mc.player.motionY <= 0.1127) mc.player.motionY *= 1.267;
            mc.player.motionY += 0.05172;
        } else {
            resetSurface();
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
