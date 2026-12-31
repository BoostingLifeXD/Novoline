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
import cc.novoline.utils.Timer;
import cc.novoline.utils.notifications.NotificationType;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSnow;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.*;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.potion.Potion;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovementInput;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Scaffold, ported from OpenNovoline's {@code wtf.novoline.module.player.Scaffold}.
 */
public final class Scaffold extends AbstractModule {

    /* settings (OpenNovoline Scaffold) */

    @Property("slot")
    private final IntProperty slot = PropertyFactory.createInt(5).minimum(1).maximum(9);
    @Property("place-method")
    private final StringProperty placeMethod = PropertyFactory.createString("Pre").acceptableValues("Pre", "Post");
    @Property("rotations-method")
    private final StringProperty rotationsMethod = PropertyFactory.createString("Backward").acceptableValues("Backward", "Basic");
    @Property("max-angle")
    private final IntProperty maxAngle = PropertyFactory.createInt(45).minimum(30).maximum(90);

    @Property("item-spoof")
    private final BooleanProperty itemSpoof = PropertyFactory.booleanTrue();
    @Property("spoof-mode")
    private final StringProperty spoofMode = PropertyFactory.createString("Fake").acceptableValues("Basic", "Fake");
    @Property("item-swing")
    private final BooleanProperty itemSwing = PropertyFactory.booleanFalse();
    @Property("swapper")
    private final BooleanProperty swapper = PropertyFactory.booleanTrue();
    @Property("swapper-delay")
    private final IntProperty swapperDelay = PropertyFactory.createInt(300).minimum(50).maximum(500);

    @Property("block-indicator")
    private final BooleanProperty blockIndicator = PropertyFactory.booleanTrue();
    @Property("icon")
    private final BooleanProperty icon = PropertyFactory.booleanTrue();
    @Property("background")
    private final BooleanProperty background = PropertyFactory.booleanTrue();
    @Property("alpha")
    private final IntProperty alpha = PropertyFactory.createInt(120).minimum(100).maximum(255);

    @Property("sprint-mode")
    private final StringProperty sprintMode = PropertyFactory.createString("Hypixel").acceptableValues("None", "Hypixel", "Vanilla");
    @Property("speed-amplifier")
    private final DoubleProperty speedAmplifier = PropertyFactory.createDouble(1.4D).minimum(0.0D).maximum(2.0D);
    @Property("speed-amplifier-hypixel")
    private final DoubleProperty speedAmplifierHypixel = PropertyFactory.createDouble(0.3D).minimum(0.0D).maximum(1.0D);
    @Property("towermove-mode")
    private final StringProperty towermoveMode = PropertyFactory.createString("Vanilla").acceptableValues("None", "Slow", "Basic", "Vanilla");
    @Property("no-sprint")
    private final BooleanProperty noSprint = PropertyFactory.booleanFalse();
    @Property("tower-mode")
    private final StringProperty towerMode = PropertyFactory.createString("None").acceptableValues("None", "Basic", "Vanilla");

    @Property("render-rotations")
    private final BooleanProperty renderRotations = PropertyFactory.booleanTrue();
    @Property("safe-walk")
    private final BooleanProperty safeWalk = PropertyFactory.booleanTrue();

    /* state */

    private final Timer timer = new Timer();
    private final List<Packet> pendingPackets = new ArrayList<>();

    private ScaffoldPlacer scaffoldPlacer;
    private BlockPos targetPos;
    private List<Block> blacklistedBlocks;

    private boolean pendingHop;
    private boolean slotSpoofed;
    private int originalSlot;

    private double startY;
    private float yaw;
    private float pitch;
    private float prevYaw;
    private float prevPitch;
    private float targetYaw;
    private float targetPitch;
    private float upFacePitch;
    private float sideFacePitch;

    public Scaffold(@NotNull ModuleManager moduleManager) {
        super(moduleManager, "Scaffold", "Scaffold", Keyboard.KEY_NONE, EnumModuleType.MOVEMENT,
                "Places blocks below you");

        Manager.put(new Setting("SF_SLOT", "Block Slot", SettingType.SLIDER, this, slot, 1));
        Manager.put(new Setting("SF_PLACE_METHOD", "Place Method", SettingType.COMBOBOX, this, placeMethod));
        Manager.put(new Setting("SF_ROTATIONS_METHOD", "Rotations Method", SettingType.COMBOBOX, this, rotationsMethod));
        Manager.put(new Setting("SF_MAX_ANGLE", "Max Angle", SettingType.SLIDER, this, maxAngle, 15));

        Manager.put(new Setting("SF_ITEM_SPOOF", "Item Spoof", SettingType.CHECKBOX, this, itemSpoof));
        Manager.put(new Setting("SF_ITEM_SPOOF_MODE", "Spoof Mode", SettingType.COMBOBOX, this, spoofMode, itemSpoof::get));
        Manager.put(new Setting("SF_ITEM_SWING", "Item Swing", SettingType.CHECKBOX, this, itemSwing));
        Manager.put(new Setting("SF_SWAPPER", "Swapper", SettingType.CHECKBOX, this, swapper));
        Manager.put(new Setting("SF_BLOCK_INDICATOR", "Block Indicator", SettingType.CHECKBOX, this, blockIndicator));
        Manager.put(new Setting("SF_SWAPPER_DELAY", "Delay", SettingType.SLIDER, this, swapperDelay, 50, swapper::get));
        Manager.put(new Setting("SF_BLOCK_INDICATOR_ICON", "Icon", SettingType.CHECKBOX, this, icon, blockIndicator::get));
        Manager.put(new Setting("SF_BLOCK_INDICATOR_BACKGROUND", "Background", SettingType.CHECKBOX, this, background, blockIndicator::get));
        Manager.put(new Setting("SF_BLOCK_INDICATOR_ALPHA", "Alpha", SettingType.SLIDER, this, alpha, 5,
                () -> blockIndicator.get() && background.get()));

        Manager.put(new Setting("SF_SPRINT_METHOD", "Sprint Mode", SettingType.COMBOBOX, this, sprintMode));
        Manager.put(new Setting("SF_SPRINT_SPEED_AMPLIFIER", "Speed Potion Amplifier", SettingType.SLIDER, this, speedAmplifier, 0.1,
                () -> sprintMode.get().equals("Vanilla")));
        Manager.put(new Setting("SF_SPRINT_SPEED_AMPLIFIER_HYPIXEL", "Speed Potion Amplifier", SettingType.SLIDER, this, speedAmplifierHypixel, 0.1,
                () -> sprintMode.get().equals("Hypixel")));
        Manager.put(new Setting("SF_TOWERMOVE_METHOD", "TowerMove", SettingType.COMBOBOX, this, towermoveMode));
        Manager.put(new Setting("SF_TOWERMOVE_NO_SPRINT", "No Sprint", SettingType.CHECKBOX, this, noSprint,
                () -> sprintMode.get().equals("Vanilla")));
        Manager.put(new Setting("SF_TOWER_METHOD", "Tower", SettingType.COMBOBOX, this, towerMode));

        Manager.put(new Setting("SF_RENDER_ROTS", "Render Rotations", SettingType.CHECKBOX, this, renderRotations));
        Manager.put(new Setting("SF_SAFE_WALK", "Safe Walk", SettingType.CHECKBOX, this, safeWalk));

        blacklistedBlocks = Arrays.asList(
                Blocks.air, Blocks.water, Blocks.flowing_water, Blocks.lava, Blocks.wooden_slab, Blocks.wooden_slab,
                Blocks.chest, Blocks.flowing_lava, Blocks.enchanting_table, Blocks.carpet, Blocks.glass_pane, Blocks.skull,
                Blocks.stained_glass_pane, Blocks.iron_bars, Blocks.snow_layer, Blocks.ice, Blocks.packed_ice,
                Blocks.coal_ore, Blocks.diamond_ore, Blocks.emerald_ore, Blocks.chest, Blocks.trapped_chest,
                Blocks.torch, Blocks.anvil, Blocks.trapped_chest, Blocks.noteblock, Blocks.jukebox, Blocks.gold_ore,
                Blocks.iron_ore, Blocks.lapis_ore, Blocks.lit_redstone_ore, Blocks.quartz_ore, Blocks.redstone_ore,
                Blocks.wooden_pressure_plate, Blocks.stone_pressure_plate, Blocks.light_weighted_pressure_plate,
                Blocks.heavy_weighted_pressure_plate, Blocks.stone_button, Blocks.wooden_button, Blocks.lever,
                Blocks.tallgrass, Blocks.tripwire, Blocks.tripwire_hook, Blocks.rail, Blocks.waterlily,
                Blocks.red_flower, Blocks.red_mushroom, Blocks.brown_mushroom, Blocks.vine, Blocks.trapdoor,
                Blocks.yellow_flower, Blocks.ladder, Blocks.furnace, Blocks.sand, Blocks.cactus, Blocks.dispenser,
                Blocks.noteblock, Blocks.dropper, Blocks.crafting_table, Blocks.pumpkin, Blocks.sapling,
                Blocks.cobblestone_wall, Blocks.oak_fence, Blocks.activator_rail, Blocks.detector_rail,
                Blocks.golden_rail, Blocks.redstone_torch, Blocks.acacia_stairs, Blocks.birch_stairs, Blocks.brick_stairs,
                Blocks.dark_oak_stairs, Blocks.jungle_stairs, Blocks.nether_brick_stairs, Blocks.oak_stairs,
                Blocks.quartz_stairs, Blocks.red_sandstone_stairs, Blocks.sandstone_stairs, Blocks.spruce_stairs,
                Blocks.stone_brick_stairs, Blocks.stone_stairs, Blocks.wooden_slab, Blocks.double_wooden_slab,
                Blocks.stone_slab, Blocks.double_stone_slab, Blocks.stone_slab2, Blocks.double_stone_slab2, Blocks.web,
                Blocks.gravel, Blocks.daylight_detector_inverted, Blocks.daylight_detector, Blocks.soul_sand,
                Blocks.piston, Blocks.piston_extension, Blocks.piston_head, Blocks.sticky_piston, Blocks.iron_trapdoor,
                Blocks.ender_chest, Blocks.end_portal, Blocks.end_portal_frame, Blocks.standing_banner,
                Blocks.wall_banner, Blocks.deadbush, Blocks.slime_block, Blocks.acacia_fence_gate,
                Blocks.birch_fence_gate, Blocks.dark_oak_fence_gate, Blocks.jungle_fence_gate, Blocks.spruce_fence_gate,
                Blocks.oak_fence_gate, Blocks.double_plant, Blocks.cauldron, Blocks.dragon_egg,
                Blocks.hopper, Blocks.beacon, Blocks.dispenser, Blocks.dropper, Blocks.trapdoor);
    }

    /* helpers */

    private boolean isEnabled2() {
        return mc.player.isMoving() && mc.player.movementInput().jump();
    }

    private boolean isEnabled3() {
        return !mc.player.isMoving() && mc.player.movementInput().jump();
    }

    private boolean isEnabled4() {
        return mc.player.isMoving() && !mc.player.movementInput().jump();
    }

    private boolean isHypixelSprint() {
        return sprintMode.get().equals("Hypixel") && isEnabled4() && mc.player.onGround;
    }

    public boolean isReplaceable(@NotNull Block block) {
        if (!block.getMaterial().isReplaceable()) {
            return false;
        }
        return !(block instanceof BlockSnow) || !(block.getBlockBoundsMaxY() > 0.125);
    }

    private boolean isUsableBlock(Item item) {
        if (item instanceof ItemBlock) {
            return !blacklistedBlocks.contains(((ItemBlock) item).getBlock());
        }
        return false;
    }

    public List<Block> getBlacklistedBlocks() {
        return blacklistedBlocks;
    }

    private boolean isUsableStack(ItemStack stack) {
        return stack != null && stack.stackSize > 0 && isUsableBlock(stack.getItem());
    }

    private int countBlocks() {
        if (mc.player == null || mc.player.inventory == null || mc.player.inventoryContainer == null) {
            return 0;
        }

        // Only the hotbar and storage slots can supply blocks. Exclude the crafting grid and output.
        int count = 0;
        for (ItemStack stack : mc.player.inventory.mainInventory) {
            if (isUsableStack(stack)) {
                count += stack.stackSize;
            }
        }
        return count;
    }

    private int getStackSizeInSlot(int index) {
        if (mc.player == null || mc.player.inventoryContainer == null || index < 0
                || index >= mc.player.inventoryContainer.inventorySlots.size()) {
            return 0;
        }
        final Slot slot = mc.player.inventoryContainer.getSlot(index);
        if (slot.getHasStack()) {
            return slot.getStack().stackSize;
        }
        return 0;
    }

    private int findLargestHotbarBlockStack() {
        int best = -1;
        int size = 0;
        if (countBlocks() == 0) {
            return -1;
        }
        for (int i = 36; i < 45; i++) {
            final Slot slot = mc.player.inventoryContainer.getSlot(i);
            if (slot.getHasStack()) {
                final ItemStack stack = slot.getStack();
                if (stack.getItem() instanceof ItemBlock && isUsableBlock(stack.getItem()) && stack.stackSize > size) {
                    size = stack.stackSize;
                    best = i;
                }
            }
        }
        return best;
    }

    private int findLargestInventoryBlockStack() {
        int best = -1;
        int size = 0;
        if (countBlocks() == 0) {
            return -1;
        }
        for (int i = 9; i < 36; i++) {
            final Slot slot = mc.player.inventoryContainer.getSlot(i);
            if (slot.getHasStack()) {
                final ItemStack stack = slot.getStack();
                if (stack.getItem() instanceof ItemBlock && isUsableBlock(stack.getItem()) && stack.stackSize > size) {
                    size = stack.stackSize;
                    best = i;
                }
            }
        }
        return best;
    }

    private int findLargestBlockStack() {
        return getStackSizeInSlot(findLargestHotbarBlockStack()) > getStackSizeInSlot(findLargestInventoryBlockStack())
                ? findLargestHotbarBlockStack() : findLargestInventoryBlockStack();
    }

    private void flushPackets() {
        if (mc.player != null && mc.world != null && mc.getNetHandler() != null) {
            for (Packet packet : pendingPackets) {
                sendPacket(packet);
            }
        }
        pendingPackets.clear();
    }

    private float[] getRotationsTo(BlockPos blockPos, EnumFacing facing) {
        final double d = blockPos.getX() + 0.5D - mc.player.posX + facing.getFrontOffsetX() / 2.0D;
        final double d1 = blockPos.getZ() + 0.5D - mc.player.posZ + facing.getFrontOffsetZ() / 2.0D;
        final double d2 = blockPos.getY() + 0.5D;
        final double d3 = mc.player.posY + mc.player.getEyeHeight() - d2;
        final double d4 = Math.sqrt(d * d + d1 * d1);
        float yaw = (float) (Math.atan2(d1, d) * 180.0D / Math.PI) - 90.0F;
        final float pitch = (float) (Math.atan2(d3, d4) * 180.0D / Math.PI);
        if (yaw < 0.0F) {
            yaw += 360.0F;
        }
        return new float[]{yaw, pitch};
    }

    private float[] getHitVecOffset(BlockPos blockPos, EnumFacing facing) {
        final double d = ThreadLocalRandom.current().nextDouble();
        double x = blockPos.getX();
        double y = blockPos.getY();
        double z = blockPos.getZ();
        if (facing == EnumFacing.NORTH) {
            x += d;
        } else if (facing == EnumFacing.SOUTH) {
            x += d;
            z++;
        } else if (facing == EnumFacing.WEST) {
            z += d;
        } else if (facing == EnumFacing.EAST) {
            z += d;
            x++;
        }
        if (facing == EnumFacing.UP) {
            x += d;
            z += d;
            y++;
        } else {
            y += d;
        }
        return new float[]{(float) (x - blockPos.getX()), (float) (y - blockPos.getY()), (float) (z - blockPos.getZ())};
    }

    private void placeBlock(BlockPos blockPos, EnumFacing facing) {
        final int activeSlot = slot.get() - 1;
        final ItemStack stack = mc.player.inventory.getStackInSlot(activeSlot);
        if (stack == null) {
            return;
        }
        final float[] hit = getHitVecOffset(blockPos, facing);
        if (spoofMode.get().equals("Basic")) {
            sendPacketNoEvent(new C09PacketHeldItemChange(activeSlot));
        }
        final int currentSlot = mc.player.inventory.currentItem;
        final boolean hypixelSprint = isHypixelSprint();
        final ItemStack itemStack = stack.copy();
        if (hypixelSprint) {
            pendingPackets.add(new C08PacketPlayerBlockPlacement(blockPos, facing.getIndex(), itemStack, hit[0], hit[1], hit[2]));
            pendingPackets.add(new C0APacketAnimation());
        } else {
            sendPacket(new C08PacketPlayerBlockPlacement(blockPos, facing.getIndex(), itemStack, hit[0], hit[1], hit[2]));
            sendPacket(new C0APacketAnimation());
        }
        if (spoofMode.get().equals("Basic")) {
            sendPacketNoEvent(new C09PacketHeldItemChange(currentSlot));
        }
        stack.onItemUse(mc.player, mc.world, blockPos, facing, hit[0], hit[1], hit[2]);
        if (itemSwing.get()) {
            mc.player.swingItem();
        }

        // OpenNovoline plays the block's place sound itself.
        final ItemStack placed = mc.player.inventory.getStackInSlot(activeSlot);
        if (placed != null && placed.getItem() instanceof ItemBlock) {
            final Block block = ((ItemBlock) placed.getItem()).getBlock();
            mc.world.playSound(blockPos.getX(), blockPos.getY(), blockPos.getZ(),
                    block.stepSound.getPlaceSound(), 1.0F, 0.8F, false);
        }
    }

    private void towerMove(MoveEvent event) {
        if (mc.player.onGround) {
            event.setY(mc.player.motionY = 0.42F);
        } else if (mc.player.offGroundTicks == 3) {
            event.setY(mc.player.motionY = -0.0785D);
        }
    }

    private void setPlayerMoveEvent(MoveEvent event) {
        if (mc.player.isBlockBelow(0.76D) && !mc.player.isBlockBelow(0.75D)
                && mc.player.motionY > 0.23D && mc.player.motionY < 0.25D) {
            event.setY(mc.player.motionY = Math.round(mc.player.posY) - mc.player.posY);
        }
        if (mc.player.isBlockBelow(1.0E-4D)) {
            event.setY(mc.player.motionY = 0.42F);
        }
    }

    private double[] getExpandPosition(double y) {
        BlockPos blockPos = new BlockPos(mc.player.posX, y, mc.player.posZ);
        Block block = mc.world.getBlockState(blockPos).getBlock();
        final MovementInput input = mc.player.movementInput();
        final float forward = input.getMoveForward();
        final float strafe = input.getMoveStrafe();
        final float yaw = mc.player.rotationYaw;
        final double step = isEnabled2() ? 0.4D : 0.0D;
        double lastX = mc.player.posX;
        double lastZ = mc.player.posZ;
        double stepCount = 0.0D;

        while (!isReplaceable(block)) {
            lastX = mc.player.posX;
            lastZ = mc.player.posZ;

            if (++stepCount > step) {
                stepCount = step;
            }

            final double rad = Math.toRadians(yaw + 90.0F);
            lastX += (forward * 0.45D * MathHelper.cos(rad) + strafe * 0.45D * MathHelper.sin(rad)) * stepCount;
            lastZ += (forward * 0.45D * MathHelper.sin(rad) - strafe * 0.45D * MathHelper.cos(rad)) * stepCount;

            if (stepCount == step) {
                break;
            }

            blockPos = new BlockPos(lastX, y, lastZ);
            block = mc.world.getBlockState(blockPos).getBlock();
        }

        return new double[]{lastX, lastZ};
    }

    /* events */

    @EventTarget(cc.novoline.events.types.Priority.HIGH)
    public void onMotionUpdate(MotionUpdateEvent event) {
        if (mc.player == null || mc.world == null) {
            scaffoldPlacer = null;
            targetPos = null;
            return;
        }

        if (event.getState() == MotionUpdateEvent.State.PRE) {
            if (mc.player.serverSprintState) {
                sendPacket(new C0BPacketEntityAction(mc.player, C0BPacketEntityAction.Action.STOP_SPRINTING));
                mc.player.serverSprintState = false;
            }

            if (isEnabled2() || isEnabled3()) {
                this.startY = MathHelper.floor_double(mc.player.posY);
            } else if (isEnabled4() && mc.player.onGround) {
                this.startY = MathHelper.floor_double(mc.player.posY);
            }

            final double posX = mc.player.posX;
            final double targetY = this.startY - 1.0D;
            final double posZ = mc.player.posZ;
            final boolean replaceable = isReplaceable(mc.world.getBlockState(new BlockPos(posX, targetY, posZ)).getBlock());
            final double[] expand = getExpandPosition(targetY);
            this.targetPos = new BlockPos(replaceable ? posX : expand[0], targetY, replaceable ? posZ : expand[1]);

            final Block targetBlock = mc.world.getBlockState(this.targetPos).getBlock();
            this.scaffoldPlacer = !targetBlock.getMaterial().isLiquid() && targetBlock.getMaterial().isReplaceable()
                    ? ScaffoldPlacer.createScaffoldPlacer2(this.targetPos) : null;

            final int selectedSlot = slot.get() - 1;
            final ItemStack selected = mc.player.inventory.getStackInSlot(selectedSlot);

            if (selected == null || !isUsableBlock(selected.getItem())) {
                final int bestSlot = findLargestBlockStack();
                if (bestSlot >= 0) {
                    mc.player.swap(bestSlot, selectedSlot);
                }
            } else if (swapper.get() && timer.delay(swapperDelay.get())) {
                final int currentSize = getStackSizeInSlot(35 + slot.get());
                final int bestSlot = findLargestBlockStack();
                final int bestSize = getStackSizeInSlot(bestSlot);
                if (bestSlot >= 0 && bestSize > currentSize) {
                    mc.player.swap(bestSlot, selectedSlot);
                    timer.reset();
                }
            }

            if (!itemSpoof.get()) {
                mc.player.inventory.currentItem = slot.get() - 1;
            }

            this.prevYaw = this.yaw;
            this.prevPitch = this.pitch;

            if (this.scaffoldPlacer != null) {
                final float[] rotations = getRotationsTo(this.scaffoldPlacer.getBlockPos(), this.scaffoldPlacer.getEnumFacing());
                this.targetYaw = rotations[0];
                if (this.rotationsMethod.get().equals("Basic")) {
                    this.targetPitch = rotations[1];
                } else {
                    this.targetPitch = this.scaffoldPlacer.getEnumFacing() == EnumFacing.UP ? this.upFacePitch : this.sideFacePitch;
                }
            }

            if (this.rotationsMethod.get().equals("Basic")) {
                event.setYaw(this.yaw = this.approach(this.targetYaw, this.maxAngle.get()));
                event.setPitch(this.pitch = this.targetPitch);
            } else {
                event.setYaw(this.yaw = this.approach(mc.player.getMoveYaw(-180.0F), this.maxAngle.get()));
                event.setPitch(this.pitch = this.targetPitch);
            }

            if (isEnabled2() || isEnabled3()) {
                mc.player.cameraPitch = 0.0F;
                mc.player.cameraYaw = 0.0F;
                this.pendingHop = true;

                if (event.getY() % 1.0D == 0.0D && !event.isOnGround()) {
                    event.setOnGround(true);
                }
            }

            if (isHypixelSprint()) {
                if (this.pendingHop) {
                    mc.player.motionY = 0.42F;
                    this.pendingHop = false;
                }

                if (mc.player.onGroundTicks % 2 == 0) {
                    flushPackets();
                } else {
                    final double horizontal = mc.player.getHorizontalMovement();
                    final double limit = mc.player.getBaseMoveSpeed(false) * ThreadLocalRandom.current().nextDouble(0.9D, 0.95D);
                    if (horizontal > limit) {
                        final double yawRad = Math.toRadians(mc.player.getMoveYaw());
                        final double x = -MathHelper.sin(yawRad);
                        final double z = MathHelper.cos(yawRad);
                        final double diff = horizontal - limit;
                        event.setX(event.getX() - x * diff);
                        event.setZ(event.getZ() - z * diff);
                    }
                }
            } else if (!pendingPackets.isEmpty()) {
                flushPackets();
            }
        }

        if (this.scaffoldPlacer != null
                && event.getState() == (!placeMethod.get().equals("Post") && scaffoldPlacer.getEnumFacing() != EnumFacing.UP
                        ? MotionUpdateEvent.State.PRE : MotionUpdateEvent.State.POST)
                && (!isEnabled3() || !towerMode.get().equals("None")
                        || event.getY() % 1.0D > 0.24D || mc.player.isPotionActive(Potion.jump))) {
            placeBlock(this.scaffoldPlacer.getBlockPos(), this.scaffoldPlacer.getEnumFacing());
        }
    }

    /** Smooth approach for the yaw, OpenNovoline's RotationSmoother (simplified). */
    private float approach(float target, int maxAngle) {
        return MathHelper.wrapAngleTo180_float(this.yaw + Math.max(-maxAngle, Math.min(maxAngle,
                MathHelper.wrapAngleTo180_float(target - this.yaw))));
    }

    @EventTarget
    public void onPlayerMove(MoveEvent event) {
        if (mc.player == null) {
            return;
        }

        if (isEnabled4()) {
            if (sprintMode.get().equals("Hypixel")) {
                if (mc.player.onGround) {
                    setMoveSpeedAndMotion(event, mc.player.getBaseMoveSpeed(true, speedAmplifierHypixel.get() / 10.0D) * 0.972D);
                } else {
                    setMoveSpeedAndMotion(event, mc.player.getBaseMoveSpeed(false) * 0.95D);
                }
            } else if (sprintMode.get().equals("Vanilla")) {
                setMoveSpeedAndMotion(event, mc.player.getBaseMoveSpeed(true, speedAmplifier.get() / 10.0D) * 0.98D);
            } else if (sprintMode.get().equals("None")) {
                setMoveSpeedAndMotion(event, mc.player.getBaseMoveSpeed(false) * (0.95D));
            }
        } else if (isEnabled2()) {
            if (towermoveMode.get().equals("Vanilla")) {
                setPlayerMoveEvent(event);
            } else if (towermoveMode.get().equals("Basic") || towermoveMode.get().equals("Slow")) {
                towerMove(event);
            } else if (towerMode.get().equals("None") && mc.player.onGround) {
                event.setY(mc.player.motionY = 0.42F);
            }

            if (towermoveMode.get().equals("Slow")) {
                setMoveSpeedAndMotion(event, mc.player.getBaseMoveSpeed(false) * (mc.player.onGround ? 0.95D : 0.725D));
            } else if (sprintMode.get().equals("Hypixel")) {
                setMoveSpeedAndMotion(event, mc.player.getBaseMoveSpeed(false) * (mc.player.onGround ? 0.95D : 0.9D));
            } else if (sprintMode.get().equals("Vanilla")) {
                if (noSprint.get()) {
                    setMoveSpeedAndMotion(event, mc.player.getBaseMoveSpeed(false) * 0.98D);
                } else {
                    setMoveSpeedAndMotion(event, mc.player.getBaseMoveSpeed(true, speedAmplifier.get() / 10.0D) * 0.98D);
                }
            }
        } else if (isEnabled3()) {
            if (towerMode.get().equals("Vanilla")) {
                setPlayerMoveEvent(event);
            } else if (towerMode.get().equals("Basic")) {
                towerMove(event);
            } else if (towerMode.get().equals("None") && mc.player.onGround) {
                event.setY(mc.player.motionY = 0.42F);
            }
            event.setMoveSpeed(0.0D);
        }
    }

    /** Mirror of OpenNovoline's {@code PlayerMoveEvent#setMoveSpeedAndMotion(double)}. */
    private void setMoveSpeedAndMotion(MoveEvent event, double moveSpeed) {
        if (mc.player.isMoving()) {
            final double rad = Math.toRadians(mc.player.getMoveYaw());
            event.setX(mc.player.motionX = -(MathHelper.sin(rad) * moveSpeed));
            event.setZ(mc.player.motionZ = MathHelper.cos(rad) * moveSpeed);
        } else {
            event.setX(0.0D);
            event.setZ(0.0D);
        }
    }

    @EventTarget
    public void onJump(JumpEvent event) {
        event.setCancelled(true);
    }

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (event.getState() == PacketEvent.State.OUTGOING) {
            if (event.getPacket() instanceof C07PacketPlayerDigging) {
                final C07PacketPlayerDigging packet = (C07PacketPlayerDigging) event.getPacket();
                if (packet.getStatus() == C07PacketPlayerDigging.Action.RELEASE_USE_ITEM) {
                    event.setCancelled(true);
                }
            } else if (event.getPacket() instanceof C09PacketHeldItemChange && itemSpoof.get()) {
                event.setCancelled(true);
            }
        } else if (event.getPacket() instanceof S29PacketSoundEffect) {
            final S29PacketSoundEffect packet = (S29PacketSoundEffect) event.getPacket();
            if (packet.getSoundName().startsWith("dig.")) {
                event.setCancelled(true);
            }
        }
    }

    @EventTarget
    public void onUpdate(PlayerUpdateEvent event) {
        if (mc.player == null || mc.world == null) {
            return;
        }

        if (countBlocks() == 0) {
            novoline.getNotificationManager().pop("Scaffold", "Out of Blocks", NotificationType.WARNING);
            toggle();
        }
    }

    private ItemStack indicatorIcon() {
        ItemStack selected = mc.player.inventory.getStackInSlot(slot.get() - 1);
        if (isUsableStack(selected)) {
            return selected;
        }
        for (ItemStack stack : mc.player.inventory.mainInventory) {
            if (isUsableStack(stack)) {
                return stack;
            }
        }
        return null;
    }

    BlockIndicator indicator() {
        if (!blockIndicator.get() || mc.world == null) {
            return null;
        }
        int count = countBlocks();
        return count == 0 ? null : new BlockIndicator(count, icon.get() ? indicatorIcon() : null,
                background.get() ? alpha.get() << 24 : 0);
    }

    @EventTarget
    public void onRender2D(Render2DEvent event) {
        BlockIndicator indicator = indicator();
        if (indicator == null) {
            return;
        }
        ScaledResolution sr = event.getResolution();
        FontRenderer font = mc.fontRendererCrack;
        int width = indicator.width(font.getStringWidth(indicator.label));
        int height = indicator.height(font.getHeight());
        int x = (sr.getScaledWidth() - width) / 2;
        int y = sr.getScaledHeight() / 2 + 18;

        if (indicator.background != 0) {
            Gui.drawRect(x, y, x + width, y + height, indicator.background);
        }
        if (indicator.icon != null) {
            RenderHelper.enableGUIStandardItemLighting();
            try {
                mc.getRenderItem().renderItemAndEffectIntoGUI(indicator.icon, x + BlockIndicator.PADDING,
                        y + (height - BlockIndicator.ICON_SIZE) / 2);
            } finally {
                RenderHelper.disableStandardItemLighting();
                GlStateManager.enableAlpha();
                GlStateManager.disableBlend();
            }
        }
        GlStateManager.color(1, 1, 1, 1);
        font.drawString(indicator.label, x + indicator.textOffset(), y + (height - font.getHeight()) / 2,
                0xFFFFFFFF, true);
    }

    static final class BlockIndicator {
        static final int PADDING = 4;
        static final int ICON_SIZE = 16;
        final String label;
        final ItemStack icon;
        final int background;

        BlockIndicator(int count, ItemStack icon, int background) {
            this.label = count + (count == 1 ? " block" : " blocks");
            this.icon = icon;
            this.background = background;
        }

        int textOffset() {
            return PADDING + (icon == null ? 0 : ICON_SIZE + PADDING);
        }

        int width(int textWidth) {
            return textOffset() + textWidth + PADDING;
        }

        int height(int textHeight) {
            return Math.max(textHeight, icon == null ? 0 : ICON_SIZE) + PADDING * 2;
        }
    }

    /* ————— external API ————— */

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public float getPrevYaw() {
        return prevYaw;
    }

    public float getPrevPitch() {
        return prevPitch;
    }

    public boolean renderRotations() {
        return renderRotations.get();
    }

    public boolean safeWalk() {
        return safeWalk.get();
    }

    public int getBlockCount() {
        return countBlocks();
    }

    @Override
    public void onEnable() {
        this.slotSpoofed = false;
        this.pendingHop = false;
        this.yaw = mc.player != null ? mc.player.rotationYaw : 0.0F;
        this.pitch = mc.player != null ? mc.player.rotationPitch : 0.0F;
        this.prevYaw = this.yaw;
        this.prevPitch = this.pitch;
        this.pendingPackets.clear();
        this.timer.reset();

        if (mc.player != null && mc.world != null) {
            if (countBlocks() > 0) {
                checkModule(Speed.class, LongJump.class, Flight.class);
            }
            this.startY = MathHelper.floor_double(mc.player.posY);
            this.sideFacePitch = (float) ThreadLocalRandom.current().nextDouble(74.0D, 78.0D);
            this.upFacePitch = (float) ThreadLocalRandom.current().nextDouble(88.0D, 90.0D);
            if (itemSpoof.get()) {
                if (spoofMode.get().equals("Fake")) {
                    sendPacketNoEvent(new C09PacketHeldItemChange(slot.get() - 1));
                }
            } else {
                this.originalSlot = mc.player.inventory.currentItem;
            }
            this.slotSpoofed = true;
        }
        setSuffix(sprintMode.get().equals("Hypixel") ? "Hypixel" : "");
    }

    @Override
    public void onDisable() {
        this.pendingHop = false;
        if (!pendingPackets.isEmpty()) {
            flushPackets();
        }
        if (slotSpoofed && mc.player != null) {
            if (itemSpoof.get()) {
                if (spoofMode.get().equals("Fake")) {
                    sendPacketNoEvent(new C09PacketHeldItemChange(mc.player.inventory.currentItem));
                }
            } else if (originalSlot != mc.player.inventory.currentItem) {
                mc.player.inventory.currentItem = originalSlot;
            }
        }
        slotSpoofed = false;
    }
}
