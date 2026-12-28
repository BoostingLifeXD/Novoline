package cc.novoline.modules.anticheat;

import net.minecraft.block.Block;
import net.minecraft.block.BlockAir;
import net.minecraft.block.BlockLadder;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;

/**
 * Ground/void/team helpers lifted from RavenBS's {@code keystrokesmod.utility.Utils}
 * and {@code BlockUtils}, reduced to the methods the anticheat needs.
 */
public final class AnticheatUtils {

    private static final Minecraft mc = Minecraft.getInstance();

    private AnticheatUtils() {
    }

    /** Current client tick in milliseconds. */
    public static long now() {
        return System.currentTimeMillis();
    }

    /** @return milliseconds between two timestamps. */
    public static long timeBetween(long from, long to) {
        final long difference = from <= to ? to - from : from - to;
        return difference < 0 ? Long.MAX_VALUE : difference;
    }

    /** True when every block from y down to bedrock is air. */
    public static boolean overVoid(double posX, double posY, double posZ) {
        if (mc.world == null || !isFinite(posX) || !isFinite(posY) || !isFinite(posZ) || posY < 0) {
            return false;
        }

        final int startY = Math.min(255, MathHelper.floor_double(posY));
        for (int i = startY; i > -1; i--) {
            if (!(getBlock(new BlockPos(posX, i, posZ)) instanceof BlockAir)) {
                return false;
            }
        }
        return true;
    }

    /** True when the entity is on a ladder while airborne. */
    public static boolean onLadder(Entity entity) {
        if (entity == null || mc.world == null
                || !isFinite(entity.posX) || !isFinite(entity.posY) || !isFinite(entity.posZ)) {
            return false;
        }
        final int posX = MathHelper.floor_double(entity.posX);
        final int posY = MathHelper.floor_double(entity.posY - 0.20000000298023224D);
        final int posZ = MathHelper.floor_double(entity.posZ);
        final Block block = getBlock(new BlockPos(posX, posY, posZ));
        return block instanceof BlockLadder && !entity.onGround;
    }

    /** Distance in blocks from the entity to the first solid block below it. */
    public static double distanceToGround(Entity entity) {
        if (entity == null || mc.world == null
                || !isFinite(entity.posX) || !isFinite(entity.posY) || !isFinite(entity.posZ)) {
            return -1;
        }

        if (entity.onGround) {
            return 0;
        }
        double fallDistance = -1;
        double y = entity.posY;

        if (entity.posY % 1 == 0) {
            y--;
        }

        final int startY = Math.min(255, MathHelper.floor_double(y));
        for (int i = startY; i > -1; i--) {
            final BlockPos blockPos = new BlockPos(entity.posX, i, entity.posZ);
            final Block block = getBlock(blockPos);
            if (block == null) {
                return -1;
            }
            if (!isPlaceableBlock(block)) {
                fallDistance = y - i;
                break;
            }
        }
        return fallDistance < 0 ? -1 : fallDistance - 1;
    }

    /** True when a block position is free for the player to occupy. */
    public static boolean isPlaceable(BlockPos blockPos) {
        if (blockPos == null) {
            return false;
        }

        return isPlaceableBlock(getBlock(blockPos));
    }

    public static Block getBlock(BlockPos blockPos) {
        if (blockPos == null || mc.world == null) {
            return null;
        }
        if (!mc.world.isBlockLoaded(blockPos)) {
            return null;
        }
        return mc.world.getBlockState(blockPos).getBlock();
    }

    private static boolean isPlaceableBlock(Block block) {
        return block != null && (block instanceof BlockAir
                || block.getMaterial() == null || !block.getMaterial().isSolid());
    }

    /**
     * Lightweight bot filter: mirrors the generic checks from RavenBS's AntiBot
     * without pulling in its module system.
     */
    public static boolean isInvalidTarget(Entity entity) {
        if (!(entity instanceof net.minecraft.entity.player.EntityPlayer)) {
            return true;
        }
        final net.minecraft.entity.player.EntityPlayer player = (net.minecraft.entity.player.EntityPlayer) entity;

        if (player.isDead || player.getName() == null || player.getName().isEmpty()
                || player.getUniqueID() == null) {
            return true;
        }
        // Bot entities frequently have no health variation and an NPC-style UUID.
        return player.getUniqueID().version() == 2;
    }

    /** Converts {@code §} colour codes to plain text. */
    public static String stripColor(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        return net.minecraft.util.StringUtils.stripControlCodes(s);
    }

    private static boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

}
