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
import cc.novoline.modules.configurations.property.object.*;
import cc.novoline.modules.exploits.Disabler;
import cc.novoline.utils.ServerUtils;
import cc.novoline.utils.Servers;
import cc.novoline.utils.notifications.NotificationType;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.potion.Potion;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static cc.novoline.yuxiangll.MinecraftInstance.mc;

public class Flight extends AbstractModule {

    private int tick;
    private int ticks;

    /* NCP */
    private boolean ncpDamaged;
    private double ncpMoveSpeed;

    private boolean wait;
    private int key;
    private short id;
    private List<Packet> listPosition = new CopyOnWriteArrayList();
    private List<Packet> listPing = new CopyOnWriteArrayList();
    @Property("Fly-mode")
    private final StringProperty fly_mode = PropertyFactory.createString("Karhu").acceptableValues("Karhu", "Vanilla", "Damage", "Motion");
    @Property("motion-speed")
    private final DoubleProperty motionSpeed = PropertyFactory.createDouble(1.0).minimum(0.25).maximum(5.0);
    @Property("toggle-jump")
    private final BooleanProperty toggleJump = PropertyFactory.booleanFalse();
    @Property("glide")
    private final BooleanProperty glide = PropertyFactory.booleanFalse();
    private int takeoffTicks;

    @Property("dmg-mode")
    private final StringProperty dmg_mode = PropertyFactory.createString("Normal").acceptableValues("Fast", "Normal");
    @Property("speed")
    private final DoubleProperty speed = PropertyFactory.createDouble(2.5D).maximum(9.0D).minimum(1.0D);
    @Property("viewbobbing")
    private final FloatProperty view_bobbing = PropertyFactory.createFloat(60.0F).minimum(0.0F).maximum(100.0F);
    @Property("pearl")
    private final BooleanProperty pearl = PropertyFactory.booleanFalse();
    @Property("ncp-speed")
    private final DoubleProperty ncp_speed = PropertyFactory.createDouble(1.6D).maximum(3.0D).minimum(0.1D);
    @Property("ncp-decay")
    private final DoubleProperty ncp_decay = PropertyFactory.createDouble(159.0D).minimum(158.0D).maximum(356.0D);
    @Property("ncp-damage-amount")
    private final DoubleProperty ncp_damage_amount = PropertyFactory.createDouble(1.0D).minimum(0.5D).maximum(5.0D);
    @Property("ncp-auto-damage")
    private final BooleanProperty ncp_auto_damage = PropertyFactory.booleanTrue();
    @Property("ncp-hover")
    private final DoubleProperty ncp_hover = PropertyFactory.createDouble(0.42D).minimum(0.0D).maximum(3.0D);

    public Flight(@NonNull ModuleManager novoline) {
        super(novoline, EnumModuleType.MOVEMENT, "Flight", "Flight");
        //   Manager.put(new Setting("FLY_DMG_MODE", "Damage", SettingType.COMBOBOX, this, dmg_mode));
        Manager.put(new Setting("Fly_Mode","Mode",SettingType.COMBOBOX,this,fly_mode));
        Manager.put(new Setting("FLY_MOTION_SPEED", "Motion Speed", SettingType.SLIDER, this, motionSpeed, 0.25,
                () -> fly_mode.get().equals("Motion")));
        Manager.put(new Setting("FLY_TOGGLE_JUMP", "Toggle Jump", SettingType.CHECKBOX, this, toggleJump,
                () -> fly_mode.get().equals("Motion")));
        Manager.put(new Setting("FLY_GLIDE", "Glide", SettingType.CHECKBOX, this, glide,
                () -> fly_mode.get().equals("Motion")));
        Manager.put(new Setting("FLY_SPEED", "Speed", SettingType.SLIDER, this, speed, 0.1,()->fly_mode.get().equals("Vanilla")));
        Manager.put(new Setting("FLY_VB", "Viewbobbing", SettingType.SLIDER, this, view_bobbing, 5.0F));
        Manager.put(new Setting("FLY_PEARL", "Pearl boost", SettingType.CHECKBOX, this, pearl,()->fly_mode.get().equals("Vanilla")));
        Manager.put(new Setting("FLY_NCP_SPEED", "NCP Speed", SettingType.SLIDER, this, ncp_speed, 0.1, () -> fly_mode.get().equals("Damage")));
        Manager.put(new Setting("FLY_NCP_DECAY", "NCP Decay", SettingType.SLIDER, this, ncp_decay, 1, () -> fly_mode.get().equals("Damage")));
        Manager.put(new Setting("FLY_NCP_DMG_AMT", "Damage Amount", SettingType.SLIDER, this, ncp_damage_amount, 0.01, () -> fly_mode.get().equals("Damage")));
        Manager.put(new Setting("FLY_NCP_DAMAGE", "NCP Damage", SettingType.CHECKBOX, this, ncp_auto_damage, () -> fly_mode.get().equals("Damage")));
        Manager.put(new Setting("FLY_NCP_HOVER", "Hover Height", SettingType.SLIDER, this, ncp_hover, 0.01, () -> fly_mode.get().equals("Damage")));
    }

    @Override
    public void onDisable() {
        takeoffTicks = 0;
        if (mc.player == null || mc.world == null || fly_mode.get().equals("Motion")) return;

        getModule(Disabler.class).getTimer().reset();

        if (fly_mode.get().equals("Karhu")){
            mc.player.motionX = 0;
            mc.player.motionZ = 0;
        }else if (fly_mode.get().equals("Vanilla")){
            if (tick > 0) {
                mc.player.motionX = 0;
                mc.player.motionZ = 0;
                mc.player.motionY = -0.41999998688698;
                mc.timer.timerSpeed = 1.0F;
            }
            wait = false;
            tick = 0;

        }else if (fly_mode.get().equals("Damage")){
            mc.player.motionX = 0;
            mc.player.motionZ = 0;
            mc.timer.timerSpeed = 1.0F;
            ncpDamaged = false;
            ncpMoveSpeed = 0;
        }
    }


    @Override
    public void onEnable() {
        if (mc.player == null || mc.world == null) {
            disable();
            return;
        }
        checkModule(Speed.class, Scaffold.class);
        setSuffix(fly_mode.get());
        if (fly_mode.get().equals("Motion") && toggleJump.get() && mc.player.onGround) {
            mc.player.motionY = 0.42F;
            takeoffTicks = 4;
        }
        //novoline.getNotificationManager().pop("Enabled Flight.", NotificationType.SUCCESS);
        if (fly_mode.get().equals("Vanilla")) {
            if (mc.player.onGround && pearl.get() && pearlSlot() != -1) {
                wait = true;
                throwPearl();
                mc.player.motionY = mc.player.getBaseMotionY();
            }
        }else if (fly_mode.get().equals("Karhu")){
            ticks = 0;
            mc.player.connection.sendPacketNoEvent(new C03PacketPlayer.C06PacketPlayerPosLook(mc.player.posX, mc.player.posY - 2, mc.player.posZ,
                    mc.player.rotationYaw, mc.player.rotationPitch, false));
        }else if (fly_mode.get().equals("Damage")){
            ncpDamaged = false;
            ncpMoveSpeed = ncp_speed.get();
        }

    }

    public int pearlSlot() {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.inventory.getStackInSlot(i);

            if (stack != null && stack.getItem() == Items.ender_pearl && (!ServerUtils.serverIs(Servers.SW) ||
                    ServerUtils.inGameSeconds() >= 30 || !stack.getDisplayName().contains("\u00A7"))) {
                return i;
            }
        }

        return -1;
    }

    private void throwPearl() {
        sendPacketNoEvent(new C09PacketHeldItemChange(pearlSlot()));
        sendPacketNoEvent(new C03PacketPlayer.C05PacketPlayerLook(mc.player.rotationYaw, 90, mc.player.onGround));
        sendPacketNoEvent(new C08PacketPlayerBlockPlacement(mc.player.getHeldItem()));
        sendPacketNoEvent(new C03PacketPlayer.C05PacketPlayerLook(mc.player.rotationYaw, mc.player.rotationPitch, mc.player.onGround));
        sendPacketNoEvent(new C09PacketHeldItemChange(mc.player.inventory.currentItem));
    }

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (fly_mode.get().equals("Vanilla")) {
            if (event.getState().equals(PacketEvent.State.INCOMING)) {
                if (event.getPacket() instanceof S08PacketPlayerPosLook) {
                    if (wait) {
                        wait = false;
                    } else if (tick > 3) {
                        checkModule(getClass());
                    }
                }
            }
        }

    }

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        if (fly_mode.get().equals("Vanilla")) {
            if (!wait && mc.player.isMoving()) {
                tick++;
            }
        }

        setSuffix(fly_mode.get());
    }

    private int getPacketsSize() {
        int jumps = mc.player.isPotionActive(Potion.jump) ? mc.player.getActivePotionEffect(Potion.jump).getAmplifier() + 1 : 0;
        int hypixel = ServerUtils.serverIs(Servers.UHC) || ServerUtils.serverIs(Servers.SG) || ServerUtils.serverIs(Servers.MW) ? 1 : 0;
        double fallHeight = 3 + jumps + hypixel, amp = 0.125;

        return (int) (fallHeight / amp) * 2 + 2;
    }
    @EventTarget
    public void onStrafe(StrafeEvent event){
        if (fly_mode.get().equals("Karhu")){
            final float speed = 1;
            event.setSpeed(speed);

        }
    }

    @EventTarget
    public void onPre(MotionUpdateEvent event) {
        if (mc.player == null || mc.world == null || event.isCancelled()) return;
        if (fly_mode.get().equals("Motion")) {
            if (!event.isPre() || mc.player.movementInput() == null) return;
            if (mc.player.movementInput().jump()) {
                mc.player.motionY = 0.42F;
            } else if (mc.player.movementInput().sneak()) {
                mc.player.motionY = -0.42F;
            } else if (takeoffTicks == 0) {
                mc.player.motionY = glide.get() ? -0.024 : 0;
            }
            if (takeoffTicks > 0) takeoffTicks--;
        } else if (fly_mode.get().equals("Vanilla")) {
            if (event.getState() == MotionUpdateEvent.State.PRE) {
                mc.player.cameraYaw = view_bobbing.get() / 1000.0F;

                if (mc.player.movementInput().jump()) {
                    mc.player.motionY = 1.8;
                } else if (mc.player.movementInput().sneak()) {
                    mc.player.motionY = -1.8;
                } else if (!mc.player.onGround) {
                    mc.player.motionY = 0.0;
                }
            }
        }else if (fly_mode.get().equals("Karhu")){
            final float speed = 1;

            mc.player.motionY = -1E-10D
                    + (mc.gameSettings.keyBindJump.isKeyDown() ? speed : 0.0D)
                    - (mc.gameSettings.keyBindSneak.isKeyDown() ? speed : 0.0D);

            if (mc.player.getDistance(mc.player.getLastReportedPosX(), mc.player.getLastReportedPosY(), mc.player.getLastReportedPosZ()) <= 10 - speed - 0.15) {
                event.setCancelled(true);
            } else {
                ticks++;

                if (ticks >= 8) {
                    mc.player.motionX = 0;
                    mc.player.motionZ = 0;

                    toggle();
                    //getParent().toggle();
                }
            }
        }else if (fly_mode.get().equals("Damage")){
            onNcpUpdate(event);
        }

    }

    /**
     * NCP flight, ported from Tenacity's {@code Flight} "Old NCP" mode.
     * <p>
     * The player first takes fall damage so the server reports them as
     * {@code hurtTime > 0}; from then on the reported motion is kept on the ground
     * with a slowly decaying horizontal speed, which NCP accepts as legitimate.
     */
    private void onNcpUpdate(MotionUpdateEvent event) {
        if (!ncpDamaged) {
            if (mc.player.onGround) {
                if (ncp_auto_damage.get()) {
                    ncpDamage();
                }
                mc.player.jump();
                mc.player.motionY = ncp_hover.get();
                ncpDamaged = true;
            }
            return;
        }

        event.setOnGround(true);

        final double baseSpeed = ncpBaseMoveSpeed();
        if (!mc.player.isMoving() || mc.player.isCollidedHorizontally) {
            ncpMoveSpeed = baseSpeed;
        }
        if (ncpMoveSpeed > baseSpeed) {
            // Tenacity's Old NCP uses 159: rare enough that NCP accepts the motion.
            // Bigger numbers keep more speed (slower decay), smaller numbers drop it
            // faster; the setting lets the user trade speed against bypasses.
            ncpMoveSpeed -= ncpMoveSpeed / ncp_decay.get();
        }
        ncpMoveSpeed = Math.max(baseSpeed, ncpMoveSpeed);

        if (event.getState() == MotionUpdateEvent.State.PRE) {
            mc.timer.timerSpeed = 1.0F;
            mc.player.motionY = 0.0D;
            event.setY(event.getY() - 1.0E-10D);
        }
    }

    @EventTarget
    public void onMove(MoveEvent event) {
        if (fly_mode.get().equals("Motion")) {
            event.setMoveSpeed(motionSpeed.get());
        } else if (fly_mode.get().equals("Vanilla")) {
            event.setMoveSpeed(wait ? 0 : speed.get());
        } else if (fly_mode.get().equals("Damage")) {
            if (!ncpDamaged) {
                event.setX(0);
                event.setZ(0);
            } else if (mc.player.isMoving()) {
                event.setMoveSpeed(ncpMoveSpeed);
                // Keep the direction selected by TargetStrafe through the motion update.
                mc.player.motionX = event.getX();
                mc.player.motionZ = event.getZ();
            }
        }

    }

    public DoubleProperty getSpeed() {
        return speed;
    }

    /* ------------------------- NCP ------------------------- */

    /**
     * Sends the Watchdog/NCP "up damage" sequence: repeatedly shift the reported
     * position up by one 0.0625 step and back, which the server treats as fall
     * damage. Ported from Tenacity's {@code DamageUtils.DamageType.WATCHDOGUP}.
     * <p>
     * Fall damage is {@code ceil(fallDistance - 3)}, i.e. always a whole number.
     * Every round adds 0.0625 of reported descent, so the round count decides the
     * damage. The {@code Damage Amount} slider (0.5..5.0) sets how many points of
     * fall distance to push past the 3-block exemption:
     * {@code rounds = ceil((3 + amount) / 0.0625)}. A value of N therefore lands
     * on roughly N points of damage (1.0 -> 1, 1.5 -> 2, 2.5 -> 3, 4 -> 4, 5 -> 5).
     * The old 0.01..1.0 range was useless: {@code ceil} turned every value into 1.
     */
    private void ncpDamage() {
        final double x = mc.player.posX, y = mc.player.posY, z = mc.player.posZ;
        final double amount = Math.max(0.5D, Math.min(5.0D, ncp_damage_amount.get()));
        final int rounds = (int) Math.ceil((3.0D + amount) / 0.0625D);
        for (int i = 0; i < rounds; i++) {
            sendPacketNoEvent(new C03PacketPlayer.C04PacketPlayerPosition(x, y + 0.0625, z, false));
            sendPacketNoEvent(new C03PacketPlayer.C04PacketPlayerPosition(x, y, z, false));
        }
        sendPacketNoEvent(new C03PacketPlayer.C04PacketPlayerPosition(x, y, z, true));
    }

    /**
     * @return the player's walking speed in m/tick, adjusted by speed/slowness potions.
     */
    private double ncpBaseMoveSpeed() {
        double baseSpeed = mc.player.abilities.getWalkSpeed() * 2.873D;
        if (mc.player.isPotionActive(Potion.moveSlowdown)) {
            baseSpeed /= 1.0D + 0.2D * (mc.player.getActivePotionEffect(Potion.moveSlowdown).getAmplifier() + 1);
        }
        if (mc.player.isPotionActive(Potion.moveSpeed)) {
            baseSpeed *= 1.0D + 0.2D * (mc.player.getActivePotionEffect(Potion.moveSpeed).getAmplifier() + 1);
        }
        return baseSpeed;
    }

    public int getTick() {
        return tick;
    }
}
