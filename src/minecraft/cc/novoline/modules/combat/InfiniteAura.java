package cc.novoline.modules.combat;

import cc.novoline.Novoline;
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
import cc.novoline.modules.combat.InfiniteAuraLogic.Path;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.*;
import cc.novoline.modules.exploits.Blink;
import cc.novoline.modules.exploits.Teleport;
import cc.novoline.modules.move.Scaffold;
import cc.novoline.modules.player.Freecam;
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
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.server.S45PacketTitle;
import net.minecraft.util.*;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Toolkit;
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
    private volatile Entity target;
    private final List<Entity> targetList = new ArrayList<>();
    private final InfiniteAuraLogic.AttackTimer timerAttack = new InfiniteAuraLogic.AttackTimer();
    private volatile long lastPacketNanos;
    private final Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();

    /* properties @off */
    @Property("aps")
    private final DoubleProperty aps = PropertyFactory.createDouble(InfiniteAuraLogic.DEFAULT_APS)
            .minimum(InfiniteAuraLogic.MIN_APS).maximum(InfiniteAuraLogic.MAX_APS);
    @Property("range")
    private final DoubleProperty range = PropertyFactory.createDouble(InfiniteAuraLogic.DEFAULT_RANGE)
            .minimum(1.0D).maximum(InfiniteAuraLogic.MAX_RANGE);
    @Property("wall-range")
    private final DoubleProperty wallRange = PropertyFactory.createDouble(InfiniteAuraLogic.DEFAULT_RANGE)
            .minimum(1.0D).maximum(InfiniteAuraLogic.MAX_RANGE);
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


    @Override
    public void onDisable() {
        resetState();
    }

    @Override
    public void onEnable() {
        resetState();
    }

    @EventTarget
    public void onLoadWorld(LoadWorldEvent event) {
        resetState();
    }

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        // A disconnect or riding stops walking updates altogether.
        if (mc.world == null || mc.player == null || !mc.player.isEntityAlive() || mc.player.isRiding()) {
            resetState();
        }
    }

    private void resetState() {
        target = null;
        targetList.clear();
        lastPacketNanos = System.nanoTime();
        timerAttack.reset(lastPacketNanos);
    }

    private boolean hasArmor(@NonNull EntityPlayer e) {
        return e.inventory.armorInventory[0] != null || e.inventory.armorInventory[1] != null
                || e.inventory.armorInventory[2] != null || e.inventory.armorInventory[3] != null;
    }

    public boolean serverLag() {
        return lagCheck() && System.nanoTime() - lastPacketNanos >= 100_000_000L;
    }

    private boolean canAct() {
        return isEnabled() && mc.player != null && mc.world != null && mc.playerController != null
                && mc.player.connection != null && mc.player.isEntityAlive() && mc.player.onGround
                && !mc.player.isSpectator() && !mc.player.isRiding() && !serverLag()
                && !active(Scaffold.class) && !active(Blink.class)
                && !active(Freecam.class) && !active(Teleport.class);
    }

    private boolean active(Class<? extends AbstractModule> type) {
        return moduleManager.isRegistered(type) && isEnabled(type);
    }

    public boolean shouldAttack() {
        Entity current = target;
        return canAct() && current instanceof EntityLivingBase
                && findPath(current, mc.player.getDistanceSqToEntity(current), range(), wallRange()) != null;
    }

    private boolean canRotate() {
        return mc.objectMouseOver == null || !mc.playerController.isBreakingBlock();
    }

    public boolean shouldRotate() {
        return shouldAttack() && canRotate();
    }

    private boolean isShopKeeper(Entity entity) {
        if (!ServerUtils.isHypixel() || !ServerUtils.serverIs(Servers.BW)) return false;
        String formatted = entity.getDisplayName().getFormattedText();
        int firstCode = formatted.indexOf('\u00A7');
        return formatted.length() >= 2 && firstCode >= formatted.length() - 2;
    }

    @EventTarget
    public void onMotions(MotionUpdateEvent event) {
        if (!event.isPre()) return;

        targetList.clear();
        if (event.isCancelled() || !canAct()) {
            target = null;
            return;
        }

        // Select before rotating or attacking. Separate listeners ran in method-name order.
        double range = range(), wallRange = wallRange();
        InfiniteAuraLogic.Selection<Entity> selection = new InfiniteAuraLogic.Selection<>(target, range);
        Path path = null;
        for (Entity entity : mc.world.getLoadedEntityList()) {
            if (!(entity instanceof EntityLivingBase) || entity == mc.player) continue;
            double distanceSq = mc.player.getDistanceSqToEntity(entity);
            Path candidate = findPath(entity, distanceSq, range, wallRange);
            if (candidate == null) continue;

            targetList.add(entity);
            selection.consider(entity, distanceSq, novoline.getPlayerManager()
                    .hasType(entity.getName(), PlayerManager.EnumPlayerType.TARGET));
            if (selection.best() == entity) path = candidate;
        }

        Entity selected = selection.best();
        target = selected;
        if (selected == null) return;

        if (canRotate()) {
            float[] rotations = RotationUtil.getAngles((EntityLivingBase) selected);
            event.setYaw(rotations[0]);
            event.setPitch(rotations[1]);
        }
        if (timerAttack.tryAttack(System.nanoTime(), aps.get())) {
            attackEntity(selected, path);
        }
    }

    private void attackEntity(Entity selected, Path path) {
        EventManager.call(new AttackEvent());
        if (target != selected || !canAct() || !selected.isEntityAlive()
                || mc.world.getEntityByID(selected.getEntityID()) != selected) return;

        int step = 0;
        try {
            while (step < path.steps) {
                sendPosition(path, step + 1);
                step++;
            }
            mc.player.swingItem();
            sendPacket(new C02PacketUseEntity(selected, C02PacketUseEntity.Action.ATTACK));
        } finally {
            while (step > 0) sendPosition(path, --step);
        }
    }

    private void sendPosition(Path path, int step) {
        sendPacketNoEvent(new C03PacketPlayer.C04PacketPlayerPosition(path.x(step), path.y, path.z(step), true));
    }

    @EventTarget
    public void onSend(PacketEvent event) {
        if (event.getState() == PacketEvent.State.INCOMING) {
            lastPacketNanos = System.nanoTime();
        }
    }

    public boolean isValidEntity(Entity entity) {
        if (!(entity instanceof EntityLivingBase) || entity == mc.player || mc.player == null
                || !mc.player.isEntityAlive() || !entity.isEntityAlive()
                || entity.isInvisible() && !targets.contains("Invisibles")
                || novoline.getPlayerManager().hasType(entity.getName(), PlayerManager.EnumPlayerType.FRIEND)) {
            return false;
        }
        if (entity instanceof EntityMob || entity instanceof EntitySlime || entity instanceof EntityGolem) {
            return targets.contains("Mobs");
        }
        if (entity instanceof EntityAnimal || entity instanceof EntityVillager) {
            return targets.contains("Animals");
        }
        if (!(entity instanceof EntityPlayer)) return false;

        EntityPlayer player = (EntityPlayer) entity;
        // Freecam, Blink and Teleport all spawn copies of the local profile.
        return targets.contains("Players")
                && !mc.player.getGameProfile().equals(player.getGameProfile()) && !player.isSpectator()
                && (!filters.contains("Users") || Novoline.getUsernameForPlayer(player.getName()) == null)
                && (!filters.contains("Armor") || hasArmor(player))
                && (!filters.contains("Teams") || !PlayerUtils.inTeam(mc.player, player))
                && !isShopKeeper(player);
    }

    private Path findPath(Entity entity, double distanceSq, double range, double wallRange) {
        double deltaY = entity.posY - mc.player.posY;
        boolean visible = InfiniteAuraLogic.canReach(distanceSq, deltaY, true, range, wallRange);
        boolean hidden = InfiniteAuraLogic.canReach(distanceSq, deltaY, false, range, wallRange);
        if (!visible && !hidden) return null;
        if (entity.worldObj != mc.world || mc.world.getEntityByID(entity.getEntityID()) != entity
                || !isValidEntity(entity)) return null;
        if (visible != hidden && mc.player.canEntityBeSeen(entity) != visible) return null;

        Path path = new Path(mc.player.posX, mc.player.posY, mc.player.posZ, entity.posX, entity.posZ);
        return canTeleport(path) ? path : null;
    }

    private boolean canTeleport(Path path) {
        if (path.steps == 0) return true;
        if (blocked(path, path.y + 0.01D) || blocked(path, path.y + mc.player.getEyeHeight())) return false;

        // Check support once per column, including the actual final position.
        BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
        int y = MathHelper.floor_double(path.y - 1.0D);
        for (int step = 1; step <= path.steps; step++) {
            int x = MathHelper.floor_double(path.x(step)), z = MathHelper.floor_double(path.z(step));
            if (step > 1 && below.getX() == x && below.getZ() == z) continue;
            below.func_181079_c(x, y, z);
            if (!mc.world.getBlockState(below).getBlock().isFullBlock()) return false;
        }
        return true;
    }

    private boolean blocked(Path path, double y) {
        Vec3 start = getPositionForVector(path.x(0), y, path.z(0));
        Vec3 end = getPositionForVector(path.x(path.steps), y, path.z(path.steps));
        return mc.world.rayTraceBlocks(start, end) != null;
    }

    @EventTarget
    public void onAutoDisable(PacketEvent event) {
        if (event.getState().equals(PacketEvent.State.INCOMING)) {
            if (event.getPacket() instanceof S45PacketTitle && ServerUtils.serverIs(Servers.DUELS)) {
                final S45PacketTitle packet = (S45PacketTitle) event.getPacket();

                if (packet.getType() == S45PacketTitle.Type.TITLE && packet.getMessage() != null) {
                    final String text = packet.getMessage().getUnformattedText();

                    if (text.equals("VICTORY!")) {
                        novoline.getNotificationManager().pop("Check chat for stats", 1000, NotificationType.INFO);
                        if (mc.player != null) {
                            DebugUtil.log(true, "[" + EnumChatFormatting.RED + "Stats" + EnumChatFormatting.GRAY + "] " + EnumChatFormatting.RESET + "Your hp: " + EnumChatFormatting.GREEN + mc.player.getHealth());
                        }
                    }

                    Entity opponent = target;
                    if (text.equals("GAME OVER!") && opponent instanceof EntityLivingBase) {
                        novoline.getNotificationManager().pop("Check chat for stats", 1000, NotificationType.INFO);
                        DebugUtil.log(true, "[" + EnumChatFormatting.RED + "Stats" + EnumChatFormatting.GRAY + "] " + EnumChatFormatting.RESET + "Opponent hp: " + EnumChatFormatting.GREEN + ((EntityLivingBase) opponent).getHealth());
                    }
                }
            }
        }
    }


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
        return InfiniteAuraLogic.configuredRange(range.get());
    }


    public double wallRange() {
        return InfiniteAuraLogic.configuredRange(wallRange.get());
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
}
