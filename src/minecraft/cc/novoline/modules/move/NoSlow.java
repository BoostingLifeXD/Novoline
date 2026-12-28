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
import cc.novoline.modules.configurations.property.object.ListProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.configurations.property.object.StringProperty;
import cc.novoline.utils.notifications.NotificationType;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemBucketMilk;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.network.play.client.C0FPacketConfirmTransaction;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import org.checkerframework.checker.nullness.qual.NonNull;

/**
 * NoSlow, ported from OpenNovoline's {@code wtf.novoline.module.movement.NoSlowDown}.
 */
public final class NoSlow extends AbstractModule {

    @Property("mode")
    private final StringProperty mode = PropertyFactory.createString("Hypixel").acceptableValues("NCP", "Vanilla", "Hypixel");

    @Property("items")
    private final ListProperty<String> items = PropertyFactory.<String>createList("Sword", "Consumables")
            .acceptableValues("Bow", "Sword", "Consumables");

    /* state */
    private boolean flag;

    public NoSlow(@NonNull ModuleManager moduleManager) {
        super(moduleManager, EnumModuleType.MOVEMENT, "NoSlow", "No Slow");
        Manager.put(new Setting("NS_MODE", "Mode", SettingType.COMBOBOX, this, this.mode));
        Manager.put(new Setting("NS_ITEMS", "Items", SettingType.SELECTBOX, this, this.items));
    }

    /* item checks (OpenNovoline): item spoof stack for the sword hypixel path */

    private ItemStack fakeSwordStack() {
        final ItemStack stack = new ItemStack(Items.diamond_sword);
        return stack;
    }

    public boolean isUsingBow() {
        if (!this.isEnabled() || mc.player == null || !this.items.contains("Bow")) {
            return false;
        }
        final ItemStack held = mc.player.getHeldItem();
        return mc.gameSettings.keyBindUseItem.isKeyDown()
                && mc.player.inventory.hasItem(Items.arrow)
                && held != null
                && held.getItem() instanceof ItemBow;
    }

    public boolean isBlockingSword() {
        if (!this.isEnabled() || mc.player == null) {
            return false;
        }
        final KillAura killAura = getModule(KillAura.class);

        if (killAura.shouldBlock() || isEnabled(Scaffold.class)) {
            return false;
        } else if (!this.items.contains("Sword")) {
            return false;
        }

        final ItemStack held = mc.player.getHeldItem();
        return mc.gameSettings.keyBindUseItem.isKeyDown() && held != null && held.getItem() instanceof ItemSword;
    }

    public boolean isConsuming() {
        if (!this.isEnabled() || mc.player == null || !this.items.contains("Consumables")) {
            return false;
        }

        final ItemStack held = mc.player.getHeldItem();
        return mc.gameSettings.keyBindUseItem.isKeyDown()
                && held != null
                && (held.getItem() instanceof ItemFood
                        && (mc.player.getFoodStats().needFood() || held.getItem() == Items.golden_apple || held.getItem() == Items.golden_carrot)
                    || held.getItem() instanceof ItemBucketMilk
                    || held.getItem() instanceof ItemPotion && !ItemPotion.isSplash(held.getMetadata()));
    }

    public boolean isModeForBow(String check) {
        return this.mode.get().equals(check) && this.isUsingBow();
    }

    public boolean isModeForConsumable(String check) {
        return this.mode.get().equals(check) && this.isConsuming();
    }

    public boolean isModeForSword(String check) {
        return this.mode.get().equals(check) && this.isBlockingSword();
    }

    public boolean isInteractableBlock(BlockPos blockPos) {
        if (mc.world == null || blockPos == null) {
            return false;
        }
        final Block block = mc.world.getBlockState(blockPos).getBlock();
        return block == Blocks.chest
                || block == Blocks.crafting_table
                || block == Blocks.dropper
                || block == Blocks.dispenser
                || block == Blocks.trapped_chest
                || block == Blocks.furnace
                || block == Blocks.hopper
                || block == Blocks.command_block
                || block == Blocks.ender_chest;
    }

    /* events */

    @EventTarget
    public void onSlowdown(SlowdownEvent event) {
        if (this.isBlockingSword() || this.isConsuming() || this.isUsingBow()) {
            event.setCancelled(true);
        }
    }

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        setSuffix(this.mode.get());
    }

    /*@EventTarget
    public void onSetting(SettingEvent event) {
        if (event.getSettingName().equals("NS_MODE") && !this.mode.get().equals("Hypixel")) {
            novoline.getNotificationManager().pop(getDisplayName(),
                    "Mode was set to HYPIXEL due to unstable " + this.mode.get() + " bypass", 3500, NotificationType.WARNING);
            this.mode.set("Hypixel");
        }
    }*/

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (event.getState() != PacketEvent.State.OUTGOING) {
            return;
        }

        if (event.getPacket() instanceof C08PacketPlayerBlockPlacement) {
            final C08PacketPlayerBlockPlacement packet = (C08PacketPlayerBlockPlacement) event.getPacket();

            if (packet.getPlacedBlockDirection() == 255 && this.mode.get().equals("Hypixel")
                    && (this.isConsuming() || this.isUsingBow() || this.isBlockingSword())) {
                event.setCancelled(true);
            }
        } else if (event.getPacket() instanceof C07PacketPlayerDigging) {
            final C07PacketPlayerDigging packet = (C07PacketPlayerDigging) event.getPacket();

            if (packet.getStatus() == C07PacketPlayerDigging.Action.RELEASE_USE_ITEM && this.flag) {
                event.setCancelled(true);
            }
        }
    }

    @EventTarget(cc.novoline.events.types.Priority.HIGHEST)
    public void onMotionUpdate(MotionUpdateEvent event) {
        if (mc.player == null || mc.world == null || event.getState() == null
                || (event.getState() != MotionUpdateEvent.State.PRE
                && event.getState() != MotionUpdateEvent.State.POST)) {
            return;
        }

        if (this.isModeForSword("NCP")) {
            if (event.getState() == MotionUpdateEvent.State.PRE) {
                this.unblock();
            } else {
                sendPacketNoEvent(new C08PacketPlayerBlockPlacement(mc.player.getHeldItem()));
            }
        } else if (!this.isModeForConsumable("Hypixel") && !this.isModeForBow("Hypixel")) {
            if (this.isModeForSword("Hypixel")) {
                if (event.getState() == MotionUpdateEvent.State.POST) {
                    sendPacketNoEvent(new C08PacketPlayerBlockPlacement(this.fakeSwordStack()));
                    this.flag = true;
                }
            } else if (this.flag) {
                this.transactionThenUnblock();
                this.flag = false;
            }
        } else if (mc.player.getNearestBlockPos() != null && mc.player.getItemInUseDuration() == 1) {
            final BlockPos nearestBlockPos = mc.player.getNearestBlockPos();

            if (event.getState() == MotionUpdateEvent.State.PRE) {
                final float[] rotations = cc.novoline.utils.RotationUtil.getRotationsToBlock(nearestBlockPos);
                event.setYaw(rotations[0]);
                event.setPitch(rotations[1]);
            } else {
                final EnumFacing facing = createEnumFacing(nearestBlockPos);
                if (facing == null) {
                    return;
                }
                final float[] hit = cc.novoline.utils.RotationUtil.getHitVecOffset(nearestBlockPos, facing);
                sendPacketNoEvent(new C08PacketPlayerBlockPlacement(nearestBlockPos,
                        mc.isSingleplayer() ? 255 : facing.getIndex(), mc.player.getHeldItem(), hit[0], hit[1], hit[2]));
            }
        }
    }

    /** OpenNovoline's {@code ModuleRegistry#unblock}. */
    private void unblock() {
        if (mc.player == null) {
            return;
        }

        final int current = mc.player.inventory.currentItem;
        if (cc.novoline.utils.ServerUtils.isHypixel()) {
            final int next = current < 8 ? current + 1 : current - 1;
            sendPacketNoEvent(new C09PacketHeldItemChange(next));
            sendPacketNoEvent(new C09PacketHeldItemChange(current));
        } else {
            sendPacketNoEvent(new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, EnumFacing.DOWN));
        }
    }

    /** OpenNovoline's {@code ModuleRegistry#transactionThenUnblock}. */
    private void transactionThenUnblock() {
        if (mc.player == null || mc.world == null) {
            return;
        }

        if (cc.novoline.utils.ServerUtils.isHypixel()) {
            final C0FPacketConfirmTransaction packet = new C0FPacketConfirmTransaction(
                    mc.player.openContainer.windowId, mc.player.getInventoryTransaction(), true);
            sendPacketNoEvent(packet);
        } else {
            sendPacketNoEvent(new net.minecraft.network.play.client.C02PacketUseEntity(
                    new net.minecraft.entity.passive.EntityPig(mc.world), net.minecraft.network.play.client.C02PacketUseEntity.Action.ATTACK));
        }
        this.unblock();
    }

    /** OpenNovoline's {@code Block#createEnumFacing}. */
    private EnumFacing createEnumFacing(BlockPos blockPos) {
        if (mc.player == null || mc.world == null || blockPos == null) {
            return null;
        }
        EnumFacing facing = null;
        final Block above = mc.world.getBlockState(blockPos.add(0, 1, 0)).getBlock();

        if (!(above.getMaterial().blocksMovement() && above.isFullCube())) {
            facing = EnumFacing.UP;
        }

        final MovingObjectPosition mop = mc.world.rayTraceBlocks(
                new Vec3(mc.player.posX, mc.player.posY + mc.player.getEyeHeight(), mc.player.posZ),
                new Vec3(blockPos.getX() + 0.5D, blockPos.getY(), blockPos.getZ() + 0.5D));

        return mop != null ? mop.facing : facing;
    }

    @Override
    public void onEnable() {
        this.flag = false;
        setSuffix(this.mode.get());
        super.onEnable();
    }

    @Override
    public void onDisable() {
        if (this.flag) {
            this.transactionThenUnblock();
            this.flag = false;
        }
    }
}
