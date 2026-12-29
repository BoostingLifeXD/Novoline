package cc.novoline.modules.misc;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.events.events.PlayerUpdateEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.ListProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.visual.Brightness;
import com.google.common.collect.ImmutableMap;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.network.play.server.S1DPacketEntityEffect;
import net.minecraft.potion.Potion;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Map;

import static cc.novoline.gui.screen.setting.SettingType.SELECTBOX;
import static cc.novoline.modules.EnumModuleType.MISC;

public final class NoEffects extends AbstractModule {

    private static final Map<Integer, String> EFFECT_NAMES = ImmutableMap.<Integer, String>builder()
            .put(Potion.nightVision.getId(), "Night Vision")
            .put(Potion.blindness.getId(), "Blindness")
            .put(Potion.confusion.getId(), "Nausea")
            .put(Potion.moveSlowdown.getId(), "Slowness")
            .put(Potion.digSlowdown.getId(), "Mining Fatigue")
            .put(Potion.harm.getId(), "Instant Damage")
            .put(Potion.hunger.getId(), "Hunger")
            .put(Potion.weakness.getId(), "Weakness")
            .put(Potion.poison.getId(), "Poison")
            .put(Potion.wither.getId(), "Wither")
            .build();

    /* properties @off */
    @Property("effects")
    private final ListProperty<String> effects = PropertyFactory.createList("Night Vision", "Blindness", "Nausea")
            .acceptableValues(EFFECT_NAMES.values());

    /* constructors @on */
    public NoEffects(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "NoEffects", "No Effects", MISC, "remove bad potion effects");
        Manager.put(new Setting("NF_EFFECTS", "Effects", SELECTBOX, this, effects));
    }

    private boolean shouldSuppress(int effectId) {
        String name = EFFECT_NAMES.get(effectId);
        if (name == null || !effects.contains(name)) {
            return false;
        }

        if (effectId == Potion.nightVision.getId() && moduleManager.isRegistered(Brightness.class)) {
            Brightness brightness = getModule(Brightness.class);
            return !brightness.isEnabled() || !brightness.getMode().equals("Effect");
        }
        return true;
    }

    /* events */
    @EventTarget
    public void onPlayerUpdate(PlayerUpdateEvent event) {
        EntityPlayerSP player = mc.player;
        if (player == null) return;

        for (int id : EFFECT_NAMES.keySet()) {
            if (player.isPotionActive(id) && shouldSuppress(id)) {
                player.removePotionEffectClient(id);
            }
        }
    }

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (event.getState() != PacketEvent.State.INCOMING || !(event.getPacket() instanceof S1DPacketEntityEffect)) {
            return;
        }

        EntityPlayerSP player = mc.player;
        S1DPacketEntityEffect packet = (S1DPacketEntityEffect) event.getPacket();
        if (player != null && packet.getEntityId() == player.getEntityID() && shouldSuppress(packet.getEffectId())) {
            event.setCancelled(true);
        }
    }
}
