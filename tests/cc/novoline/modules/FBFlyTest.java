package cc.novoline.modules;

import cc.novoline.events.events.LoadWorldEvent;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.modules.move.FBFly;
import cc.novoline.modules.visual.ClickGUI;
import cc.novoline.modules.visual.HUD;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S0EPacketSpawnObject;
import net.minecraft.network.play.server.S27PacketExplosion;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;

import java.lang.reflect.Field;
import java.util.Collections;

import static cc.novoline.modules.ModuleTestClient.*;

public final class FBFlyTest {
    public static void main(String[] args) throws Exception {
        ModuleTestClient client = new ModuleTestClient();
        client.modules.register("hud", HUD::new);
        client.modules.register("click_gui", ClickGUI::new);
        client.modules.register("fb_fly", FBFly::new);
        FBFly fly = client.modules.getModule(FBFly.class);
        EntityPlayerSP player = client.mc.player = allocate(EntityPlayerSP.class);
        player.onGround = true;
        InventoryPlayer inventory = player.inventory = new InventoryPlayer(player);
        Connection connection = allocate(Connection.class);
        Field field = EntityPlayerSP.class.getDeclaredField("connection");
        field.setAccessible(true);
        field.set(player, connection);
        MotionUpdateEvent pre = new MotionUpdateEvent(MotionUpdateEvent.State.PRE);
        setting(fly, "FBF_HIDE").setCheckBoxValue(true);

        inventory.mainInventory[3] = new ItemStack(Items.fire_charge, 0);
        fly.enable();
        fly.onMotion(pre);
        check(!fly.isEnabled() && inventory.currentItem == 0, "no usable charge");
        inventory.mainInventory[3] = new ItemStack(Items.fire_charge);
        fly.enable();
        fly.onMotion(pre);
        check(inventory.currentItem == 3, "selected charge");
        inventory.currentItem = 6;
        fly.onMotion(pre);
        check(!fly.isEnabled() && inventory.currentItem == 6 && connection.sends == 0, "respect manual selection");
        fly.enable();
        fly.onMotion(pre);
        inventory.mainInventory[3] = new ItemStack(Items.apple);
        fly.onMotion(pre);
        check(!fly.isEnabled() && inventory.currentItem == 6 && connection.sends == 0, "never use replacement");

        inventory.mainInventory[3] = new ItemStack(Items.fire_charge);
        fly.enable();
        fly.onMotion(pre);
        fly.onWorldChange(new LoadWorldEvent());
        check(!fly.isEnabled() && inventory.currentItem == 6, "world cleanup");
        fly.enable();
        fly.onMotion(pre);
        S29PacketSoundEffect sound = new S29PacketSoundEffect("random.explode", 0, 0, 0, 1, 1);
        check(!cancelled(fly, sound), "before use");
        fly.onMotion(pre);
        check(cancelled(fly, sound), "local sound");
        check(!cancelled(fly, new S29PacketSoundEffect("random.explode", 50, 0, 0, 1, 1)), "distant explosion");
        check(!cancelled(fly, new S29PacketSoundEffect("random.pop", 0, 0, 0, 1, 1)), "unrelated sound");
        check(!cancelled(fly, new S0EPacketSpawnObject()), "keep object spawns");
        check(!cancelled(fly, new S27PacketExplosion(0, 0, 0, 1, Collections.singletonList(BlockPos.ORIGIN), null)),
                "keep block updates");
        setting(fly, "FBF_HIDE").setCheckBoxValue(false);
        check(!cancelled(fly, sound), "unmuted");
        for (int i = 0; i < 6; i++) fly.onMotion(pre);
        check(connection.sends == 1 && inventory.currentItem == 6, "one use and delayed cleanup");
        fly.disable();

        fly.enable();
        fly.onMotion(pre);
        EntityPlayerSP replacement = client.mc.player = allocate(EntityPlayerSP.class);
        replacement.inventory = new InventoryPlayer(replacement);
        fly.onTick(new TickUpdateEvent());
        check(!fly.isEnabled() && replacement.inventory.currentItem == 0, "never restore into another player");
        System.out.println("PASS FBFly inventory, lifecycle and effect filtering");
    }

    private static boolean cancelled(FBFly fly, Packet<?> packet) {
        PacketEvent event = new PacketEvent(packet, PacketEvent.State.INCOMING);
        fly.onPacket(event);
        return event.isCancelled();
    }

    private static final class Connection extends NetHandlerPlayClient {
        int sends;
        Connection() { super(null, null, null, null); }
        @Override public void sendPacketNoEvent(Packet packet) { sends++; }
    }
}
