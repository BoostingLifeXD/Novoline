package cc.novoline.modules.combat;

import cc.novoline.events.EventManager;
import cc.novoline.events.EventTarget;
import cc.novoline.events.events.*;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.PlayerManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.*;
import cc.novoline.modules.exploits.Blink;
import cc.novoline.modules.exploits.Teleport;
import cc.novoline.modules.move.Scaffold;
import cc.novoline.modules.player.Freecam;
import cc.novoline.utils.Timer;
import cc.novoline.utils.*;
import cc.novoline.utils.notifications.NotificationType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityGolem;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.*;
import net.minecraft.network.play.server.S45PacketTitle;
import net.minecraft.util.*;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.jetbrains.annotations.NotNull;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import static cc.novoline.modules.configurations.property.object.PropertyFactory.createColor;

public class InfiniteAura extends AbstractModule {
    public InfiniteAura(@NotNull ModuleManager novoline) {
        super(novoline, EnumModuleType.COMBAT, "InfiniteAura");
        Manager.put(new Setting("APS", "APS", SettingType.SLIDER, this, aps, 1.0D));
        Manager.put(new Setting("RANGE", "Range", SettingType.SLIDER, this, range, 0.1));
        Manager.put(new Setting("WALL_RANGE", "Wall Range", SettingType.SLIDER, this, wallRange, 0.1));
        Manager.put(new Setting("TARGETS", "Targets", SettingType.SELECTBOX, this, targets));
        Manager.put(new Setting("KA_FILTER", "Filters", SettingType.SELECTBOX, this, filters));
        Manager.put(new Setting("KA_LAG_CHECK", "Lag Check", SettingType.CHECKBOX, this, lagCheck));
        Manager.put(new Setting("TAR_HUD", "Target HUD", SettingType.CHECKBOX, this, targetHud));
    }


    /* fields */
    private Entity target;
    private final List<Entity> targetList = new ArrayList<>();
    private final Timer timerAttack = new Timer(), lossTimer = new Timer();
    private final Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();

    /* properties @off */
    @Property("aps")
    private final DoubleProperty aps = PropertyFactory.createDouble(5.0D).minimum(1.0D).maximum(18.0D);
    @Property("range")
    private final DoubleProperty range = PropertyFactory.createDouble(3.5D).minimum(1.0D).maximum(50.0D);
    @Property("wall-range")
    private final DoubleProperty wallRange = PropertyFactory.createDouble(3.5D).minimum(1.0D).maximum(50.0D);
    @Property("targets")
    private final ListProperty<String> targets = PropertyFactory.createList("Players").acceptableValues("Players", "Animals", "Mobs", "Invisibles");
    @Property("filters")
    private final ListProperty<String> filters = PropertyFactory.createList("Teams").acceptableValues("Teams", "Users", "Armor");
    @Property("target-hud")
    private final BooleanProperty targetHud = PropertyFactory.booleanFalse();
    @Property("lag-check")
    private final BooleanProperty lagCheck = PropertyFactory.booleanFalse();
    @Property("color")
    private final ColorProperty color = createColor(new Color(255,255,255).getRGB());
    @Property("th-x")
    private final IntProperty thx = PropertyFactory.createInt((int) screenSize.getWidth() / 4).minimum(1).maximum((int) screenSize.getWidth() / 2);
    @Property("th-y")
    private final IntProperty thy = PropertyFactory.createInt((int) screenSize.getHeight() / 4).minimum(1).maximum((int) screenSize.getHeight() / 2);


    //methods
    @Override
    public void onDisable() {
        target = null;
        targetList.clear();
        timerAttack.reset();
        lossTimer.reset();
    }

    @Override
    public void onEnable() {
        target = null;
        targetList.clear();
        timerAttack.reset();
        lossTimer.reset();
    }

    private boolean hasArmor(@NonNull EntityPlayer e) {
        return e.inventory.armorInventory[0] != null || e.inventory.armorInventory[1] != null || e.inventory.armorInventory[2] != null || e.inventory.armorInventory[3] != null;
    }

    public boolean serverLag() {
        return lagCheck.get() && lossTimer.getLastDelay() >= 100;
    }

    public boolean shouldAttack() {
        return mc.player != null && mc.world != null && target instanceof EntityLivingBase
                && mc.world.getLoadedEntityList().contains(target) && isValidEntity(target) && isInReach(target)
                && !isEnabled(Scaffold.class);
    }

    public boolean shouldRotate() {
        return mc.playerController != null && shouldAttack() && !serverLag() && !isEnabled(Scaffold.class) && !mc.playerController.isBreakingBlock();
    }

    private boolean isAutismShopKeeperCheck(Entity target) {
        IChatComponent component = target.getDisplayName();
        String formatted = component.getFormattedText();
        if (formatted.length() < 2) {
            return false;
        }
        boolean first = !formatted.substring(0, formatted.length() - 2).contains("\u00A7");
        boolean second = formatted.substring(formatted.length() - 2).contains("\u00A7");
        return ServerUtils.isHypixel() && ServerUtils.serverIs(Servers.BW) && first && second;
    }

    @EventTarget
    public void targetSwitching(MotionUpdateEvent e) {
        if (e.getState() == MotionUpdateEvent.State.PRE) {
            if (mc.player == null || mc.world == null) {
                target = null;
                targetList.clear();
                return;
            }

            targetList.clear();
            Entity closest = null;
            Entity priority = null;
            double closestDistance = Double.POSITIVE_INFINITY;
            double priorityDistance = Double.POSITIVE_INFINITY;
            for (Entity entity : mc.world.getLoadedEntityList()) {
                if (!isValidEntity(entity)) continue;
                double distance = mc.player.getDistanceToEntity(entity);
                if (!isInReach(entity) || !canTeleport(entity)) continue;
                targetList.add(entity);
                if (distance < closestDistance) {
                    closest = entity;
                    closestDistance = distance;
                }
                if (distance <= range() && novoline.getPlayerManager()
                        .hasType(entity.getName(), PlayerManager.EnumPlayerType.TARGET)
                        && distance < priorityDistance) {
                    priority = entity;
                    priorityDistance = distance;
                }
            }

            if (priority != null) {
                target = priority;
            } else if (target == null || !targetList.contains(target)) {
                target = closest;
            }
        }
    }


    private void attackEntity(Entity target) {
        if (target == null || target != this.target || !shouldAttack() || !canTeleport(target)) return;
        double delay = InfiniteAuraLogic.attackDelayMillis(aps.get());
        if (timerAttack.delay(delay)) {
            EventManager.call(new AttackEvent());
            List<Packet> packets = teleport(target);
            for (Packet packet : packets) sendPacketNoEvent(packet);
            mc.player.swingItem();
            sendPacket(new C02PacketUseEntity(target, C02PacketUseEntity.Action.ATTACK));
            for (int i = packets.size() - 1; i >= 0; i--) sendPacketNoEvent(packets.get(i));
            timerAttack.reset();
        }
    }

    @EventTarget
    public void onMotions(MotionUpdateEvent event) {
        if (event.getState() == MotionUpdateEvent.State.PRE) {
            if (shouldAttack()) {
                attackEntity(target);
            }
        }
    }

    @EventTarget
    public void onSend(PacketEvent event) {
        if (event.getState() == PacketEvent.State.INCOMING) {
            lossTimer.reset();
        }
    }


    @EventTarget
    public void Rotations(MotionUpdateEvent event) {
        if (event.getState() == MotionUpdateEvent.State.PRE) {
            if (shouldRotate()) {
                float[] rotations = RotationUtil.getAngles((EntityLivingBase) target);

                event.setYaw(rotations[0]);
                event.setPitch(rotations[1]);
            }
        }
    }


    public boolean isValidEntity(@NonNull Entity target) {
        if (target == null || mc.player == null) {
            return false;
        }
        final boolean mobsTarget = targets.contains("Mobs"), animalsTarget = targets.contains("Animals"), //
                playersTarget = targets.contains("Players"), invisibleTarget = targets.contains("Invisibles");

        if (target.isEntityAlive() && mc.player.getHealth() > 0.0F && !novoline.getPlayerManager()
                .hasType(target.getName(), PlayerManager.EnumPlayerType.FRIEND)) {
            if (target instanceof EntityMob || target instanceof EntitySlime || target instanceof EntityGolem) {
                return mobsTarget && !(target.isInvisible() && !invisibleTarget);
            }

            if (target instanceof EntityAnimal || target instanceof EntityVillager) {
                return animalsTarget && !(target.isInvisible() && !invisibleTarget);
            }


            if (target instanceof EntityPlayer) {
                return playersTarget
                        && target != mc.player
                        && (!filters.contains("Armor")
                        || hasArmor((EntityPlayer) target))
                        && (!filters.contains("Teams")
                        || !PlayerUtils
                        .inTeam(mc.player, target))
                        && !(target.isInvisible() && !invisibleTarget) &&
                        !isAutismShopKeeperCheck(target)
                        && (!filters.contains("Users"))
                        && (getModule(Freecam.class) == null || target != getModule(Freecam.class).getFreecamEntity())
                        && (getModule(Blink.class) == null || target != getModule(Blink.class).getBlinkEntity())
                        && (getModule(Teleport.class) == null || target != getModule(Teleport.class).getTeleportEntity());
            }
        }

        return false;
    }

    private boolean isInReach(Entity target) {
        return InfiniteAuraLogic.isWithinRange(mc.player.getDistanceToEntity(target),
                mc.player.canEntityBeSeen(target), range(), wallRange());
    }

    @EventTarget
    public void onAutoDisable(PacketEvent event) {
        if (event.getState().equals(PacketEvent.State.INCOMING)) {
            if (ServerUtils.serverIs(Servers.DUELS) && event.getPacket() instanceof S45PacketTitle) {
                final S45PacketTitle packet = (S45PacketTitle) event.getPacket();

                if (packet.getType().equals(S45PacketTitle.Type.TITLE)) {
                    final String text = packet.getMessage().getUnformattedText();

                    if (text.equals("VICTORY!")) {
                        novoline.getNotificationManager().pop("Check chat for stats", 1000, NotificationType.INFO);
                        if (mc.player != null) {
                            DebugUtil.log(true, "[" + EnumChatFormatting.RED + "Stats" + EnumChatFormatting.GRAY + "] " + EnumChatFormatting.RESET + "Your hp: " + EnumChatFormatting.GREEN + mc.player.getHealth());
                        }
                    }

                    if (text.equals("GAME OVER!") && target instanceof EntityLivingBase) {
                        novoline.getNotificationManager().pop("Check chat for stats", 1000, NotificationType.INFO);
                        DebugUtil.log(true, "[" + EnumChatFormatting.RED + "Stats" + EnumChatFormatting.GRAY + "] " + EnumChatFormatting.RESET + "Opponent hp: " + EnumChatFormatting.GREEN + ((EntityLivingBase) target).getHealth());
                    }
                }
            }
        }
    }


    //region Lombok
    public Entity getTarget() {
        return target;
    }

    public void setTarget(Entity target) {
        this.target = target;
    }

    public DoubleProperty getAps() {
        return aps;
    }

    public DoubleProperty getRange() {
        return range;
    }

    public DoubleProperty getWallRange() {
        return wallRange;
    }

    public double range() {
        return range.get();
    }


    public double wallRange() {
        return wallRange.get();
    }


    public ListProperty<String> getTargets() {
        return targets;
    }

    public ListProperty<String> getFilters() {
        return filters;
    }

    public BooleanProperty getTargetHud() {
        return targetHud;
    }

    public IntProperty getThx() {
        return thx;
    }

    public IntProperty getThy() {
        return thy;
    }

    public List<Entity> getTargetList() {
        return targetList;
    }

    public boolean lagCheck() {
        return lagCheck.get();
    }

    public Vec3 getPositionForVector(double x, double y, double z) {
        return new Vec3(x, y, z);
    }


    private boolean canTeleport(Entity entity) {
        if (entity == null || mc.player == null || mc.world == null || !mc.player.onGround) {
            return false;
        }
        double maximumStepDistance = 0.1;
        double x = entity.posX, z = entity.posZ;
        float angleYaw = RotationUtil.getYawToPoint(x, z);
        double distance = Math.abs(mc.player.getDistance(x, mc.player.posY, z)) - 1;

        double height = mc.player.posY;


        for (double step = maximumStepDistance; step < distance; step += maximumStepDistance) {

            double xAxis = -Math.sin(Math.toRadians(angleYaw)) * step;
            double zAxis = Math.cos(Math.toRadians(angleYaw)) * step;

            { // Checking if inside a block
                Vec3 position = getPositionForVector(mc.player.posX + xAxis, height + 0.01, mc.player.posZ + zAxis);
                Vec3 startVec = RotationUtil.getVectorForRotation(0, angleYaw);
                Vec3 endVec = position.addVector(startVec.xCoord * 0.1, startVec.yCoord * 0.1, startVec.zCoord * 0.1);
                MovingObjectPosition blockAhead = mc.world.rayTraceBlocks(position, endVec,
                        false,
                        false,
                        false);
                if (blockAhead != null) {
                    if (blockAhead.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
                        return false;
                    }
                }
            }

            { // Checking if there's a block below
                BlockPos pos = new BlockPos(mc.player.posX + xAxis, height - 1, mc.player.posZ + zAxis);
                if(mc.world.getBlockState(pos).getBlock() == Blocks.air || !mc.world.getBlockState(pos).getBlock().isFullBlock()){
                    return false;
                }
            }


        }
        return true;
    }

    private List<Packet> teleport(Entity entity) {
        List<Packet> packets = new ArrayList<>();
        double maximumStepDistance = 0.23061663902;
        double x = entity.posX, z = entity.posZ;
        float angleYaw = RotationUtil.getYawToPoint(x, z);
        double distance = Math.abs(mc.player.getDistance(x, mc.player.posY, z)) - 1;

        double height = mc.player.posY;

        for (double step = maximumStepDistance; step < distance; step += maximumStepDistance) {

            double xAxis = -Math.sin(Math.toRadians(angleYaw)) * step;
            double zAxis = Math.cos(Math.toRadians(angleYaw)) * step;

            packets.add(new C03PacketPlayer.C04PacketPlayerPosition(
                    mc.player.posX + xAxis,
                    height,
                    mc.player.posZ + zAxis,
                    true
            ));
        }

        return packets;
    }


    //endregion

}
