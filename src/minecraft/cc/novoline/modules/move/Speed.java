package cc.novoline.modules.move;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.*;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.combat.KillAura;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.DoubleProperty;
import cc.novoline.modules.configurations.property.object.FloatProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.configurations.property.object.StringProperty;
import cc.novoline.utils.ServerUtils;
import cc.novoline.utils.Servers;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S27PacketExplosion;
import net.minecraft.potion.Potion;
import net.minecraft.util.MathHelper;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public final class Speed extends AbstractModule {

    /* fields */
    private boolean shouldBoost, expBoost;
    private boolean forcedJumpKey, forcedForwardKey;
    private double moveSpeed, lastDist, baseSpeed, boostSpeed;

    /* LowHop (Tenacity's Speed -> Watchdog -> Low Hop) */
    private float lowHopSpeed = 1.5F;
    private int lowHopAirTicks;

    @Property("mode")
    private final StringProperty Speed_mode = PropertyFactory.createString("Strafe").acceptableValues("Strafe", "NewNCP", "LowHop", "Motion");
    @Property("speed-amplifier")
    private final DoubleProperty speedAmplifier = PropertyFactory.createDouble(1.0).minimum(0.5).maximum(2.0);
    @Property("strafe-mode")
    private final StringProperty strafeMode = PropertyFactory.createString("Disabled").acceptableValues("Disabled", "Vanilla");


    @Property("lag-back")
    private final BooleanProperty lag_back = PropertyFactory.booleanFalse();
    @Property("timer-boost")
    private final BooleanProperty timerboost = PropertyFactory.booleanFalse();
    @Property("dmg-boost")
    private final BooleanProperty dmg_boost = PropertyFactory.booleanFalse();

    /* LowHop mode settings (Tenacity's Speed -> Watchdog -> Low Hop) */
    @Property("lowhop-timer")
    private final FloatProperty lowhop_timer = PropertyFactory.createFloat(1.0F).minimum(1.0F).maximum(5.0F);
    @Property("lowhop-auto-disable")
    private final BooleanProperty lowhop_auto_disable = PropertyFactory.booleanFalse();

    /* constructors @on */
    public Speed(ModuleManager moduleManager) {
        super(moduleManager, "Speed", "Speed", Keyboard.KEY_NONE, EnumModuleType.MOVEMENT, "Increases your in-game speed");
        Manager.put(new Setting("SPEED_LAG_CHECK", "Lagback check", SettingType.CHECKBOX, this, lag_back));
        Manager.put(new Setting("SPEED_TIMER_BOOST", "Timer Boost", SettingType.CHECKBOX, this, timerboost));
        Manager.put(new Setting("SPEED_BOOST", "Damage Boost", SettingType.CHECKBOX, this, dmg_boost));
        Manager.put(new Setting("SPEED_MODE", "Speed mode", SettingType.COMBOBOX, this, Speed_mode));
        Manager.put(new Setting("SPEED_AMPLIFIER", "Speed Amplifier", SettingType.SLIDER, this, speedAmplifier, 0.1,
                () -> Speed_mode.get().equals("Motion")));
        Manager.put(new Setting("SPEED_STRAFE_MODE", "Strafe Mode", SettingType.COMBOBOX, this, strafeMode,
                () -> Speed_mode.get().equals("Motion")));
        Manager.put(new Setting("SPEED_LOWHOP_TIMER", "LowHop Timer", SettingType.SLIDER, this, lowhop_timer, 0.1, () -> Speed_mode.get().equals("LowHop")));
        Manager.put(new Setting("SPEED_LOWHOP_AUTODISABLE", "Auto Disable", SettingType.CHECKBOX, this, lowhop_auto_disable, () -> Speed_mode.get().equals("LowHop")));
    }

    @EventTarget
    public void onJump(JumpEvent event) {
        if (mc.player == null) {
            return;
        }

        switch (Speed_mode.get()) {
            case "NewNCP": {
                if (mc.player.isMoving()) {
                    event.setCancelled(true);
                }
            }
            break;

        }
    }

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        if (Speed_mode.get().equals("Strafe")) {
            if (mc.player != null && mc.world != null && mc.gameSettings != null && mc.inGameHasFocus) {
                KeyBinding.setKeyBindState(mc.gameSettings.keyBindJump.getKeyCode(), true);
                KeyBinding.setKeyBindState(mc.gameSettings.keyBindForward.getKeyCode(), true);
                forcedJumpKey = true;
                forcedForwardKey = true;
            } else {
                restoreForcedKeys();
            }
        } else {
            restoreForcedKeys();
        }
        setSuffix(Speed_mode.get());
    }


    @EventTarget
    public void onUpdate(PlayerUpdateEvent event) {
        if (mc.player == null || mc.world == null) {
            return;
        }

        switch (Speed_mode.get()) {
            case "Strafe":
            case "NewNCP": {
                lastDist = mc.player.getLastTickDistance();
                baseSpeed = mc.player.getBaseMoveSpeed(0.16) * (mc.player.isInLiquid() ? 0.5 : mc.player.movementInput().sneak() && !isEnabled(FastSneak.class) ? 0.8 : 1.0);
            }
            break;
        }

    }
    @EventTarget
    public void onSetting(SettingEvent event) {
        if (event.getSettingName().equals("SPEED_MODE")) {
            if (!Speed_mode.get().equals("Strafe")) {
                restoreForcedKeys();
            }
            shouldBoost = false;
            expBoost = false;
            boostSpeed = 0.0D;
            moveSpeed = 0.0D;
            lastDist = 0.0D;
            lowHopAirTicks = 0;
            lowHopSpeed = 1.5F;
            mc.timer.timerSpeed = Speed_mode.get().equals("LowHop") ? lowhop_timer.get() : 1.0F;
        } else if (event.getSettingName().equals("SPEED_TIMER_BOOST") && !timerboost.get()
                && !Speed_mode.get().equals("LowHop")) {
            mc.timer.timerSpeed = 1.0F;
        }
    }

    @EventTarget
    public void onMotion(MotionUpdateEvent event) {
        if (mc.player == null || event.getState() != MotionUpdateEvent.State.PRE) {
            return;
        }

        switch (Speed_mode.get()) {
            case "Motion":
                if (event.isCancelled() || mc.world == null || !mc.player.isMoving() || mc.player.isRiding()) return;
                if (mc.player.onGround) {
                    mc.player.jump();
                    mc.player.setMotionAlongMoveYaw(mc.player.getBaseMoveSpeed(true, speedAmplifier.get() / 10.0) * 1.69);
                } else if (strafeMode.get().equals("Vanilla")) {
                    mc.player.setMotionAlongMoveYaw(Math.hypot(mc.player.motionX, mc.player.motionZ));
                }
                break;
            case "NewNCP" :{
                if (ServerUtils.isHypixel()) {
                    if (mc.player.getLastTickDistance() > 0) {
                        if (!isEnabled(Scaffold.class)) {
                            if (MathHelper.round(event.getY(), 3) % 1 % 0.125 == 0) {
                                event.setY(MathHelper.round(event.getY(), 3));
                                event.setOnGround(true);
                            }

                        } else if (mc.player.onGround) {
                            event.setY(event.getY() + 0.015625);
                        }
                    }
                }
                break;
            }
            case "LowHop": {
                // Tenacity's Speed applies its Timer setting every move event.
                mc.timer.timerSpeed = lowhop_timer.get();

                if (mc.player.isMoving() && mc.player.fallDistance < 1.0F && mc.player.onGround) {
                    mc.player.jump();
                }
                break;
            }
        }
    }

    private void setTimer(float speed) {
        if (timerboost.get()) {
            mc.timer.timerSpeed = mc.player.fallDistance > 2 ? 1.0F : speed;
        }
    }


    @EventTarget
    public void onMove(MoveEvent event) {
        if (mc.player == null || Speed_mode.get().equals("Motion")) {
            return;
        }

        if (Speed_mode.get().equals("LowHop")) {
            onLowHopMove(event);
            return;
        }

        if (mc.player.isMoving()) {
            if (mc.player.onGround) {
                setTimer(1.0F);
                event.setY(mc.player.motionY = mc.player.getBaseMotionY(isEnabled(Scaffold.class) ? 0.41999998688698 : 0.39999998688698));
                moveSpeed = baseSpeed * flightMagicCon1;

            } else if (shouldBoost) {
                setTimer(ServerUtils.serverIs(Servers.SW) || ServerUtils.serverIs(Servers.LOBBY) ? 1.0F : 0.9F);
                moveSpeed = lastDist - 0.819999 * (lastDist - baseSpeed);

            } else {
                setTimer(ServerUtils.serverIs(Servers.SW) || ServerUtils.serverIs(Servers.LOBBY) ? 1.2F : 1.1F);
                moveSpeed = bunnyDivFriction > 0.0D
                        ? lastDist - lastDist / bunnyDivFriction : baseSpeed;
            }

            if (dmg_boost.get() && expBoost && !mc.player.isPotionActive(Potion.poison) && !mc.player.isBurning()) {
                moveSpeed += boostSpeed;
                expBoost = false;
            }

            event.setMoveSpeed(Math.max(moveSpeed, baseSpeed));
            shouldBoost = mc.player.onGround;
        } else {
            setTimer(1.0F);
        }
    }

    /**
     * Tenacity's Low Hop: count the air ticks and cut the jump short at tick 5.
     */
    private void onLowHopMove(MoveEvent event) {
        if (!mc.player.isMoving()) {
            return;
        }

        if (mc.player.onGround) {
            lowHopAirTicks = 0;
        } else {
            lowHopAirTicks++;
        }

        if (lowHopAirTicks == 5) {
            event.setY(mc.player.motionY = -0.19D);
        }

        // Tenacity's Speed ends MoveEvent with TargetStrafe.strafe(e); the target
        // project routes that through MoveEvent#setMoveSpeed, so flip the move
        // event over to the circle-strafe when TargetStrafe asks for it.
        if (isLowHopTargetStrafeActive()) {
            event.setMoveSpeed(mc.player.getSpeed());
        }
    }

    /**
     * @return whether TargetStrafe wants the low hop move to circle the target.
     */
    private boolean isLowHopTargetStrafeActive() {
        final TargetStrafe targetStrafe = getModule(TargetStrafe.class);
        final KillAura killAura = getModule(KillAura.class);

        return targetStrafe != null && killAura != null && targetStrafe.isEnabled() && killAura.isEnabled()
                && killAura.getTarget() != null && killAura.shouldAttack()
                && targetStrafe.shouldTarget();
    }

    /**
     * Tenacity applies its low hop acceleration in MoveUpdate; {@link StrafeEvent}
     * is the equivalent hook here (fired from {@code Entity#moveFlying}).
     */
    @EventTarget
    public void onStrafe(StrafeEvent event) {
        if (!Speed_mode.get().equals("LowHop")) {
            return;
        }
        if (mc.player == null || mc.player.fallDistance >= 1.0F || mc.player.isPotionActive(Potion.jump)) {
            return;
        }

        if (!mc.player.isMoving()) {
            event.setFriction(0.0F);
            mc.player.motionX = 0.0D;
            mc.player.motionZ = 0.0D;
            return;
        }

        if (mc.player.onGround) {
            lowHopSpeed = 1.5F;
        }

        lowHopSpeed -= 0.025F;

        final double hopMoveSpeed = mc.player.getBaseMoveSpeed() * lowHopSpeed;
        final float strafeMotion = 0.55F;
        final float remainder = 1.0F - strafeMotion;

        if (mc.player.onGround) {
            setLowHopMotionSpeed(hopMoveSpeed);
        } else {
            mc.player.motionX *= strafeMotion * 0.91F;
            mc.player.motionZ *= strafeMotion * 0.91F;
            event.setFriction((float) (hopMoveSpeed * remainder));
        }
    }

    /**
     * Same direction maths as Tenacity's {@code MovementUtils.setSpeed(double)}.
     */
    private void setLowHopMotionSpeed(double moveSpeed) {
        final net.minecraft.util.MovementInput input = mc.player.movementInput();
        double forward = input.getMoveForward();
        double strafe = input.getMoveStrafe();
        double yaw = mc.player.rotationYaw;

        if (forward != 0.0D) {
            if (strafe > 0.0D) {
                yaw += forward > 0.0D ? -45.0D : 45.0D;
            } else if (strafe < 0.0D) {
                yaw += forward > 0.0D ? 45.0D : -45.0D;
            }

            strafe = 0.0D;
            forward = forward > 0.0D ? 1.0D : -1.0D;
        }

        if (strafe > 0.0D) {
            strafe = 1.0D;
        } else if (strafe < 0.0D) {
            strafe = -1.0D;
        }

        final double mx = Math.cos(Math.toRadians(yaw + 90.0D));
        final double mz = Math.sin(Math.toRadians(yaw + 90.0D));
        mc.player.motionX = forward * moveSpeed * mx + strafe * moveSpeed * mz;
        mc.player.motionZ = forward * moveSpeed * mz - strafe * moveSpeed * mx;
    }

    @EventTarget
    public void onReceive(PacketEvent event) {
        if (event.getState() == PacketEvent.State.INCOMING) {
            if (lag_back.get() && event.getPacket() instanceof S08PacketPlayerPosLook) {
                checkModule(getClass());
            }

            if (Speed_mode.get().equals("LowHop") && lowhop_auto_disable.get()
                    && event.getPacket() instanceof S08PacketPlayerPosLook) {
                checkModule(getClass());
            }

            if (mc.player != null && event.getPacket() instanceof S27PacketExplosion) {
                S27PacketExplosion explosion = (S27PacketExplosion) event.getPacket();

                if (explosion.getAffectedBlockPositions().isEmpty()) {
                    boostSpeed = Math.hypot(mc.player.motionX + explosion.getMotionX() / 8500, mc.player.motionZ + explosion.getMotionZ() / 8500);
                    expBoost = true;
                }
            }
        }
    }

    @Override
    public void onEnable() {
        checkModule(Flight.class);
        //novoline.getNotificationManager().pop("Enabled Speed.", NotificationType.SUCCESS);
        shouldBoost = false;
        expBoost = false;
        boostSpeed = 0.0D;
        lastDist = 0.0D;
        baseSpeed = 0.0D;
        lowHopSpeed = 1.5F;
        lowHopAirTicks = 0;
        forcedJumpKey = false;
        forcedForwardKey = false;
        if (mc.player != null && mc.world != null) {
            baseSpeed = mc.player.getBaseMoveSpeed(0.16) * (mc.player.isInLiquid() ? 0.5 : mc.player.movementInput().sneak() && !isEnabled(FastSneak.class) ? 0.8 : 1.0);
            moveSpeed = baseSpeed;
            mc.player.resetLastTickDistance();
        }

    }

    @Override
    public void onDisable() {
        mc.timer.timerSpeed = 1.0F;
        restoreForcedKeys();
        shouldBoost = false;
        expBoost = false;
        boostSpeed = 0.0D;
        moveSpeed = 0.0D;
        lastDist = 0.0D;
        baseSpeed = 0.0D;
        lowHopSpeed = 1.5F;
        lowHopAirTicks = 0;
        //novoline.getNotificationManager().pop("Disabled Speed.", NotificationType.ERROR);
    }

    private void restoreForcedKeys() {
        if (mc.gameSettings == null) {
            forcedJumpKey = false;
            forcedForwardKey = false;
            return;
        }

        if (forcedJumpKey) {
            restoreKey(mc.gameSettings.keyBindJump);
            forcedJumpKey = false;
        }
        if (forcedForwardKey) {
            restoreKey(mc.gameSettings.keyBindForward);
            forcedForwardKey = false;
        }
    }

    private void restoreKey(KeyBinding keyBinding) {
        final int keyCode = keyBinding.getKeyCode();
        final boolean physicallyDown = keyCode < 0
                ? Mouse.isButtonDown(keyCode + 100)
                : keyCode > 0 && Keyboard.isKeyDown(keyCode);
        KeyBinding.setKeyBindState(keyCode, physicallyDown);
    }
}
