package cc.novoline.modules;

import cc.novoline.Novoline;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.events.events.PlayerUpdateEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.modules.configurations.property.object.ListProperty;
import cc.novoline.modules.misc.NoEffects;
import cc.novoline.modules.visual.Brightness;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S1DPacketEntityEffect;
import net.minecraft.network.play.server.S1EPacketRemoveEntityEffect;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;

/** Exercises both NoEffects handlers without starting the game. */
public final class NoEffectsTest {
    public static void main(String[] args) throws Exception {
        Minecraft mc = allocate(Minecraft.class);
        Novoline client = allocate(Novoline.class);
        Field minecraft = Novoline.class.getDeclaredField("mc");
        minecraft.setAccessible(true);
        minecraft.set(client, mc);
        ModuleManager modules = new ModuleManager(client, 3);
        NoEffects module = new NoEffects(modules);
        ListProperty<String> effects = Manager.getSettingsByMod(module).stream()
                .filter(setting -> "NF_EFFECTS".equals(setting.getName())).findFirst().get().getSelectBoxProperty();
        check(effects.get().equals(Arrays.asList("Night Vision", "Blindness", "Nausea")), "defaults");

        module.onPlayerUpdate(new PlayerUpdateEvent());
        checkPacket(module, new PacketEvent(new S1DPacketEntityEffect(), PacketEvent.State.INCOMING), false, "no player");

        mc.player = allocate(EntityPlayerSP.class);
        mc.player.setEntityId(42);
        Field active = EntityLivingBase.class.getDeclaredField("activePotionsMap");
        active.setAccessible(true);
        active.set(mc.player, new HashMap<Integer, PotionEffect>());
        checkPackets(module);
        checkEffect(module, mc.player, Potion.nightVision, true);
        checkEffect(module, mc.player, Potion.poison, false);
        effects.set(effects.getAcceptableValues());
        for (Potion potion : Potion.potionTypes) {
            if (potion != null) {
                checkEffect(module, mc.player, potion, potion.isBadEffect() || potion == Potion.nightVision);
            }
        }

        modules.register("brightness", Brightness::new);
        Brightness brightness = modules.getModule(Brightness.class);
        brightness.getMode().set("Effect");
        checkEffect(module, mc.player, Potion.nightVision, true);
        brightness.enabled.set(true);
        checkEffect(module, mc.player, Potion.nightVision, false);
        checkEffect(module, mc.player, Potion.blindness, true);
        check(mc.player.isPotionActive(Potion.nightVision), "lost Night Vision while removing Blindness");
        brightness.getMode().set("Gamma");
        checkEffect(module, mc.player, Potion.nightVision, true);

        effects.set(Collections.singletonList("Poison"));
        checkEffect(module, mc.player, Potion.poison, true);
        checkEffect(module, mc.player, Potion.blindness, false);
        effects.set(Collections.emptyList());
        checkEffect(module, mc.player, Potion.poison, false);
        effects.set(null);
        checkEffect(module, mc.player, Potion.nightVision, false);
        System.out.println("PASS NoEffects selections, local effect packets and Brightness modes");
    }

    private static void checkPackets(NoEffects module) throws Exception {
        S1DPacketEntityEffect packet = new S1DPacketEntityEffect();
        PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
        try {
            new S1DPacketEntityEffect(42, new PotionEffect(Potion.blindness.getId(), 100)).writePacketData(buffer);
            packet.readPacketData(buffer);
        } finally {
            buffer.release();
        }
        check(packet.getEffect() == null, "expected a decoded packet");
        checkPacket(module, new PacketEvent(packet, PacketEvent.State.INCOMING), true, "decoded blindness");
        checkPacket(module, new PacketEvent(packet, PacketEvent.State.OUTGOING), false, "outgoing");
        packet.setEntityId(43);
        checkPacket(module, new PacketEvent(packet, PacketEvent.State.INCOMING), false, "other entity");
        packet.setEntityId(42);
        packet.setEffectId((byte) 255);
        checkPacket(module, new PacketEvent(packet, PacketEvent.State.INCOMING), false, "unknown ID");
        checkPacket(module, new PacketEvent(new S1EPacketRemoveEntityEffect(42,
                new PotionEffect(Potion.blindness.getId(), 100)), PacketEvent.State.INCOMING), false, "removal");
    }

    private static void checkEffect(NoEffects module, EntityPlayerSP player, Potion potion, boolean suppress) {
        int id = potion.getId();
        PotionEffect effect = new PotionEffect(id, 100);
        player.getActivePotionsMap().put(id, effect);
        module.onPlayerUpdate(new PlayerUpdateEvent());
        check(player.isPotionActive(id) != suppress, "update " + potion.getName());
        S1DPacketEntityEffect packet = new S1DPacketEntityEffect(player.getEntityID(), effect);
        checkPacket(module, new PacketEvent(packet, PacketEvent.State.INCOMING), suppress, potion.getName());
        check(effect.getIsShowParticles(), "mutated packet effect");
    }

    private static void checkPacket(NoEffects module, PacketEvent event, boolean cancel, String message) {
        module.onPacket(event);
        check(event.isCancelled() == cancel, "packet " + message);
    }

    // As in SettingTest, skip constructors that start the Minecraft client.
    private static <T> T allocate(Class<T> type) throws ReflectiveOperationException {
        Class<?> unsafe = Class.forName("sun.misc.Unsafe");
        Field field = unsafe.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return type.cast(unsafe.getMethod("allocateInstance", Class.class).invoke(field.get(null), type));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
