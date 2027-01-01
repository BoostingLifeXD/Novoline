package cc.novoline.modules.move;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.*;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.FloatProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.configurations.property.object.StringProperty;
import cc.novoline.modules.exploits.Disabler;
import cc.novoline.utils.notifications.NotificationType;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.init.Items;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C03PacketPlayer.C06PacketPlayerPosLook;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.opengl.GL11;

public class LongJump extends AbstractModule {

    /* settings */

    @Property("mode")
    private final StringProperty mode = PropertyFactory.createString("BowJump").acceptableValues("BowJump", "Hypixel", "OldNCPDamage");

    @Property("autism")
    private final BooleanProperty autism = PropertyFactory.booleanTrue();

    @Property("visual-airwalk")
    private final BooleanProperty visualAirwalk = PropertyFactory.booleanFalse();

    @Property("view-bobbing")
    private final BooleanProperty viewBobbing = PropertyFactory.booleanFalse();

    @Property("auto-disable")
    private final BooleanProperty autoDisable = PropertyFactory.booleanTrue();

    /* OldNCPDamage (FDPClient port) settings */

    @Property("oldncp-mode")
    private final StringProperty oldNcpMode = PropertyFactory.createString("Normal").acceptableValues("Normal", "OldHypixel");

    @Property("oldncp-boost-speed")
    private final FloatProperty oldNcpBoostSpeed = PropertyFactory.createFloat(1.2F).minimum(1.0F).maximum(2.0F);

    @Property("oldncp-boost")
    private final FloatProperty oldNcpBoost = PropertyFactory.createFloat(4.25F).minimum(1.0F).maximum(10.0F);

    @Property("oldncp-instant")
    private final BooleanProperty oldNcpInstant = PropertyFactory.booleanFalse();

    public LongJump(@NotNull ModuleManager novoline) {
        super(novoline, EnumModuleType.MOVEMENT, "LongJump", "Long Jump");
        Manager.put(new Setting("LJ_MODE", "Mode", SettingType.COMBOBOX, this, this.mode));
        Manager.put(new Setting("LJ_AUTISM", "Autism", SettingType.CHECKBOX, this, this.autism,
                () -> this.mode.get().equals("Hypixel")));
        Manager.put(new Setting("LJ_VISUAL_AIRWALK", "Airwalk", SettingType.CHECKBOX, this, this.visualAirwalk,
                () -> this.mode.get().equals("Hypixel")));
        Manager.put(new Setting("LJ_VIEW_BOBBING", "View Bobbing", SettingType.CHECKBOX, this, this.viewBobbing,
                () -> this.mode.get().equals("Hypixel") && (this.autism.get() || this.visualAirwalk.get())));
        Manager.put(new Setting("LJ_AUTO_DISABLE", "Auto Disable", SettingType.CHECKBOX, this, this.autoDisable,
                () -> this.mode.get().equals("Hypixel") || this.mode.get().equals("OldNCPDamage")));
        Manager.put(new Setting("LJ_OLDNCP_MODE", "OldNCP Mode", SettingType.COMBOBOX, this, this.oldNcpMode,
                () -> this.mode.get().equals("OldNCPDamage")));
        Manager.put(new Setting("LJ_OLDNCP_BOOST_SPEED", "OldNCP BoostSpeed", SettingType.SLIDER, this, this.oldNcpBoostSpeed,
                0.01, () -> this.mode.get().equals("OldNCPDamage") && this.oldNcpMode.get().equals("OldHypixel")));
        Manager.put(new Setting("LJ_OLDNCP_BOOST", "OldNCP Boost", SettingType.SLIDER, this, this.oldNcpBoost,
                0.01, () -> this.mode.get().equals("OldNCPDamage") && this.oldNcpMode.get().equals("Normal")));
        Manager.put(new Setting("LJ_OLDNCP_INSTANT", "Instant Damage", SettingType.CHECKBOX, this, this.oldNcpInstant,
                () -> this.mode.get().equals("OldNCPDamage")));
    }

    /* BowJump state */

    private int tick;
    private boolean shouldBoost, wait;
    private double lastDist, baseSpeed, moveSpeed;

    /* Hypixel (OpenNovoline) state */

    private boolean launched;
    private float jumpYaw;
    private int boostJumps;
    private double startY;
    private boolean falling;
    private int velocityCountdown;
    private boolean boostJumpsDone;
    private boolean readyToLaunch;
    private boolean sprintStarted;
    private long stopwatchStart = System.nanoTime();

    /* OldNCPDamage (FDPClient port) state */

    /** The jump arc used to make the server register fall damage while sneaking off a ledge. */
    private static final double[] OLD_NCP_JUMP_Y = {
            0.0D, 0.41999998688698D, 0.7531999805212D, 1.00133597911214D, 1.16610926093821D,
            1.24918707874468D, 1.24918707874468D, 1.1707870772188D, 1.0155550727022D,
            0.78502770378924D, 0.4807108763317D, 0.10408037809304D
    };

    /** How many C03 packets make up one jump arc; the damage ritual repeats it 3 times. */
    private static final int OLD_NCP_DAMAGE_PACKETS = OLD_NCP_JUMP_Y.length;

    private double oldNcpX, oldNcpY, oldNcpZ;
    private int oldNcpBalance;
    private boolean oldNcpDamaged;
    private boolean oldNcpHasJumped;
    private boolean bowSlotSpoofed;
    private int bowRestoreSlot = -1;
    private float previousJumpMovementFactor;
    private boolean restoreJumpMovementFactor;
    private EntityPlayerSP owner;
    private WorldClient world;

    private boolean currentPlayer() {
        return owner != null && owner == mc.player && world != null && world == mc.world && !owner.isDead;
    }
    private float oldNcpSpeed;
    private int oldNcpAirTick;

    private int bowSlot() {
        return mc.player.getSlotByItem(Items.bow);
    }

    private boolean isHypixel() {
        return this.mode.get().equals("Hypixel");
    }

    private boolean isOldNcp() {
        return this.mode.get().equals("OldNCPDamage");
    }

    @Override
    public void onEnable() {
        tick = 0;
        shouldBoost = false;
        wait = false;
        lastDist = 0;
        baseSpeed = 0;
        moveSpeed = 0;
        sprintStarted = false;
        bowSlotSpoofed = false;
        bowRestoreSlot = -1;

        owner = mc.player;
        world = mc.world;
        if (!currentPlayer()) {
            disableWithWarning("Enable this while in a world!", 4000);
            return;
        }

        if (isHypixel()) {
            final Disabler disabler = getModule(Disabler.class);

            this.stopwatchStart = System.nanoTime();
            setSuffix("Hypixel");

            if (disabler.isEnabled() && disabler.isEnabled2()) {
                this.jumpYaw = mc.player.rotationYaw;
                this.startY = mc.player.posY;
                this.velocityCountdown = 0;
                this.boostJumps = 0;
                this.launched = false;
                this.falling = false;
                this.readyToLaunch = false;
                this.boostJumpsDone = true;

                if (mc.player.isMoving() && mc.player.onGround) {
                    sendPacketNoEvent(new C0BPacketEntityAction(mc.player, C0BPacketEntityAction.Action.START_SPRINTING));
                    this.sprintStarted = true;
                } else {
                    disableWithWarning("To turn on the module you should move and be on the ground", 4000);
                }
            } else {
                disableWithWarning("You need to enabled Disabler module and Ping Spoof option in it to use HYPIXEL mode", 4000);
            }
            return;
        }

        if (isOldNcp()) {
            setSuffix("OldNCPDamage");
            oldNcpHasJumped = false;
            oldNcpDamaged = false;
            oldNcpBalance = this.oldNcpInstant.get() ? OLD_NCP_DAMAGE_PACKETS * 3 : 0;
            oldNcpAirTick = 0;
            previousJumpMovementFactor = mc.player.jumpMovementFactor;
            restoreJumpMovementFactor = true;

            oldNcpX = mc.player.posX;
            oldNcpY = mc.player.posY;
            oldNcpZ = mc.player.posZ;
            oldNcpSpeed = this.oldNcpBoostSpeed.get();

            // FDPClient's sendLegacyWarning(): this bypass targets an outdated NCP.
            novoline.getNotificationManager().pop(getDisplayName(),
                    "This bypass is for an outdated anti cheat version!", NotificationType.WARNING);

            if (!this.oldNcpInstant.get()) {
                novoline.getNotificationManager().pop(getDisplayName(), "Waiting for damage...", NotificationType.WARNING);
            }
            return;
        }

        if (bowSlot() < 0 || bowSlot() >= 9 || !mc.player.inventory.hasItem(Items.arrow)) {
            novoline.getNotificationManager().pop(getDisplayName(), "You need bow in your hotbar and arrows", NotificationType.WARNING);
            toggle();
            return;

        }
        //novoline.getNotificationManager().pop("Enabled LongJump.", NotificationType.SUCCESS);
        wait = true;
        setSuffix("BowJump");
        checkModule(Speed.class, Scaffold.class, Flight.class);
    }

    @Override
    public void onDisable() {
        tick = 0;

        if (bowSlotSpoofed && bowRestoreSlot >= 0 && bowRestoreSlot < 9 && currentPlayer() && owner.connection != null) {
            sendPacketNoEvent(new C09PacketHeldItemChange(bowRestoreSlot));
        }
        bowSlotSpoofed = false;
        bowRestoreSlot = -1;

        if (this.sprintStarted && currentPlayer() && owner.connection != null) {
            sendPacketNoEvent(new C0BPacketEntityAction(mc.player, C0BPacketEntityAction.Action.STOP_SPRINTING));
            if (mc.player.onGround) {
                mc.player.multiplyMotion(0.0D);
            }
        }
        this.sprintStarted = false;
        this.launched = false;
        this.readyToLaunch = false;
        this.boostJumps = 0;
        this.boostJumpsDone = true;
        this.falling = false;
        this.velocityCountdown = 0;
        this.jumpYaw = 0.0F;
        this.startY = 0.0D;

        if (restoreJumpMovementFactor && owner != null) {
            owner.jumpMovementFactor = previousJumpMovementFactor;
        }
        restoreJumpMovementFactor = false;
        owner = null;
        world = null;

        oldNcpDamaged = false;
        oldNcpHasJumped = false;
        oldNcpBalance = 0;
        oldNcpAirTick = 0;
        oldNcpX = 0.0D;
        oldNcpY = 0.0D;
        oldNcpZ = 0.0D;
        oldNcpSpeed = 0.0F;
        wait = false;
        shouldBoost = false;
        moveSpeed = 0;
        lastDist = 0;
        baseSpeed = 0;

        novoline.getNotificationManager().pop("Disabled LongJump.", NotificationType.ERROR);
    }

    /** OpenNovoline's {@code Module#disableWithWarning}. */
    private void disableWithWarning(String message, int delay) {
        if (isEnabled()) {
            setEnabled(false);
            novoline.getNotificationManager().pop(getDisplayName(), message, delay, NotificationType.WARNING);
        }
    }

    @EventTarget
    public void onSetting(SettingEvent event) {
        final String settingName = event.getSettingName();
        final boolean restartOldNcp = isOldNcp()
                && ("LJ_OLDNCP_MODE".equals(settingName) || "LJ_OLDNCP_INSTANT".equals(settingName));
        if (isEnabled() && ("LJ_MODE".equals(settingName) || restartOldNcp)) {
            // Each mode initializes different state and may own different player resources.
            setEnabled(false);
            setEnabled(true);
        }
    }

    @EventTarget
    public void onLoadWorld(LoadWorldEvent event) {
        if (isEnabled()) {
            disableWithWarning("Disabled after world change", 4000);
        }
    }

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        if (!currentPlayer()) {
            disable();
            return;
        }
        setSuffix(isHypixel() ? "Hypixel" : isOldNcp() ? "OldNCPDamage" : "BowJump");
        if (tick < 36) {
            tick++;
        }
    }

    @EventTarget
    public void onUpdate(PlayerUpdateEvent event) {
        if (!currentPlayer()) {
            disable();
            return;
        }

        if (!mc.player.isEntityAlive()) {
            setEnabled(false);
            return;
        }

        if (isOldNcp()) {
            onOldNcpUpdate();
            return;
        }

        if (isHypixel()) {
            if (mc.player.motionY < 0 && !this.boostJumpsDone) {
                this.falling = true;
            }

            if (this.falling && this.velocityCountdown > 0) {
                this.velocityCountdown--;
            }
            return;
        }

        lastDist = mc.player.getLastTickDistance();
        baseSpeed = mc.player.getBaseMoveSpeed(0.16);

        if (mc.player.hurtResistantTime == 19) {
            wait = false;
        }
    }

    /**
     * FDPClient's {@code OldNCPDamage#onUpdate} plus the shared LongJump
     * update handling it relies on (airTick).
     */
    private void onOldNcpUpdate() {
        if (mc.player == null) {
            return;
        }

        if (!mc.player.onGround) {
            oldNcpAirTick++;
        } else {
            if (oldNcpAirTick > 1 && this.autoDisable.get()) {
                setEnabled(false);
                return;
            } else if (!this.autoDisable.get()) {
                oldNcpAirTick = 0;
            }
        }

        if (!oldNcpDamaged) {
            mc.player.setPosition(oldNcpX, oldNcpY, oldNcpZ);
            mc.player.onGround = false;
            mc.player.motionY = 0.0D;
            mc.player.motionX = 0.0D;
            mc.player.motionZ = 0.0D;
            mc.player.jumpMovementFactor = 0.0F;

            if (oldNcpBalance >= OLD_NCP_DAMAGE_PACKETS * 3) {
                for (int repeat = 0; repeat < 3; repeat++) {
                    for (double offset : OLD_NCP_JUMP_Y) {
                        sendPacketNoEvent(new C03PacketPlayer.C04PacketPlayerPosition(
                                oldNcpX, oldNcpY + offset, oldNcpZ, false));
                    }
                }

                sendPacketNoEvent(new C03PacketPlayer.C04PacketPlayerPosition(oldNcpX, oldNcpY, oldNcpZ, true));
                if (restoreJumpMovementFactor) {
                    mc.player.jumpMovementFactor = previousJumpMovementFactor;
                    restoreJumpMovementFactor = false;
                }
                oldNcpDamaged = true;
                mc.player.onGround = true;
                oldNcpAirTick = 0;
            }
        } else if (this.oldNcpMode.get().equals("OldHypixel")) {
            mc.player.motionY += 0.0049D;

            if (oldNcpAirTick <= 10) {
                strafe(0.278F * oldNcpSpeed);
                oldNcpSpeed -= 0.0008F + this.oldNcpBoostSpeed.get() * 0.000167F;
            }
        }

        // FDPClient's shared "AutoJump": when grounded and moving, the mode's
        // onAttemptJump() fires the jump + mode-specific boost.
        if (mc.player.onGround && mc.player.isMoving() && oldNcpAirTick < 2) {
            onOldNcpAttemptJump();
        }
    }

    /** FDPClient's {@code OldNCPDamage#onAttemptJump}. */
    private void onOldNcpAttemptJump() {
        if (oldNcpDamaged && !oldNcpHasJumped) {
            mc.player.jump();
        }

        if (this.oldNcpMode.get().equals("OldHypixel")) {
            strafe(0.472F + 0.08F * oldNcpSpeed);
            mc.player.motionY = 0.419999D;
        }
    }

    /** FDPClient's {@code OldNCPDamage#onJump}. */
    @EventTarget
    public void onJump(JumpEvent event) {
        if (!isOldNcp()) {
            return;
        }

        if (this.oldNcpMode.get().equals("Normal")) {
            strafe(0.50F * this.oldNcpBoost.get());
        }

        oldNcpAirTick = 0;
        oldNcpHasJumped = true;
    }

    /** FDPClient's {@code MovementUtils#strafe(float)}. */
    private void strafe(float speed) {
        if (mc.player == null || !mc.player.isMoving()) {
            return;
        }

        mc.player.setMotionTowardsYaw(speed, mc.player.getMoveYaw());
    }

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (!currentPlayer()) return;
        if (isOldNcp()) {
            if (event.getState() == PacketEvent.State.INCOMING && event.getPacket() instanceof S08PacketPlayerPosLook) {
                disableWithWarning("Disabled due to lagback", 4000);
                return;
            }

            if (event.getState() == PacketEvent.State.INCOMING && event.getPacket() instanceof S12PacketEntityVelocity
                    && !oldNcpDamaged && mc.player != null
                    && ((S12PacketEntityVelocity) event.getPacket()).getEntityID() == mc.player.getEntityID()) {
                event.setCancelled(true);
                return;
            }

            // While waiting for the damage ritual, movement packets are swallowed and
            // counted; the count triggers the fake fall-damage burst.
            if (event.getState() == PacketEvent.State.OUTGOING
                    && event.getPacket() instanceof C03PacketPlayer && !oldNcpDamaged) {
                if (oldNcpBalance < OLD_NCP_DAMAGE_PACKETS * 3) {
                    oldNcpBalance++;
                }
                event.setCancelled(true);
            }
            return;
        }

        if (isHypixel()) {
            if (event.getState() == PacketEvent.State.INCOMING) {
                if (event.getPacket() instanceof S12PacketEntityVelocity) {
                    final S12PacketEntityVelocity velocity = (S12PacketEntityVelocity) event.getPacket();
                    if (mc.player != null && velocity.getEntityID() == mc.player.getEntityID()) {
                        event.setCancelled(true);
                        if (!this.launched) {
                            this.velocityCountdown = 20;
                        }
                    }
                } else if (event.getPacket() instanceof S08PacketPlayerPosLook) {
                    if (this.autoDisable.get()) {
                        disableWithWarning("Disabled due to lagback", 4000);
                    }
                }
            }
            return;
        }

        if (event.getPacket() instanceof S08PacketPlayerPosLook) {
            checkModule(getClass());
        }

        if (wait) {
            if (event.getPacket() instanceof C03PacketPlayer || event.getPacket() instanceof C08PacketPlayerBlockPlacement
                    || event.getPacket() instanceof C07PacketPlayerDigging || event.getPacket() instanceof C09PacketHeldItemChange) {
                event.setCancelled(true);
            }
        }
    }

    @EventTarget
    public void onMotion(MotionUpdateEvent event) {
        if (!currentPlayer()) {
            disable();
            return;
        }

        if (isHypixel()) {
            onHypixelMotion(event);
            return;
        }

        if (isOldNcp()) {
            return;
        }

        if (event.getState() == MotionUpdateEvent.State.PRE) {
            if (tick == 1) {
                final int slot = bowSlot();
                if (slot < 0 || slot >= 9) {
                    checkModule(getClass());
                    return;
                }
                bowRestoreSlot = mc.player.inventory.currentItem;
                bowSlotSpoofed = true;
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
                if (bowSlotSpoofed && bowRestoreSlot >= 0 && bowRestoreSlot < 9) {
                    sendPacketNoEvent(new C09PacketHeldItemChange(bowRestoreSlot));
                }
                bowSlotSpoofed = false;
                bowRestoreSlot = -1;
            }
        }

        if (tick > 35) {
            if (mc.player.onGround) {
                checkModule(getClass());
            }
        }
    }

    /** OpenNovoline's LongJump#setMotionUpdateEvent. */
    private void onHypixelMotion(MotionUpdateEvent motionUpdateEvent) {
        if (motionUpdateEvent.getState() != MotionUpdateEvent.State.PRE) {
            return;
        }

        if (this.boostJumps < getJumpBoostTicks() && mc.player.onGround) {
            mc.player.motionY = 0.42F;
            motionUpdateEvent.setOnGround(false);
            this.boostJumps++;
            if (this.boostJumps == getJumpBoostTicks()) {
                this.boostJumpsDone = false;
            }
        }

        if (mc.player.onGround && this.readyToLaunch) {
            if (!this.launched && !mc.player.getBlockUnderFeet().getMaterial().isSolid()) {
                placeStoneBelow();
                mc.player.motionY = 0.42F;
                mc.player.setMotionTowardsYaw(0.54D, this.jumpYaw);
                this.launched = true;
            } else {
                checkModule(getClass());
            }
        } else if (this.boostJumpsDone) {
            mc.player.setMotionAlongMoveYaw(0.0D);
        } else if (mc.player.onGround) {
            mc.player.motionY = 0.42F;
            this.jumpYaw = mc.player.rotationYaw;
            mc.player.setMotionTowardsYaw(mc.player.getBaseMoveSpeed(true, 0.13D) * 1.8D, this.jumpYaw);
            motionUpdateEvent.setOnGround(false);
        } else if (mc.player.offGroundTicks == 2) {
            if (!this.launched) {
                motionUpdateEvent.setOnGround(this.readyToLaunch = true);
                final Disabler disabler = getModule(Disabler.class);
                if (disabler.isEnabled() && disabler.isEnabled2()) {
                    disabler.setNumber(0);
                }
            }
        } else if (this.velocityCountdown == 19) {
            mc.player.motionY = 0.333125D;
            mc.player.multiplyMotion(1.18D);
            mc.player.fallDistance = 0.0F;
        } else if (this.velocityCountdown == 18) {
            mc.player.motionY = 0.42F;
        } else if (this.launched) {
            if (mc.player.offGroundTicks == 1) {
                mc.player.motionY = mc.player.motionY + (mc.player.isPotionActive(Potion.moveSpeed) ? 0.0D : 0.084D);
            } else if (mc.player.motionY > 0) {
                mc.player.motionY = mc.player.motionY + 0.028D;
            }
        } else if (mc.player.offGroundTicks > 5 && mc.player.motionY > 0) {
            mc.player.motionY = mc.player.motionY + 0.028D;
        }

        if (!this.boostJumpsDone && mc.player.offGroundTicks > 2) {
            mc.player.multiplyMotion(1.004D);
        }

        if ((this.boostJumpsDone || this.launched || this.visualAirwalk.get()) && motionUpdateEvent.getY() > this.startY
                && mc.getRenderViewEntity() != null) {
            mc.getRenderViewEntity().posY = this.startY;
            mc.player.cameraYaw = this.viewBobbing.get()
                    ? mc.player.getClampedSpeedRatio(mc.player.getHorizontalMovement()) : 0.0F;
            mc.player.cameraPitch = 0.0F;
        }
    }

    /** OpenNovoline's {@code ModuleRegistry#placeStoneBelow}. */
    private void placeStoneBelow() {
        final BlockPos pos = new BlockPos(mc.player.posX, mc.player.posY, mc.player.posZ).down();
        final EnumFacing facing = EnumFacing.UP;
        final net.minecraft.item.ItemStack stack = new net.minecraft.item.ItemStack(net.minecraft.init.Blocks.stone);
        final float f = (float) Math.random();
        final float f2 = (float) Math.random();
        sendPacketNoEvent(new C08PacketPlayerBlockPlacement(pos, facing.getIndex(), stack, f, 1.0F, f2));
    }

    /** OpenNovoline's {@code LongJump#getJumpBoostTicks}. */
    private int getJumpBoostTicks() {
        final int amplifier = mc.player.calculateNumber(Potion.jump);
        int ticks = 3;

        if (amplifier == 1) {
            ticks = 4;
        } else if (amplifier == 2) {
            ticks = 5;
        } else if (amplifier == 3) {
            ticks = 5;
        } else if (amplifier == 4) {
            ticks = 6;
        } else if (amplifier > 4) {
            ticks = 3 + amplifier;
        }

        return ticks + 1;
    }

    /** OpenNovoline's {@code Stopwatch#progress}. */
    private double stopwatchProgress(long total, double width) {
        if (total <= 0L || !(width > 0.0D)) {
            return 0.0D;
        }

        final double elapsedMillis = (System.nanoTime() - this.stopwatchStart) / 1_000_000.0D;
        if (elapsedMillis <= 0.0D) {
            return 0.0D;
        }

        return width * Math.min(1.0D, elapsedMillis / total);
    }

    @EventTarget
    public void onMoveInput(MoveInputEvent event) {
        if ((isHypixel() && this.boostJumpsDone) || (isOldNcp() && !oldNcpDamaged)) {
            event.setCancelled(true);
        }
    }

    @EventTarget
    public void onPlaySound(PlaySoundEvent event) {
        if (isHypixel() && event.getSoundName().equals("game.player.hurt.fall.small")) {
            event.setCancelled(true);
        }
    }

    @EventTarget
    public void onBlockCollision(CollideWithBlockEvent event) {
        if (!isHypixel()) {
            return;
        }
        if (mc.player != null && !(mc.player.posY > this.startY + 1.0D) && !this.launched && this.autism.get()) {
            if (event.getPos().getY() == this.startY - 1.0D) {
                event.setBoundingBox(new AxisAlignedBB(event.getPos(), event.getPos().add(1, 1, 1)));
            }
        }
    }

    @EventTarget
    public void onRender2D(Render2DEvent render2DEvent) {
        final boolean hypixel = isHypixel() && this.boostJumpsDone;
        final boolean oldNcp = isOldNcp() && !oldNcpDamaged;

        if ((!hypixel && !oldNcp) || (hypixel && mc.player == null)) {
            return;
        }

        final int scaledWidth = render2DEvent.getResolution().getScaledWidth();
        final int scaledHeight = render2DEvent.getResolution().getScaledHeight();
        double x = scaledWidth / 2.0D;
        double y = scaledHeight / 2.0D + 20.0D;
        final double width = 100.0D;
        final double height = 6.0D;
        final double progress;

        if (hypixel) {
            final long total = 36L + 12L * (getJumpBoostTicks() - 4);
            progress = stopwatchProgress(total * 50L, width);
        } else {
            // OldNCPDamage "damage charge" bar: progress of the damage ritual
            // (cancelled movement packets out of the 3 x arc packets needed).
            final double ratio = Math.min(1.0D,
                    (double) oldNcpBalance / (OLD_NCP_DAMAGE_PACKETS * 3));
            progress = width * ratio;
        }

        x -= width / 2.0D;
        y -= height / 2.0D;

        cc.novoline.utils.RenderUtils.drawRect((float) (x - 1.0D), (float) (y - 1.0D),
                (float) (x + width + 1.0D), (float) (y + height + 1.0D), 0x96000000);
        for (double i = x; i < x + progress; i += 0.5D) {
            cc.novoline.utils.RenderUtils.drawRect((float) i, (float) y, (float) (i + 0.5D), (float) (y + height), 0x96000000 | 0xFFFFFF);
        }

        x += width / 2.0D - 5.0D;
        y++;
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, 0.0D);
        GL11.glScaled(0.5D, 0.5D, 0.0D);
        GL11.glTranslated(-x, -y, 0.0D);
        mc.standardGalacticFontRenderer.drawStringWithShadow(String.format("%.2f", progress) + "%", (float) x, (float) y, 0xFFFFFF);
        GL11.glPopMatrix();
    }

    @EventTarget
    public void onMove(MoveEvent event) {
        if (mc.player == null || isHypixel() || isOldNcp()) {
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
