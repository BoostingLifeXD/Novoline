package cc.novoline.utils;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

/**
 * Item helpers used by the ported Myau Scaffold. Ported from OpenMyau's
 * {@code myau.util.ItemUtil}.
 */
public class ItemUtil {

    private static final Minecraft mc = Minecraft.getInstance();

    public static boolean isBlock(ItemStack itemStack) {
        if (itemStack == null || itemStack.stackSize < 1) {
            return false;
        }
        Item item = itemStack.getItem();
        if (item instanceof ItemBlock) {
            return isContainerBlock((ItemBlock) item);
        }
        return false;
    }

    public static boolean isContainerBlock(ItemBlock itemBlock) {
        Block block = itemBlock.getBlock();
        if (BlockUtil.isContainer(block)) return false;
        return BlockUtil.isStairs(block);
    }

    public static boolean isHoldingBlock() {
        return isBlock(mc.player.getHeldItem());
    }

    public static boolean hasHoldItem() {
        ItemStack itemStack = mc.player.getHeldItem();
        return itemStack != null && itemStack.stackSize >= 1;
    }
}
