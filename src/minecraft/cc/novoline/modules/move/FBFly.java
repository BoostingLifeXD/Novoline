package cc.novoline.modules.move;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.LoadWorldEvent;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.events.events.PlayerUpdateEvent;
import cc.novoline.events.events.Render2DEvent;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.DoubleProperty;
import cc.novoline.modules.configurations.property.object.IntProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.configurations.property.object.StringProperty;
import cc.novoline.utils.notifications.NotificationType;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.network.play.server.S27PacketExplosion;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.potion.Potion;
import org.checkerframework.checker.nullness.qual.NonNull;

import static cc.novoline.modules.EnumModuleType.MOVEMENT;

/**
 * Fireball flight ("FBFly"), ported from the Raven B4 script {@code FBFly.java}.
 * <p>
 * Throws a fireball at your feet and rides the explosion for a burst of upward
 * momentum, then applies a per-tick vertical curve depending on the selected mode.
 */
public final class FBFly extends AbstractModule {

    @Property("mode")
    private final StringProperty mode = PropertyFactory.createString("Boost")
            .acceptableValues("Boost", "Float", "Dynamic", "Jump");

    @Property("horizontal-boost")
    private final DoubleProperty horizontalBoost = PropertyFactory.createDouble(1.85D).minimum(1D).maximum(2D);

    @Property("wait-ticks")
    private final IntProperty waitTicks = PropertyFactory.createInt(7).minimum(1).maximum(30);

    @Property("rotate-ticks")
    private final IntProperty rotateTicks = PropertyFactory.createInt(7).minimum(1).maximum(10);

    @Property("old-slot-delay")
    private final IntProperty oldSlotDelay = PropertyFactory.createInt(4).minimum(1).maximum(10);

    @Property("allow-strafe")
    private final BooleanProperty allowStrafe = PropertyFactory.booleanFalse();

    @Property("extra-motion")
    private final BooleanProperty extraMotion = PropertyFactory.booleanFalse();

    @Property("invert-yaw")
    private final BooleanProperty invertYaw = PropertyFactory.booleanFalse();

    @Property("stop-movement")
    private final BooleanProperty stopMovement = PropertyFactory.booleanFalse();

    @Property("spoof-item")
    private final BooleanProperty spoofItem = PropertyFactory.booleanFalse();

    @Property("hide-explosion")
    private final BooleanProperty hideExplosion = PropertyFactory.booleanFalse();

    @Property("render-hud")
    private final BooleanProperty renderHud = PropertyFactory.booleanFalse();

    private static final double NEARBY_DISTANCE_SQ = 4 * 4;
    private EntityPlayerSP owner;
    private int oldSlot = -1, chargeSlot = -1, enabledTicks, ticks, swapDelayTicks;
    private boolean slotSpoofed, thrown, explosion, velocity, launched, curveActive;

    public FBFly(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "FBFly", "FBFly", MOVEMENT, "Fireball boost flight");

        Manager.put(new Setting("FBF_MODE", "Mode", SettingType.COMBOBOX, this, mode));
        Manager.put(new Setting("FBF_BOOST", "Horizontal Boost", SettingType.SLIDER, this, horizontalBoost, 0.05));
        Manager.put(new Setting("FBF_WAIT", "Wait Ticks", SettingType.SLIDER, this, waitTicks, 1));
        Manager.put(new Setting("FBF_ROT", "Rotate Ticks", SettingType.SLIDER, this, rotateTicks, 1));
        Manager.put(new Setting("FBF_DELAY", "Old Slot Delay", SettingType.SLIDER, this, oldSlotDelay, 1));
        Manager.put(new Setting("FBF_STRAFE", "Allow Strafe", SettingType.CHECKBOX, this, allowStrafe));
        Manager.put(new Setting("FBF_EXTRA", "Extra Motion", SettingType.CHECKBOX, this, extraMotion));
        Manager.put(new Setting("FBF_INVERT", "Invert Yaw", SettingType.CHECKBOX, this, invertYaw));
        Manager.put(new Setting("FBF_STOP", "Stop Movement", SettingType.CHECKBOX, this, stopMovement));
        Manager.put(new Setting("FBF_SPOOF", "Spoof Item", SettingType.CHECKBOX, this, spoofItem));
        Manager.put(new Setting("FBF_HIDE", "Hide Explosion", SettingType.CHECKBOX, this, hideExplosion));
        Manager.put(new Setting("FBF_HUD", "Render HUD", SettingType.CHECKBOX, this, renderHud));
    }

    @Override
    public void onEnable() {
        owner = mc.player;
        if (!activePlayer() || !owner.onGround) {
            disable();
            return;
        }
        if (stopMovement.get()) {
            owner.motionX = 0;
            owner.motionZ = 0;
        }
    }

    private boolean activePlayer() {
        return owner != null && owner == mc.player && mc.world != null && owner.inventory != null
                && owner.connection != null && !owner.isDead;
    }

    private void restoreSlot() {
        if (oldSlot < 0 || oldSlot >= 9 || owner == null || owner != mc.player || owner.inventory == null) {
            return;
        }
        int previous = oldSlot;
        oldSlot = -1;
        if (slotSpoofed) {
            if (owner.connection != null && mc.world != null) {
                sendPacketNoEvent(new C09PacketHeldItemChange(owner.inventory.currentItem));
            }
        } else if (owner.inventory.currentItem == chargeSlot) {
            // A manual slot change belongs to the user.
            owner.inventory.currentItem = previous;
        }
    }

    @Override
    public void onDisable() {
        try {
            restoreSlot();
        } finally {
            owner = null;
            oldSlot = chargeSlot = -1;
            enabledTicks = ticks = swapDelayTicks = 0;
            slotSpoofed = thrown = explosion = velocity = launched = curveActive = false;
        }
    }

    @EventTarget
    public void onWorldChange(LoadWorldEvent event) {
        disable();
    }

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        // Motion events stop on disconnect.
        if (!activePlayer()) {
            disable();
        }
    }

    @EventTarget
    public synchronized void onPacket(PacketEvent event) {
        if (event.getState() != PacketEvent.State.INCOMING || event.isCancelled() || !activePlayer()) {
            return;
        }
        if (event.getPacket() instanceof S08PacketPlayerPosLook) {
            novoline.getNotificationManager().pop("FBFly", "Received setback, disabling", NotificationType.ERROR);
            disable();
            return;
        }
        if (!thrown || ticks > 0) {
            return;
        }
        if (event.getPacket() instanceof S12PacketEntityVelocity) {
            if (((S12PacketEntityVelocity) event.getPacket()).getEntityID() == owner.getEntityID()) {
                velocity = true;
            }
        } else if (event.getPacket() instanceof S27PacketExplosion) {
            S27PacketExplosion packet = (S27PacketExplosion) event.getPacket();
            if (owner.getDistanceSq(packet.getX(), packet.getY(), packet.getZ()) > NEARBY_DISTANCE_SQ) {
                return;
            }
            explosion = true;
            // Only suppress cosmetic effects. Block updates and player motion must still be applied.
            if (hideExplosion.get() && packet.getAffectedBlockPositions() != null
                    && packet.getAffectedBlockPositions().isEmpty() && packet.getMotionX() == 0
                    && packet.getMotionY() == 0 && packet.getMotionZ() == 0) {
                event.setCancelled(true);
            }
        } else if (hideExplosion.get() && event.getPacket() instanceof S29PacketSoundEffect) {
            S29PacketSoundEffect sound = (S29PacketSoundEffect) event.getPacket();
            if ("random.explode".equals(sound.getSoundName())
                    && owner.getDistanceSq(sound.getX(), sound.getY(), sound.getZ()) <= NEARBY_DISTANCE_SQ) {
                event.setCancelled(true);
            }
        }
    }

    private static boolean isCharge(ItemStack stack) {
        return stack != null && stack.stackSize > 0 && stack.getItem() == Items.fire_charge;
    }

    @EventTarget
    public synchronized void onMotion(MotionUpdateEvent event) {
        if (!event.isPre() || event.isCancelled() || !activePlayer()) {
            return;
        }
        if (++enabledTicks >= 100) {
            disable();
            return;
        }
        if (ticks <= 30 && allowStrafe.get()) {
            setSpeed(getSpeed());
        }

        // Look down while throwing the fireball.
        if (enabledTicks <= rotateTicks.get() && ticks == 0) {
            if (!stopMovement.get()) {
                if (invertYaw.get()) {
                    event.setYaw(mc.player.rotationYaw - 180F);
                }
                event.setPitch(90F);
            } else {
                event.setYaw(mc.player.rotationYaw - 180F);
                event.setPitch(64F);
            }
        }

        // Find and equip the fire charge.
        if (enabledTicks == 1) {
            for (int i = 0; i < 9; i++) {
                if (isCharge(owner.inventory.getStackInSlot(i))) {
                    chargeSlot = i;
                    oldSlot = owner.inventory.currentItem;
                    slotSpoofed = spoofItem.get();
                    if (slotSpoofed) {
                        sendPacketNoEvent(new C09PacketHeldItemChange(i));
                    } else {
                        owner.inventory.currentItem = i;
                    }
                    if (mode.get().equals("Jump") && owner.onGround) {
                        owner.jump();
                    }
                    return;
                }
            }
            novoline.getNotificationManager().pop("FBFly", "Fireball not found", NotificationType.ERROR);
            disable();
            return;
        }

        if (!thrown) {
            ItemStack charge = owner.inventory.getStackInSlot(chargeSlot);
            if (!isCharge(charge) || owner.inventory.currentItem != (slotSpoofed ? oldSlot : chargeSlot)) {
                disable();
                return;
            }
            sendPacketNoEvent(new C08PacketPlayerBlockPlacement(charge));
            thrown = true;
        }
        if (oldSlot >= 0 && ++swapDelayTicks >= oldSlotDelay.get()) {
            restoreSlot();
        }

        if (!launched && explosion && velocity && owner.hurtTime != 0) {
            launched = true;
            curveActive = true;
            if (owner.isMoving()) {
                setSpeed(mode.get().equals("Jump") ? 1.6D : horizontalBoost.get());
            }
        }
    }

    @EventTarget
    public synchronized void onUpdate(PlayerUpdateEvent event) {
        if (!activePlayer()) {
            return;
        }
        if (launched && owner.onGround && enabledTicks > 10) {
            disable();
            return;
        }
        if (!curveActive) {
            return;
        }
        ticks++;
        final String m = mode.get();
        if (m.equals("Float")) {
            applyFloat(ticks, waitTicks.get());
        } else if (m.equals("Dynamic")) {
            applyDynamic(ticks);
        } else if (m.equals("Jump")) {
            if (ticks <= 28) {
                owner.motionY = 0.85D - ticks * 0.016D;
            } else if (ticks >= 35) {
                curveActive = false;
            }
        }
    }

    private void applyFloat(int t, int wait) {
        if (t <= wait && !mc.gameSettings.keyBindJump.isKeyDown()) {
            mc.player.motionY = 0.49D;
        } else if (t > wait && t < 30 && !mc.gameSettings.keyBindJump.isKeyDown()) {
            mc.player.motionY = 0.01D;
        } else if (mc.gameSettings.keyBindJump.isKeyDown()) {
            mc.player.motionY = t < 2 ? 0.94D : t < 5 ? 0.9D : t < 13 ? 0.72D : t < 15 ? 0.65D
                    : t < 20 ? 0.5D : t < 25 ? 0.35D : t < 30 ? 0.25D : t < 32 ? 0.20D
                    : t < 34 ? 0.15D : t < 38 ? 0.10D : mc.player.motionY;
        }
    }

    private void applyDynamic(int t) {
        if (!mc.player.onGround && t > 30 && extraMotion.get()) {
            mc.player.motionY += 0.016D;
        }
        if (t < 5) {
            mc.player.motionY = dyn(t, 0.7D);
        } else if (t < 8) {
            mc.player.motionY = dyn(t, 0.65D);
        } else if (t < 10) {
            mc.player.motionY = dyn(t, 0.6D);
        } else if (t < 13) {
            mc.player.motionY = dyn(t, 0.55D);
        } else if (t < 15) {
            mc.player.motionY = dyn(t, 0.5D);
        } else if (t < 18) {
            mc.player.motionY = dyn(t, 0.45D);
        } else if (t < 20) {
            mc.player.motionY = dyn(t, 0.4D);
        } else if (t < 25) {
            mc.player.motionY = dyn(t, 0.3D);
        } else if (t < 27) {
            mc.player.motionY = dyn(t, 0.2D);
        } else if (t < 28) {
            mc.player.motionY = dyn(t, 0.15D);
        } else if (t < 30) {
            mc.player.motionY = dyn(t, 0.1D);
        } else if (t >= 35) {
            curveActive = false;
        }
    }

    /** Applies the speed-potion scaling the original script uses per tick range. */
    private double dyn(int t, double base) {
        final int speedLevel = speedLevel();
        if (speedLevel == 0) {
            return base;
        }
        if (speedLevel == 2) {
            return base * 0.85D;
        }
        return base * 1.1D;
    }

    private int speedLevel() {
        if (mc.player.isPotionActive(Potion.moveSpeed)) {
            return mc.player.getActivePotionEffect(Potion.moveSpeed).getAmplifier() + 1;
        }
        return 0;
    }

    private double getSpeed() {
        return Math.hypot(mc.player.motionX, mc.player.motionZ);
    }

    private void setSpeed(double speed) {
        final double forward = mc.player.movementInput().getMoveForward();
        final double strafe = mc.player.movementInput().getMoveStrafe();

        if (forward == 0 && strafe == 0) {
            return;
        }
        final double rad = Math.toRadians(mc.player.rotationYaw);
        final double mx = Math.cos(rad - Math.PI / 2);
        final double mz = Math.sin(rad - Math.PI / 2);
        mc.player.motionX = (forward * mx + strafe * mz) * speed;
        mc.player.motionZ = (forward * mz - strafe * mx) * speed;
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        if (!renderHud.get() || ticks <= 0 || mode.get().equals("Boost")) {
            return;
        }
        final ScaledResolution res = event.getResolution();
        final String text = Math.min(100, ticks * 100 / 30) + "%";
        final int width = mc.fontRendererCrack.getStringWidth(text);
        mc.fontRendererCrack.drawString(text,
                res.getScaledWidth() / 2F - width / 2F,
                res.getScaledHeight() / 2F + 8,
                0xFF00FFFF, true);
    }

}
