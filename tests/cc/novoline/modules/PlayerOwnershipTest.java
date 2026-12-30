package cc.novoline.modules;

import cc.novoline.events.events.LoadWorldEvent;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.modules.combat.KillAura;
import cc.novoline.modules.move.LongJump;
import cc.novoline.modules.move.Scaffold;
import cc.novoline.modules.visual.ClickGUI;
import cc.novoline.modules.visual.HUD;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import static cc.novoline.modules.ModuleTestClient.*;

public final class PlayerOwnershipTest {
    public static void main(String[] args) throws Exception {
        ModuleTestClient client = new ModuleTestClient();
        client.modules.register("hud", HUD::new);
        client.modules.register("click_gui", ClickGUI::new);
        client.modules.register("scaffold", Scaffold::new);
        client.modules.register("kill_aura", KillAura::new);
        client.modules.register("long-jump", LongJump::new);
        Player player = allocate(Player.class);
        Player target = allocate(Player.class);
        client.mc.player = player;
        player.worldObj = target.worldObj = client.mc.world;
        player.inventory = new InventoryPlayer(player);
        ItemStack sword = player.inventory.mainInventory[0] = new ItemStack(Items.iron_sword);
        Controller controller = new Controller();
        client.mc.playerController = controller;

        KillAura aura = client.modules.getModule(KillAura.class);
        aura.getAutoBlock().set(true);
        aura.enable();
        aura.setTarget(target);
        MotionUpdateEvent post = new MotionUpdateEvent(MotionUpdateEvent.State.POST);
        aura.onMotions(post);
        check(aura.isAutoBlocking() && controller.starts == 1, "started once");
        client.mc.objectMouseOver = new MovingObjectPosition(player);
        aura.onMotions(new MotionUpdateEvent(MotionUpdateEvent.State.PRE));
        aura.onMotions(post);
        check(player.swings == 0 && controller.starts == 1 && controller.stops == 0, "no hit or wrong hit");

        aura.setTarget(null);
        aura.onMotions(post);
        check(controller.stops == 1 && !player.isUsingItem() && !aura.isAutoBlocking(), "release on lost target");
        player.setItemInUse(sword, 100);
        aura.setTarget(target);
        aura.onMotions(post);
        aura.disable();
        check(player.getItemInUse() == sword && controller.stops == 1, "preserve manual block");
        player.clearItemInUse();

        aura.enable();
        aura.setTarget(target);
        aura.onMotions(post);
        ItemStack food = player.inventory.mainInventory[0] = new ItemStack(Items.apple);
        player.setItemInUse(food, 20);
        aura.onLoadWorld(new LoadWorldEvent());
        aura.disable();
        check(player.getItemInUse() == food && controller.stops == 1 && aura.getTarget() == null, "replacement item");
        // A running client removes disabled modules after the HUD's exit animation.
        client.modules.getAbstractModules().remove(aura);

        LongJump jump = client.modules.getModule(LongJump.class);
        setting(jump, "LJ_MODE").setComboBoxValue("OldNCPDamage");
        player.jumpMovementFactor = 0.03F;
        jump.enable();
        player.jumpMovementFactor = 0.01F;
        client.mc.player = target;
        target.jumpMovementFactor = 0.04F;
        jump.onTick(new TickUpdateEvent());
        check(!jump.isEnabled() && player.jumpMovementFactor == 0.03F && target.jumpMovementFactor == 0.04F,
                "restore only the original player");
        System.out.println("PASS sword use ownership, missed hits and replacement players");
    }

    private static final class Player extends EntityPlayerSP {
        int swings;
        Player() { super(null, null, null, null); }
        @Override public boolean isEntityAlive() { return !isDead; }
        @Override public boolean canEntityBeSeen(Entity entity) { return true; }
        @Override public void swingItem() { swings++; }
        @Override public void setSprinting(boolean sprint) {}
    }

    private static final class Controller extends PlayerControllerMP {
        int starts, stops;
        Controller() { super(null, null); }
        @Override public boolean isBreakingBlock() { return false; }
        @Override public boolean sendUseItem(EntityPlayer player, World world, ItemStack stack) {
            starts++;
            player.setItemInUse(stack, 100);
            return false;
        }
        @Override public void onStoppedUsingItem(EntityPlayer player) {
            stops++;
            player.clearItemInUse();
        }
    }
}
