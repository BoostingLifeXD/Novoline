package cc.novoline.modules.player;

import net.minecraft.block.BlockBed;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;

import java.util.ArrayList;
import java.util.List;

/** Checks that both blocks of a bed resolve to the same whitelist position. */
public final class BedBreakerWhitelistTest {
    public static void main(String[] args) {
        final BlockPos head = new BlockPos(10, 64, 10);
        final List<BlockPos> whitelist = new ArrayList<>();
        whitelist.add(head);

        final BlockPos foot = head.offset(EnumFacing.WEST);
        if (whitelist.contains(foot)) {
            throw new AssertionError("test setup unexpectedly matched the raw foot position");
        }
        if (!whitelist.contains(BedBreaker.getBedHeadPosition(
                foot, BlockBed.EnumPartType.FOOT, EnumFacing.EAST))) {
            throw new AssertionError("foot did not resolve to the whitelisted head");
        }
        if (!head.equals(BedBreaker.getBedHeadPosition(
                head, BlockBed.EnumPartType.HEAD, EnumFacing.EAST))) {
            throw new AssertionError("head position was changed");
        }

        System.out.println("PASS BedBreaker whitelist bed-part normalization");
    }
}
