package cc.novoline.modules.move;

import cc.novoline.modules.ModuleTestClient;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.item.ItemStack;

import static cc.novoline.modules.ModuleTestClient.*;

public final class ScaffoldIndicatorTest {
    public static void main(String[] args) throws Exception {
        ModuleTestClient client = new ModuleTestClient();
        Scaffold scaffold = new Scaffold(client.modules);
        check(scaffold.indicator() == null, "no player");
        EntityPlayerSP player = client.mc.player = allocate(EntityPlayerSP.class);
        player.inventory = new InventoryPlayer(player);
        player.inventoryContainer = new ContainerPlayer(player.inventory, true, player);
        ItemStack[] inventory = player.inventory.mainInventory;
        inventory[0] = new ItemStack(Blocks.sand, 32);
        inventory[1] = new ItemStack(Items.apple, 12);
        inventory[2] = new ItemStack(Blocks.stone, 0);
        player.inventoryContainer.getSlot(0).putStack(new ItemStack(Blocks.planks, 4));
        check(scaffold.indicator() == null, "unusable items and crafting output");

        inventory[20] = new ItemStack(Blocks.stone);
        Scaffold.BlockIndicator one = scaffold.indicator();
        check(one.label.equals("1 block") && one.icon == inventory[20], "inventory fallback");
        inventory[3] = new ItemStack(Blocks.planks, 10);
        inventory[4] = new ItemStack(Blocks.wool, 8);
        Scaffold.BlockIndicator many = scaffold.indicator();
        check(many.label.equals("19 blocks") && many.icon == inventory[4], "configured slot");
        check(many.background == 0x78000000 && many.height(9) == 24, "default background and icon");
        setting(scaffold, "SF_SLOT").setSliderValue(1);
        setting(scaffold, "SF_BLOCK_INDICATOR_ALPHA").setSliderValue(255);
        check(scaffold.indicator().background == 0xFF000000 && scaffold.indicator().icon == inventory[3],
                "opaque background and hotbar fallback");
        setting(scaffold, "SF_BLOCK_INDICATOR_BACKGROUND").setCheckBoxValue(false);
        check(scaffold.indicator().background == 0 && scaffold.indicator().icon != null, "independent background");
        setting(scaffold, "SF_BLOCK_INDICATOR_ICON").setCheckBoxValue(false);
        Scaffold.BlockIndicator text = scaffold.indicator();
        check(text.icon == null && text.width(45) == 53 && many.width(45) == 73, "no phantom icon gap");
        check(text.height(9) == 17 && text.height(22) == 30, "font height");
        setting(scaffold, "SF_BLOCK_INDICATOR").setCheckBoxValue(false);
        check(scaffold.indicator() == null && scaffold.getBlockCount() == 19, "hidden HUD keeps usable count");
        System.out.println("PASS Scaffold indicator");
    }
}
