package cc.novoline.modules;

import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.events.events.PlayerUpdateEvent;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.modules.combat.KillAura;
import cc.novoline.modules.move.LongJump;
import cc.novoline.modules.move.Scaffold;
import cc.novoline.modules.visual.ClickGUI;
import cc.novoline.modules.visual.HUD;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;

import java.lang.reflect.Field;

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
        Connection connection = new Connection();
        Field field = EntityPlayerSP.class.getDeclaredField("connection");
        field.setAccessible(true);
        field.set(player, connection);
        client.mc.playerController = new PlayerControllerMP(client.mc, connection);

        KillAura aura = client.modules.getModule(KillAura.class);
        aura.getAutoBlock().set(true);
        // Exercise blocking without entering the timer-driven attack path.
        aura.getRange().set(3.0D);
        aura.getBlockRange().set(5.0D);
        target.posX = 4.0D;
        aura.enable();
        aura.setTarget(target);
        MotionUpdateEvent pre = new MotionUpdateEvent(MotionUpdateEvent.State.PRE);
        MotionUpdateEvent post = new MotionUpdateEvent(MotionUpdateEvent.State.POST);
        check(aura.shouldBlock() && !aura.shouldAttack(), "target in block range only");
        aura.onMotions(post);
        check(player.getItemInUse() == sword && player.isBlocking(), "use the held sword locally");
        check(connection.blocks == 1 && connection.releases == 0 && player.swings == 0,
                "block once without attacking an out-of-range target");

        aura.setTarget(null);
        aura.onMotions(pre);
        check(!aura.shouldBlock() && connection.releases == 1, "release on PRE after losing target");
        aura.onMotions(post);
        aura.onMotions(pre);
        check(connection.blocks == 1 && connection.releases == 1, "no repeated block or release without target");

        // Releasing on the wire does not end local item use.
        player.clearItemInUse();
        player.setItemInUse(sword, 100);
        aura.setTarget(target);
        aura.onMotions(post);
        aura.disable();
        check(player.getItemInUse() == sword && player.getItemInUseCount() == 100, "preserve manual block");
        check(connection.blocks == 2 && connection.releases == 2, "release active block on disable");
        player.clearItemInUse();

        aura.enable();
        aura.setTarget(target);
        aura.getTargetList().add(target);
        aura.onMotions(post);
        ItemStack food = player.inventory.mainInventory[0] = new ItemStack(Items.apple);
        player.setItemInUse(food, 20);
        aura.disable();
        check(connection.blocks == 3 && connection.releases == 3, "release previous block after switching items");
        check(player.getItemInUse() == food && player.getItemInUseCount() == 20, "preserve replacement item");
        check(aura.getTarget() == null && aura.getTargetList().isEmpty(), "clear targets on disable");
        // A running client removes disabled modules after the HUD's exit animation.
        client.modules.getAbstractModules().remove(aura);

        LongJump jump = client.modules.getModule(LongJump.class);
        setting(jump, "LJ_MODE").setComboBoxValue("OldNCPDamage");
        setting(jump, "LJ_OLDNCP_INSTANT").setCheckBoxValue(false);
        player.jumpMovementFactor = 0.03F;
        jump.enable();
        jump.onUpdate(new PlayerUpdateEvent());
        check(jump.isEnabled() && player.jumpMovementFactor == 0.0F, "suspend movement while waiting for damage");
        client.mc.player = target;
        target.jumpMovementFactor = 0.04F;
        jump.onTick(new TickUpdateEvent());
        check(!jump.isEnabled() && player.jumpMovementFactor == 0.03F && target.jumpMovementFactor == 0.04F,
                "restore only the original player");
        System.out.println("PASS sword block packets, local item use and original player restoration");
    }

    private static final class Player extends EntityPlayerSP {
        int swings;
        Player() { super(null, null, null, null); }
        @Override public boolean isEntityAlive() { return !isDead; }
        @Override public boolean canEntityBeSeen(Entity entity) { return true; }
        @Override public void swingItem() { swings++; }
    }

    private static final class Connection extends NetHandlerPlayClient {
        int blocks, releases;
        Connection() { super(null, null, null, null); }

        @Override public void sendPacketNoEvent(Packet packet) {
            if (packet instanceof C08PacketPlayerBlockPlacement) {
                C08PacketPlayerBlockPlacement use = (C08PacketPlayerBlockPlacement) packet;
                check(use.getPlacedBlockDirection() == 255 && use.getStack().getItem() == Items.iron_sword,
                        "use the held sword in air");
                blocks++;
            } else if (packet instanceof C07PacketPlayerDigging
                    && ((C07PacketPlayerDigging) packet).getStatus() == C07PacketPlayerDigging.Action.RELEASE_USE_ITEM) {
                releases++;
            } else {
                throw new AssertionError("Unexpected packet " + packet.getClass().getSimpleName());
            }
        }
    }
}
