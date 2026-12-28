package cc.novoline.modules.visual;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.PlayerUpdateEvent;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.configurations.property.object.StringProperty;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import org.checkerframework.checker.nullness.qual.NonNull;

import static cc.novoline.modules.EnumModuleType.VISUALS;

public final class Brightness extends AbstractModule {

    private float oldGamma;
    private boolean gammaApplied;
    private PotionEffect nightVision;

    /* properties */
    @Property("mode")
    private final StringProperty mode = PropertyFactory.createString("Gamma").acceptableValues("Gamma", "Effect");

    /* constructors */
    public Brightness(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "Brightness", VISUALS, "It's too dark in here");
        Manager.put(new Setting("BN_MODE", "Mode", SettingType.COMBOBOX, this, mode));
    }

    /* methods */

    @Override
    public void onEnable() {
        updateMode();
    }

    @Override
    public void onDisable() {
        restoreGamma();
        removeNightVision();
    }

    private void restoreGamma() {
        if (gammaApplied) {
            mc.gameSettings.gammaSetting = oldGamma;
            gammaApplied = false;
        }
    }

    private void removeNightVision() {
        if (nightVision != null && mc.player != null && mc.player.getActivePotionEffect(Potion.nightVision) == nightVision) {
            mc.player.removePotionEffect(Potion.nightVision.getId());
        }
        nightVision = null;
    }

    private void updateMode() {
        setSuffix(mode.get());
        if (mode.equals("Gamma")) {
            removeNightVision();
            if (!gammaApplied) {
                oldGamma = mc.gameSettings.gammaSetting;
                gammaApplied = true;
            }
            if (mc.gameSettings.gammaSetting != 10_000.0F) {
                mc.gameSettings.gammaSetting = 10_000.0F;
            }
        } else {
            restoreGamma();
        }
    }

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        updateMode();
    }

    @EventTarget
    public void onUpdate(PlayerUpdateEvent event) {
        if (mode.equals("Effect") && mc.player != null) {
            PotionEffect active = mc.player.getActivePotionEffect(Potion.nightVision);
            if (active == null || active == nightVision) {
                PotionEffect effect = new PotionEffect(Potion.nightVision.getId(), 5201, 1);
                if (active == null) nightVision = effect;
                mc.player.addPotionEffect(effect);
            }
        }
    }

    public StringProperty getMode() {
        return mode;
    }
}
