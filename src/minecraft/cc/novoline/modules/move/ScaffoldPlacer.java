package cc.novoline.modules.move;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;

import java.util.Arrays;
import java.util.List;

/**
 * Picks the block/face to place a scaffold block against, ported from
 * OpenNovoline's {@code wtf.novoline.module.player.ScaffoldPlacer}.
 */
public final class ScaffoldPlacer {

    private static final List<Block> BLACKLIST = Arrays.asList(
            Blocks.anvil, Blocks.air, Blocks.water, Blocks.fire, Blocks.flowing_water, Blocks.lava,
            Blocks.skull, Blocks.trapped_chest, Blocks.flowing_lava, Blocks.chest,
            Blocks.enchanting_table, Blocks.ender_chest, Blocks.crafting_table);

    private final BlockPos blockPos;
    private final EnumFacing facing;

    public ScaffoldPlacer(BlockPos blockPos, EnumFacing facing) {
        this.blockPos = blockPos;
        this.facing = facing;
    }

    public BlockPos getBlockPos() {
        return this.blockPos;
    }

    public EnumFacing getEnumFacing() {
        return this.facing;
    }

    private static boolean checkBlockPos(BlockPos blockPos) {
        return !BLACKLIST.contains(Minecraft.getInstance().world.getBlockState(blockPos).getBlock());
    }

    /**
     * Looks for a solid block next to the target position and returns it with the
     * face that touches {@code blockPos}.
     */
    public static ScaffoldPlacer createScaffoldPlacer2(BlockPos blockPos) {
        if (blockPos == null || Minecraft.getInstance().world == null) {
            return null;
        }

        if (checkBlockPos(blockPos.add(0, -1, 0))) {
            return new ScaffoldPlacer(blockPos.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(blockPos.add(-1, 0, 0))) {
            return new ScaffoldPlacer(blockPos.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(blockPos.add(1, 0, 0))) {
            return new ScaffoldPlacer(blockPos.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(blockPos.add(0, 0, 1))) {
            return new ScaffoldPlacer(blockPos.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(blockPos.add(0, 0, -1))) {
            return new ScaffoldPlacer(blockPos.add(0, 0, -1), EnumFacing.SOUTH);
        }
        BlockPos pos2 = blockPos.add(-1, 0, 0);
        if (checkBlockPos(pos2.add(0, -1, 0))) {
            return new ScaffoldPlacer(pos2.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(pos2.add(-1, 0, 0))) {
            return new ScaffoldPlacer(pos2.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(pos2.add(1, 0, 0))) {
            return new ScaffoldPlacer(pos2.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(pos2.add(0, 0, 1))) {
            return new ScaffoldPlacer(pos2.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(pos2.add(0, 0, -1))) {
            return new ScaffoldPlacer(pos2.add(0, 0, -1), EnumFacing.SOUTH);
        }
        BlockPos pos3 = blockPos.add(1, 0, 0);
        if (checkBlockPos(pos3.add(0, -1, 0))) {
            return new ScaffoldPlacer(pos3.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(pos3.add(-1, 0, 0))) {
            return new ScaffoldPlacer(pos3.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(pos3.add(1, 0, 0))) {
            return new ScaffoldPlacer(pos3.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(pos3.add(0, 0, 1))) {
            return new ScaffoldPlacer(pos3.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(pos3.add(0, 0, -1))) {
            return new ScaffoldPlacer(pos3.add(0, 0, -1), EnumFacing.SOUTH);
        }
        BlockPos pos4 = blockPos.add(0, 0, 1);
        if (checkBlockPos(pos4.add(0, -1, 0))) {
            return new ScaffoldPlacer(pos4.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(pos4.add(-1, 0, 0))) {
            return new ScaffoldPlacer(pos4.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(pos4.add(1, 0, 0))) {
            return new ScaffoldPlacer(pos4.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(pos4.add(0, 0, 1))) {
            return new ScaffoldPlacer(pos4.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(pos4.add(0, 0, -1))) {
            return new ScaffoldPlacer(pos4.add(0, 0, -1), EnumFacing.SOUTH);
        }
        BlockPos pos5 = blockPos.add(0, 0, -1);
        if (checkBlockPos(pos5.add(0, -1, 0))) {
            return new ScaffoldPlacer(pos5.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(pos5.add(-1, 0, 0))) {
            return new ScaffoldPlacer(pos5.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(pos5.add(1, 0, 0))) {
            return new ScaffoldPlacer(pos5.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(pos5.add(0, 0, 1))) {
            return new ScaffoldPlacer(pos5.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(pos5.add(0, 0, -1))) {
            return new ScaffoldPlacer(pos5.add(0, 0, -1), EnumFacing.SOUTH);
        }
        if (checkBlockPos(pos2.add(0, -1, 0))) {
            return new ScaffoldPlacer(pos2.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(pos2.add(-1, 0, 0))) {
            return new ScaffoldPlacer(pos2.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(pos2.add(1, 0, 0))) {
            return new ScaffoldPlacer(pos2.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(pos2.add(0, 0, 1))) {
            return new ScaffoldPlacer(pos2.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(pos2.add(0, 0, -1))) {
            return new ScaffoldPlacer(pos2.add(0, 0, -1), EnumFacing.SOUTH);
        }
        if (checkBlockPos(pos3.add(0, -1, 0))) {
            return new ScaffoldPlacer(pos3.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(pos3.add(-1, 0, 0))) {
            return new ScaffoldPlacer(pos3.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(pos3.add(1, 0, 0))) {
            return new ScaffoldPlacer(pos3.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(pos3.add(0, 0, 1))) {
            return new ScaffoldPlacer(pos3.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(pos3.add(0, 0, -1))) {
            return new ScaffoldPlacer(pos3.add(0, 0, -1), EnumFacing.SOUTH);
        }
        if (checkBlockPos(pos4.add(0, -1, 0))) {
            return new ScaffoldPlacer(pos4.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(pos4.add(-1, 0, 0))) {
            return new ScaffoldPlacer(pos4.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(pos4.add(1, 0, 0))) {
            return new ScaffoldPlacer(pos4.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(pos4.add(0, 0, 1))) {
            return new ScaffoldPlacer(pos4.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(pos4.add(0, 0, -1))) {
            return new ScaffoldPlacer(pos4.add(0, 0, -1), EnumFacing.SOUTH);
        }
        if (checkBlockPos(pos5.add(0, -1, 0))) {
            return new ScaffoldPlacer(pos5.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(pos5.add(-1, 0, 0))) {
            return new ScaffoldPlacer(pos5.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(pos5.add(1, 0, 0))) {
            return new ScaffoldPlacer(pos5.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(pos5.add(0, 0, 1))) {
            return new ScaffoldPlacer(pos5.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(pos5.add(0, 0, -1))) {
            return new ScaffoldPlacer(pos5.add(0, 0, -1), EnumFacing.SOUTH);
        }
        BlockPos pos10 = blockPos.add(0, -1, 0);
        if (checkBlockPos(pos10.add(0, -1, 0))) {
            return new ScaffoldPlacer(pos10.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(pos10.add(-1, 0, 0))) {
            return new ScaffoldPlacer(pos10.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(pos10.add(1, 0, 0))) {
            return new ScaffoldPlacer(pos10.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(pos10.add(0, 0, 1))) {
            return new ScaffoldPlacer(pos10.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(pos10.add(0, 0, -1))) {
            return new ScaffoldPlacer(pos10.add(0, 0, -1), EnumFacing.SOUTH);
        }
        BlockPos pos11 = pos10.add(1, 0, 0);
        if (checkBlockPos(pos11.add(0, -1, 0))) {
            return new ScaffoldPlacer(pos11.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(pos11.add(-1, 0, 0))) {
            return new ScaffoldPlacer(pos11.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(pos11.add(1, 0, 0))) {
            return new ScaffoldPlacer(pos11.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(pos11.add(0, 0, 1))) {
            return new ScaffoldPlacer(pos11.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(pos11.add(0, 0, -1))) {
            return new ScaffoldPlacer(pos11.add(0, 0, -1), EnumFacing.SOUTH);
        }
        BlockPos pos12 = pos10.add(-1, 0, 0);
        if (checkBlockPos(pos12.add(0, -1, 0))) {
            return new ScaffoldPlacer(pos12.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(pos12.add(-1, 0, 0))) {
            return new ScaffoldPlacer(pos12.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(pos12.add(1, 0, 0))) {
            return new ScaffoldPlacer(pos12.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(pos12.add(0, 0, 1))) {
            return new ScaffoldPlacer(pos12.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(pos12.add(0, 0, -1))) {
            return new ScaffoldPlacer(pos12.add(0, 0, -1), EnumFacing.SOUTH);
        }
        BlockPos pos13 = pos10.add(0, 0, 1);
        if (checkBlockPos(pos13.add(0, -1, 0))) {
            return new ScaffoldPlacer(pos13.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(pos13.add(-1, 0, 0))) {
            return new ScaffoldPlacer(pos13.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(pos13.add(1, 0, 0))) {
            return new ScaffoldPlacer(pos13.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(pos13.add(0, 0, 1))) {
            return new ScaffoldPlacer(pos13.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(pos13.add(0, 0, -1))) {
            return new ScaffoldPlacer(pos13.add(0, 0, -1), EnumFacing.SOUTH);
        }
        BlockPos pos14 = pos10.add(0, 0, -1);
        if (checkBlockPos(pos14.add(0, -1, 0))) {
            return new ScaffoldPlacer(pos14.add(0, -1, 0), EnumFacing.UP);
        }
        if (checkBlockPos(pos14.add(-1, 0, 0))) {
            return new ScaffoldPlacer(pos14.add(-1, 0, 0), EnumFacing.EAST);
        }
        if (checkBlockPos(pos14.add(1, 0, 0))) {
            return new ScaffoldPlacer(pos14.add(1, 0, 0), EnumFacing.WEST);
        }
        if (checkBlockPos(pos14.add(0, 0, 1))) {
            return new ScaffoldPlacer(pos14.add(0, 0, 1), EnumFacing.NORTH);
        }
        if (checkBlockPos(pos14.add(0, 0, -1))) {
            return new ScaffoldPlacer(pos14.add(0, 0, -1), EnumFacing.SOUTH);
        }
        return null;
    }
}
