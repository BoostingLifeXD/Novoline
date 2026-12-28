package cc.novoline.modules.move;

import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.IntProperty;
import org.jetbrains.annotations.NotNull;

import static cc.novoline.gui.screen.setting.Manager.put;
import static cc.novoline.modules.configurations.property.object.PropertyFactory.booleanFalse;
import static cc.novoline.modules.configurations.property.object.PropertyFactory.createInt;

/**
 * Keeps the player's sprint speed after attacking, ported from OpenMyau's
 * {@code myau.module.modules.KeepSprint}.
 * <p>
 * OpenMyau applies this with two mixins on {@code EntityPlayer#attackTargetEntityWithCurrentItem}:
 * one replaces the {@code 0.6} velocity multiplier, the other suppresses the
 * {@code setSprinting(false)} call. This port exposes the same knobs and lets
 * {@link net.minecraft.entity.player.EntityPlayer} query {@link #shouldKeepSprint()}
 * and {@link #getSpeedMultiplier()} directly.
 */
public final class KeepSprint extends AbstractModule {

    @Property("slowdown")
    private final IntProperty slowdown = createInt(0).minimum(0).maximum(100);

    @Property("ground-only")
    private final BooleanProperty groundOnly = booleanFalse();

    @Property("reach-only")
    private final BooleanProperty reachOnly = booleanFalse();

    public KeepSprint(@NotNull ModuleManager moduleManager) {
        super(moduleManager, "KeepSprint", "KeepSprint", EnumModuleType.MOVEMENT,
                "Keeps your sprint speed after attacking");
        put(new Setting("KS_SLOW", "Slowdown %", SettingType.SLIDER, this, slowdown, 5));
        put(new Setting("KS_GROUND", "Ground Only", SettingType.CHECKBOX, this, groundOnly));
        put(new Setting("KS_REACH", "Reach Only", SettingType.CHECKBOX, this, reachOnly));
    }

    /**
     * @return true when the player should keep their sprint after an attack,
     *         respecting the ground-only and reach-only filters.
     */
    public boolean shouldKeepSprint() {
        if (mc.player == null) {
            return false;
        }
        if (Boolean.TRUE.equals(groundOnly.get()) && !mc.player.onGround) {
            return false;
        }
        if (Boolean.TRUE.equals(reachOnly.get())) {
            if (mc.objectMouseOver == null || mc.objectMouseOver.hitVec == null) {
                return false;
            }
            if (mc.getRenderViewEntity() == null) {
                return false;
            }
            return mc.objectMouseOver.hitVec.distanceTo(
                    mc.getRenderViewEntity().getPositionEyes(1.0F)) > 3.0;
        }
        return true;
    }

    /**
     * Velocity multiplier applied after an attack. Vanilla uses {@code 0.6};
     * OpenMyau scales it to {@code 0.6 + 0.4 * (1 - slowdown / 100)}.
     */
    public double getSpeedMultiplier() {
        final Integer configuredSlowdown = slowdown.get();
        final int percentage = configuredSlowdown == null
                ? 0 : Math.max(0, Math.min(100, configuredSlowdown));
        return 0.6D + 0.4D * (1.0D - percentage / 100.0D);
    }

}
