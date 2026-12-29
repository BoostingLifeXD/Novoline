package cc.novoline.modules.player;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.LoadWorldEvent;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.events.events.Render2DEvent;
import cc.novoline.events.events.Render3DEvent;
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
import cc.novoline.utils.RenderUtils;
import cc.novoline.utils.RotationUtil;
import cc.novoline.utils.notifications.NotificationType;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C0APacketAnimation;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.network.play.server.S27PacketExplosion;
import net.minecraft.potion.Potion;
import net.minecraft.client.Minecraft;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static cc.novoline.gui.screen.setting.SettingType.*;

/**
 * Brews/breaks beds around the player.
 * <p>
 * Port of OpenMyau's {@code BedNuker}: it finds the nearest bed, optionally
 * clears the blocks around it first, then performs the vanilla-style dig
 * sequence ({@code START_DESTROY_BLOCK} → progress → {@code STOP_DESTROY_BLOCK}).
 */
public final class BedBreaker extends AbstractModule {

    private static final int SCAN_RADIUS = 6;

    /* settings */
    @Property("mode")
    private final StringProperty mode = PropertyFactory.createString("Legit").acceptableValues("Legit", "Swap");

    @Property("range")
    private final DoubleProperty range = PropertyFactory.createDouble(4.5D).minimum(3D).maximum(6D);

    @Property("speed")
    private final IntProperty speed = PropertyFactory.createInt(0).minimum(0).maximum(100);

    @Property("ground-spoof")
    private final BooleanProperty groundSpoof = PropertyFactory.booleanFalse();

    @Property("ignore-velocity")
    private final StringProperty ignoreVelocity = PropertyFactory.createString("None").acceptableValues("None", "Cancel", "Delay");

    @Property("surroundings")
    private final BooleanProperty surroundings = PropertyFactory.booleanTrue();

    @Property("tool-check")
    private final BooleanProperty toolCheck = PropertyFactory.booleanTrue();

    @Property("whitelist")
    private final BooleanProperty whitelist = PropertyFactory.booleanTrue();

    @Property("swing")
    private final BooleanProperty swing = PropertyFactory.booleanTrue();

    @Property("show-target")
    private final BooleanProperty showTarget = PropertyFactory.booleanTrue();

    @Property("show-progress")
    private final BooleanProperty showProgress = PropertyFactory.booleanTrue();

    /* state */
    private final List<BlockPos> bedWhitelist = new ArrayList<>();
    private BlockPos targetBed;
    private int breakStage;
    private int tickCounter;
    private float breakProgress;
    private int savedSlot = -1;
    private boolean readyToBreak;
    private boolean waitingForStart;
    private long lastBreakTime;

    public BedBreaker(@NonNull ModuleManager novoline) {
        super(novoline, "BedBreaker", EnumModuleType.PLAYER, "Breaks bed around you");

        Manager.put(new Setting("BB_MODE", "Mode", SettingType.COMBOBOX, this, mode));
        Manager.put(new Setting("BB_RANGE", "Range", SettingType.SLIDER, this, range, 0.1));
        Manager.put(new Setting("BB_SPEED", "Speed %", SettingType.SLIDER, this, speed, 5));
        Manager.put(new Setting("BB_GROUND", "Ground Spoof", CHECKBOX, this, groundSpoof));
        Manager.put(new Setting("BB_VELOCITY", "Ignore Velocity", SettingType.COMBOBOX, this, ignoreVelocity));
        Manager.put(new Setting("BB_SURROUND", "Surroundings", CHECKBOX, this, surroundings));
        Manager.put(new Setting("BB_TOOL", "Tool Check", CHECKBOX, this, toolCheck));
        Manager.put(new Setting("BB_WHITELIST", "Whitelist", CHECKBOX, this, whitelist));
        Manager.put(new Setting("BB_SWING", "Swing", CHECKBOX, this, swing));
        Manager.put(new Setting("BB_TARGET", "Show Target", CHECKBOX, this, showTarget));
        Manager.put(new Setting("BB_PROGRESS", "Show Progress", CHECKBOX, this, showProgress));
    }

    /* ------------------------------------------------------------------ */
    /* Lifecycle                                                          */
    /* ------------------------------------------------------------------ */

    @Override
    public void onEnable() {
        setSuffix(mode.get());
        resetBreaking();
        savedSlot = -1;
        //novoline.getNotificationManager().pop(getDisplayName(), "Enabled BedBreaker.", NotificationType.SUCCESS);
    }

    @Override
    public void onDisable() {
        restoreSlot();
        resetBreaking();
        savedSlot = -1;
        waitingForStart = false;
        setSuffix(mode.get());
        //novoline.getNotificationManager().pop(getDisplayName(), "Disabled BedBreaker.", NotificationType.ERROR);
    }

    private void resetBreaking() {
        if (targetBed != null && mc.world != null && mc.player != null) {
            mc.world.sendBlockBreakProgress(mc.player.getEntityID(), targetBed, -1);
            if (breakStage == 1) {
                sendPacketNoEvent(new C07PacketPlayerDigging(
                        C07PacketPlayerDigging.Action.ABORT_DESTROY_BLOCK, targetBed, EnumFacing.UP));
            }
        }
        targetBed = null;
        breakStage = 0;
        tickCounter = 0;
        breakProgress = 0F;
        readyToBreak = false;
    }

    /* ------------------------------------------------------------------ */
    /* Events                                                             */
    /* ------------------------------------------------------------------ */

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        if (mc.player == null || mc.world == null) {
            resetBreaking();
            savedSlot = -1;
            return;
        }

        // Drop the target when it is gone or out of reach.
        if (targetBed != null) {
            if (mc.world.isAirBlock(targetBed) || !canReach(targetBed, range.get())) {
                restoreSlot();
                resetBreaking();
            }
        }

        if (targetBed != null) {
            final int slot = findToolSlot(mc.world.getBlockState(targetBed).getBlock());

            if (mode.get().equals("Legit") && savedSlot == -1) {
                savedSlot = mc.player.inventory.currentItem;
                mc.player.inventory.currentItem = slot;
            }

            if (breakStage == 0) {
                if (!mc.player.isUsingItem()) {
                    doSwing();
                    sendPacketNoEvent(new C07PacketPlayerDigging(
                            C07PacketPlayerDigging.Action.START_DESTROY_BLOCK, targetBed, getHitFacing(targetBed)));
                    doSwing();
                    mc.effectRenderer.addBlockHitEffects(targetBed, getHitFacing(targetBed));
                    breakStage = 1;
                }
            } else if (breakStage == 1) {
                if (mode.get().equals("Swap")) {
                    readyToBreak = false;
                }
                tickCounter++;
                breakProgress += getBreakDelta(mc.world.getBlockState(targetBed), targetBed, slot, mc.player.onGround);

                final float threshold = 1F - 0.3F * (speed.get() / 100F);
                final float delta = tickCounter * getBreakDelta(mc.world.getBlockState(targetBed), targetBed, slot,
                        mc.player.onGround && groundSpoof.get());
                mc.effectRenderer.addBlockHitEffects(targetBed, getHitFacing(targetBed));

                if (breakProgress >= threshold || delta >= threshold) {
                    if (mode.get().equals("Swap")) {
                        readyToBreak = true;
                        savedSlot = mc.player.inventory.currentItem;
                        mc.player.inventory.currentItem = slot;

                        if (mc.player.isUsingItem()) {
                            savedSlot = mc.player.inventory.currentItem;
                            mc.player.inventory.currentItem = (mc.player.inventory.currentItem + 1) % 9;
                        }
                    }

                    sendPacketNoEvent(new C07PacketPlayerDigging(
                            C07PacketPlayerDigging.Action.STOP_DESTROY_BLOCK, targetBed, getHitFacing(targetBed)));
                    doSwing();

                    final IBlockState state = mc.world.getBlockState(targetBed);
                    final Block block = state.getBlock();

                    if (block.getMaterial() != Material.air) {
                        mc.world.playAuxSFX(2001, targetBed, Block.getStateId(state));
                        mc.world.setBlockToAir(targetBed);
                    }
                    if (block instanceof BlockBed) {
                        lastBreakTime = System.currentTimeMillis();
                    }
                    breakStage = 2;
                }
            } else if (breakStage == 2) {
                restoreSlot();
                resetBreaking();
            }

            if (targetBed != null) {
                return;
            }
        }

        // Pick a new target.
        if (mc.player.abilities.isAllowEdit() && System.currentTimeMillis() - lastBreakTime > 500) {
            targetBed = findNearestBed();
            breakStage = 0;
            tickCounter = 0;
            breakProgress = 0F;
            restoreSlot();
            if (targetBed != null) {
                readyToBreak = true;
            }
        }
    }

    @EventTarget
    public void onUpdate(MotionUpdateEvent event) {
        if (mc.player == null || mc.world == null || !readyToBreak || targetBed == null
                || event.getState() != MotionUpdateEvent.State.PRE) {
            return;
        }
        final float[] rotations = RotationUtil.getRotations(
                targetBed.getX() + 0.5D,
                targetBed.getY() + 0.25D,
                targetBed.getZ() + 0.5D);
        event.setYaw(rotations[0]);
        event.setPitch(rotations[1]);
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        if (targetBed == null || mc.player == null || mc.world == null || !showProgress.get()) {
            return;
        }
        final String text = String.format("%d%%", (int) (calcProgress() * 100F));
        final int width = mc.fontRendererCrack.getStringWidth(text);
        mc.fontRendererCrack.drawString(text,
                event.getResolution().getScaledWidth() / 2F - width / 2F,
                event.getResolution().getScaledHeight() / 5F * 2F,
                getProgressColor().getRGB(), true);
    }

    @EventTarget
    public void onRender3D(Render3DEvent event) {
        if (targetBed == null || mc.player == null || mc.world == null || mc.world.isAirBlock(targetBed)) {
            return;
        }
        mc.world.sendBlockBreakProgress(mc.player.getEntityID(), targetBed, (int) (calcProgress() * 10F) - 1);

        if (showTarget.get()) {
            RenderUtils.drawSolidBlockESP(targetBed, getProgressColor().getRGB());
        }
    }

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (event.getState() != PacketEvent.State.INCOMING) {
            return;
        }

        // Bed-wars countdown markers: snapshot the nearby beds so they can be whitelisted.
        if (event.getPacket() instanceof S02PacketChat) {
            final String text = ((S02PacketChat) event.getPacket()).getChatComponent().getFormattedText();

            if (text.contains("Protect your bed and destroy the enemy bed")
                    || text.contains("Destroy the enemy bed and then eliminate them")) {
                waitingForStart = true;
            }
        }
        if (event.getPacket() instanceof S08PacketPlayerPosLook && waitingForStart) {
            waitingForStart = false;
            snapshotBeds();
        }

        // Optionally swallow knockback while we are breaking so we do not get pushed off.
        if (targetBed != null && mc.player != null && ignoreVelocity.get().equals("Cancel")) {
            if (event.getPacket() instanceof S12PacketEntityVelocity) {
                final S12PacketEntityVelocity packet = (S12PacketEntityVelocity) event.getPacket();

                if (packet.getEntityID() == mc.player.getEntityID() && packet.getMotionY() > 0) {
                    event.setCancelled(true);
                }
            } else if (event.getPacket() instanceof S27PacketExplosion) {
                final S27PacketExplosion packet = (S27PacketExplosion) event.getPacket();

                if (packet.getMotionX() != 0F || packet.getMotionY() != 0F || packet.getMotionZ() != 0F) {
                    event.setCancelled(true);
                }
            }
        }
    }

    @EventTarget
    public void onLoadWorld(LoadWorldEvent event) {
        restoreSlot();
        resetBreaking();
        savedSlot = -1;
        bedWhitelist.clear();
        waitingForStart = false;
    }

    /* ------------------------------------------------------------------ */
    /* Helpers                                                            */
    /* ------------------------------------------------------------------ */

    private void snapshotBeds() {
        if (mc.world == null || mc.player == null) {
            return;
        }
        final int sx = MathHelper.floor_double(mc.player.posX);
        final int sy = MathHelper.floor_double(mc.player.posY + mc.player.getEyeHeight());
        final int sz = MathHelper.floor_double(mc.player.posZ);

        bedWhitelist.clear();
        for (int x = sx - 25; x <= sx + 25; x++) {
            for (int y = sy - 25; y <= sy + 25; y++) {
                for (int z = sz - 25; z <= sz + 25; z++) {
                    final BlockPos pos = new BlockPos(x, y, z);
                    final IBlockState state = mc.world.getBlockState(pos);

                    if (state.getBlock() instanceof BlockBed) {
                        final BlockPos head = getBedHeadPosition(pos, state);

                        if (!bedWhitelist.contains(head)) {
                            bedWhitelist.add(head);
                        }
                    }
                }
            }
        }
    }

    private BlockPos findNearestBed() {
        return findTargetBed(mc.player.posX, mc.player.posY + mc.player.getEyeHeight(), mc.player.posZ);
    }

    private BlockPos findTargetBed(double x, double y, double z) {
        final List<BlockPos> targets = new ArrayList<>();
        final int sx = MathHelper.floor_double(x);
        final int sy = MathHelper.floor_double(y);
        final int sz = MathHelper.floor_double(z);

        for (int i = sx - SCAN_RADIUS; i <= sx + SCAN_RADIUS; i++) {
            for (int j = sy - SCAN_RADIUS; j <= sy + SCAN_RADIUS; j++) {
                for (int k = sz - SCAN_RADIUS; k <= sz + SCAN_RADIUS; k++) {
                    final BlockPos pos = new BlockPos(i, j, k);
                    final IBlockState state = mc.world.getBlockState(pos);

                    if (state.getBlock() instanceof BlockBed
                            && (!whitelist.get()
                            || !bedWhitelist.contains(getBedHeadPosition(pos, state)))
                            && isBlockWithinReach(pos, x, y, z, range.get())) {
                        targets.add(pos);
                    }
                }
            }
        }
        if (targets.isEmpty()) {
            return null;
        }
        targets.sort(Comparator.comparingDouble(pos -> pos.distanceSqToCenter(
                mc.player.posX, mc.player.posY + mc.player.getEyeHeight(), mc.player.posZ)));

        for (final BlockPos bedPos : targets) {
            if (surroundings.get()) {
                final BlockPos exposed = validateBedPlacement(bedPos);

                if (exposed != null) {
                    if (toolCheck.get() && !hasProperTool(mc.world.getBlockState(exposed).getBlock())) {
                        continue;
                    }
                    return exposed;
                }
            }
            return bedPos;
        }
        return null;
    }

    private static BlockPos getBedHeadPosition(BlockPos pos, IBlockState state) {
        return getBedHeadPosition(pos, state.getValue(BlockBed.PART), state.getValue(BlockBed.FACING));
    }

    static BlockPos getBedHeadPosition(BlockPos pos, BlockBed.EnumPartType part, EnumFacing facing) {
        return part == BlockBed.EnumPartType.HEAD ? pos : pos.offset(facing);
    }

    /**
     * Finds a block blocking the bed (pillar, obby trap, …) that should be broken first.
     */
    private BlockPos validateBedPlacement(BlockPos bedPosition) {
        final IBlockState state = mc.world.getBlockState(bedPosition);

        if (!(state.getBlock() instanceof BlockBed)) {
            return null;
        }
        final List<BlockPos> candidates = new ArrayList<>();
        final BlockBed.EnumPartType partType = state.getValue(BlockBed.PART);
        final EnumFacing facing = state.getValue(BlockBed.FACING);

        for (final BlockPos part : Arrays.asList(bedPosition,
                bedPosition.offset(partType == BlockBed.EnumPartType.HEAD ? facing.getOpposite() : facing))) {
            for (final EnumFacing side : Arrays.asList(EnumFacing.UP, EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST)) {
                final Block block = mc.world.getBlockState(part.offset(side)).getBlock();

                if (block.getMaterial().isReplaceable()) {
                    return null;
                }
                if (!(block instanceof BlockBed)) {
                    candidates.add(part.offset(side));
                }
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        candidates.sort((a, b) -> {
            final int cmp = Float.compare(calcBlockStrength(b), calcBlockStrength(a));
            return cmp != 0 ? cmp : Double.compare(
                    a.distanceSqToCenter(mc.player.posX, mc.player.posY + mc.player.getEyeHeight(), mc.player.posZ),
                    b.distanceSqToCenter(mc.player.posX, mc.player.posY + mc.player.getEyeHeight(), mc.player.posZ));
        });
        return candidates.get(0);
    }

    private boolean hasProperTool(Block block) {
        final Material material = block.getMaterial();

        if (material != Material.iron && material != Material.anvil && material != Material.rock) {
            return true;
        }
        for (int i = 0; i < 9; i++) {
            final ItemStack stack = mc.player.inventory.getStackInSlot(i);

            if (stack != null && stack.getItem() instanceof ItemPickaxe) {
                return true;
            }
        }
        return false;
    }

    private float calcBlockStrength(BlockPos pos) {
        final IBlockState state = mc.world.getBlockState(pos);
        final int slot = findToolSlot(state.getBlock());
        return getBreakDelta(state, pos, slot, mc.player.onGround);
    }

    private float calcProgress() {
        if (targetBed == null) {
            return 0F;
        }
        float progress = breakProgress;

        if (groundSpoof.get()) {
            final int slot = findToolSlot(mc.world.getBlockState(targetBed).getBlock());
            progress = tickCounter * getBreakDelta(mc.world.getBlockState(targetBed), targetBed, slot, true);
        }
        return Math.min(1F, progress / (1F - 0.3F * (speed.get() / 100F)));
    }

    private float getBreakDelta(IBlockState state, BlockPos pos, int slot, boolean onGround) {
        final Block block = state.getBlock();
        final float hardness = block.getBlockHardness(mc.world, pos);

        if (hardness < 0F) {
            return 0F;
        }
        final float boost = canHarvest(block, slot) ? 30F : 100F;
        return getDigSpeed(state, slot, onGround) / hardness / boost;
    }

    private boolean canHarvest(Block block, int slot) {
        if (block.getMaterial().isToolNotRequired()) {
            return true;
        }
        final ItemStack stack = mc.player.inventory.getStackInSlot(slot);
        return stack != null && stack.canHarvestBlock(block);
    }

    private float getDigSpeed(IBlockState state, int slot, boolean onGround) {
        final ItemStack item = mc.player.inventory.getStackInSlot(slot);
        float digSpeed = item == null ? 1F : item.getItem().getStrVsBlock(item, state.getBlock());

        if (digSpeed > 1F) {
            final int efficiency = EnchantmentHelper.getEnchantmentLevel(Enchantment.efficiency.effectId, item);

            if (efficiency > 0) {
                digSpeed += (float) (efficiency * efficiency + 1);
            }
        }
        if (mc.player.isPotionActive(Potion.digSpeed)) {
            digSpeed *= 1F + (mc.player.getActivePotionEffect(Potion.digSpeed).getAmplifier() + 1) * 0.2F;
        }
        if (mc.player.isPotionActive(Potion.digSlowdown)) {
            switch (mc.player.getActivePotionEffect(Potion.digSlowdown).getAmplifier()) {
                case 0:
                    digSpeed *= 0.3F;
                    break;
                case 1:
                    digSpeed *= 0.09F;
                    break;
                case 2:
                    digSpeed *= 0.0027F;
                    break;
                default:
                    digSpeed *= 8.1E-4F;
            }
        }
        if (mc.player.isInsideOfMaterial(Material.water) && !EnchantmentHelper.getAquaAffinityModifier(mc.player)) {
            digSpeed /= 5F;
        }
        if (!onGround) {
            digSpeed /= 5F;
        }
        return digSpeed;
    }

    /** Picks the best tool for the given block from the hotbar. */
    private int findToolSlot(Block block) {
        final int currentSlot = mc.player.inventory.currentItem;
        final ItemStack current = mc.player.inventory.getStackInSlot(currentSlot);
        int bestSlot = currentSlot;
        float bestStrength = current != null ? current.getStrVsBlock(block) : 1F;

        for (int i = 0; i < 9; i++) {
            final ItemStack stack = mc.player.inventory.getStackInSlot(i);

            if (stack == null) {
                continue;
            }
            final float strength = stack.getStrVsBlock(block);

            if (strength > bestStrength) {
                bestSlot = i;
                bestStrength = strength;
            }
        }
        return bestSlot;
    }

    private EnumFacing getHitFacing(BlockPos pos) {
        final double x = pos.getX() + 0.5 - mc.player.posX;
        final double y = pos.getY() + 0.25 - mc.player.posY - mc.player.getEyeHeight();
        final double z = pos.getZ() + 0.5 - mc.player.posZ;
        final float[] rotations = RotationUtil.getRotations(x, y, z);
        final Entity view = mc.getRenderViewEntity();
        final net.minecraft.util.Vec3 eyes = view == null
                ? new net.minecraft.util.Vec3(mc.player.posX, mc.player.posY + mc.player.getEyeHeight(), mc.player.posZ)
                : view.getPositionEyes(1F);
        final net.minecraft.util.Vec3 look = RotationUtil.getVectorForRotation(rotations[1], rotations[0]);
        final MovingObjectPosition mop = mc.world.rayTraceBlocks(eyes,
                eyes.addVector(look.xCoord * 8D, look.yCoord * 8D, look.zCoord * 8D), false, false, false);
        return mop == null || mop.facing == null ? EnumFacing.UP : mop.facing;
    }

    private void doSwing() {
        if (swing.get()) {
            mc.player.swingItem();
        } else {
            sendPacketNoEvent(new C0APacketAnimation());
        }
    }

    private void restoreSlot() {
        if (savedSlot != -1 && mc.player != null) {
            mc.player.inventory.currentItem = savedSlot;
            savedSlot = -1;
        }
    }

    private static boolean canReach(BlockPos pos, double reach) {
        return isBlockWithinReach(pos, Minecraft.getInstance().player.posX,
                Minecraft.getInstance().player.posY + Minecraft.getInstance().player.getEyeHeight(),
                Minecraft.getInstance().player.posZ, reach);
    }

    private static boolean isBlockWithinReach(BlockPos pos, double x, double y, double z, double reach) {
        return pos.distanceSqToCenter(x, y, z) < reach * reach;
    }

    /**
     * Kept for {@code ClickGUI}: passing {@code null} clears the bed whitelist,
     * otherwise the position is added to it.
     */
    public void setWhiteListed(BlockPos pos) {
        if (pos == null) {
            bedWhitelist.clear();
        } else {
            BlockPos head = pos;
            if (mc.world != null) {
                final IBlockState state = mc.world.getBlockState(pos);

                if (state.getBlock() instanceof BlockBed) {
                    head = getBedHeadPosition(pos, state);
                }
            }
            if (!bedWhitelist.contains(head)) {
                bedWhitelist.add(head);
            }
        }
    }

    public List<BlockPos> getWhiteListed() {
        return bedWhitelist;
    }

    private Color getProgressColor() {
        final float progress = calcProgress();

        if (progress <= 0.5F) {
            return interpolate(progress / 0.5F, new Color(255, 0, 0), new Color(255, 255, 0));
        }
        return interpolate((progress - 0.5F) / 0.5F, new Color(255, 255, 0), new Color(0, 255, 0));
    }

    private static Color interpolate(float progress, Color from, Color to) {
        return new Color(
                (int) (from.getRed() + (to.getRed() - from.getRed()) * progress),
                (int) (from.getGreen() + (to.getGreen() - from.getGreen()) * progress),
                (int) (from.getBlue() + (to.getBlue() - from.getBlue()) * progress),
                from.getAlpha());
    }

}
