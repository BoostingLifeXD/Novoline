package cc.novoline.utils;

import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

/**
 * Block helpers used by the ported Myau Scaffold. Ported from OpenMyau's
 * {@code myau.util.BlockUtil}.
 */
public class BlockUtil {

    public static boolean isReplaceable(BlockPos blockPos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.world == null || blockPos == null) return false;
        return isReplaceable(mc.world.getBlockState(blockPos));
    }

    /** Checks the default state when no world position is available. */
    public static boolean isReplaceable(Block block) {
        return block != null && isReplaceable(block.getDefaultState());
    }

    private static boolean isReplaceable(IBlockState state) {
        Block block = state.getBlock();
        return block.getMaterial().isReplaceable()
                && (!(block instanceof BlockSnow) || state.getValue(BlockSnow.LAYERS) == 1);
    }

    public static boolean isContainer(BlockPos blockPos) {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.world != null && blockPos != null
                && isContainer(mc.world.getBlockState(blockPos).getBlock());
    }

    public static boolean isContainer(Block block) {
        if (block instanceof BlockContainer) return true;
        if (block instanceof BlockWorkbench) return true;
        if (block instanceof BlockAnvil) return true;
        if (block instanceof BlockBed) return true;
        if (block instanceof BlockDoor) {
            if (block.getMaterial() != Material.iron) return true;
        }
        if (block instanceof BlockTrapDoor) return true;
        if (block instanceof BlockFenceGate) return true;
        if (block instanceof BlockFence) return true;
        if (block instanceof BlockButton) return true;
        if (block instanceof BlockLever) return true;
        return block instanceof BlockJukebox;
    }

    public static boolean isStairs(Block block) {
        if (block == null) return false;
        if (block instanceof BlockStairs) return false;
        if (block instanceof BlockSlab) return false;
        if (block instanceof BlockEndPortalFrame) return false;
        if (block instanceof BlockEndPortal) return false;
        if (block instanceof BlockVine) return false;
        if (block instanceof BlockPumpkin) return false;
        if (block instanceof BlockCactus) return false;
        if (block instanceof BlockBush) return false;
        if (block instanceof BlockFalling) return false;
        if (block instanceof BlockWeb) return false;
        if (block instanceof BlockPane) return false;
        if (block instanceof BlockCarpet) return false;
        if (block instanceof BlockSnow) return false;
        if (block instanceof BlockFence) return false;
        if (block instanceof BlockFenceGate) return false;
        if (block instanceof BlockWall) return false;
        if (block instanceof BlockLadder) return false;
        if (block instanceof BlockTorch) return false;
        if (block instanceof BlockRedstoneWire) return false;
        if (block instanceof BlockRedstoneDiode) return false;
        if (block instanceof BlockBasePressurePlate) return false;
        if (block instanceof BlockTripWire) return false;
        if (block instanceof BlockTripWireHook) return false;
        if (block instanceof BlockRailBase) return false;
        if (block instanceof BlockSlime) return false;
        return !(block instanceof BlockTNT);
    }

    public static Vec3 getHitVec(BlockPos blockPos, EnumFacing enumFacing, float yaw, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || blockPos == null || enumFacing == null) return null;
        if (mc.playerController != null) {
            MovingObjectPosition hit = RotationUtil.rayTrace(yaw, pitch,
                    mc.playerController.getBlockReachDistance(), 1.0f);
            if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                    && blockPos.equals(hit.getBlockPos()) && hit.facing == enumFacing) {
                return hit.hitVec;
            }
        }
        return getClickVec(blockPos, enumFacing);
    }

    public static Vec3 getClickVec(BlockPos blockPos, EnumFacing enumFacing) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.world == null || blockPos == null || enumFacing == null) return null;
        Block block = mc.world.getBlockState(blockPos).getBlock();
        block.setBlockBoundsBasedOnState(mc.world, blockPos);
        Vec3 vec3 = new Vec3(
                blockPos.getX() + randomWithin(block.getBlockBoundsMinX(), block.getBlockBoundsMaxX()),
                blockPos.getY() + randomWithin(block.getBlockBoundsMinY(), block.getBlockBoundsMaxY()),
                blockPos.getZ() + randomWithin(block.getBlockBoundsMinZ(), block.getBlockBoundsMaxZ()));

        switch (enumFacing) {
            case UP:
                return new Vec3(vec3.xCoord, (double) blockPos.getY() + block.getBlockBoundsMaxY(), vec3.zCoord);
            case NORTH:
                return new Vec3(vec3.xCoord, vec3.yCoord, (double) blockPos.getZ() + block.getBlockBoundsMinZ());
            case EAST:
                return new Vec3((double) blockPos.getX() + block.getBlockBoundsMaxX(), vec3.yCoord, vec3.zCoord);
            case SOUTH:
                return new Vec3(vec3.xCoord, vec3.yCoord, (double) blockPos.getZ() + block.getBlockBoundsMaxZ());
            case WEST:
                return new Vec3((double) blockPos.getX() + block.getBlockBoundsMinX(), vec3.yCoord, vec3.zCoord);
            default:
                return new Vec3(vec3.xCoord, (double) blockPos.getY() + block.getBlockBoundsMinY(), vec3.zCoord);
        }
    }

    private static double randomWithin(double min, double max) {
        return min + (max - min) * Math.random();
    }
}
