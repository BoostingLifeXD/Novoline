package net.minecraft.client.gui;

import cc.novoline.modules.ModuleTestClient;
import cc.novoline.modules.visual.HUD;
import net.minecraft.client.gui.GuiPlayerTabOverlay.TabLayout;

import static cc.novoline.modules.ModuleTestClient.check;
import static cc.novoline.modules.ModuleTestClient.setting;

public final class PlayerTabLayoutTest {
    public static void main(String[] args) throws Exception {
        ModuleTestClient client = new ModuleTestClient();
        client.modules.register("hud", HUD::new);
        HUD hud = client.modules.getModule(HUD.class);
        for (HUD source : new HUD[]{null, hud}) {
            TabLayout defaults = new TabLayout(source, 130, 320);
            check(defaults.players == 80 && defaults.columns == 4 && defaults.rows == 20, "legacy layout");
            check(!defaults.transparent && !defaults.numericPing, "legacy appearance");
        }
        setting(hud, "TAB_PLAYER_LIMIT").setSliderValue(35);
        setting(hud, "TAB_ROWS").setSliderValue(12);
        setting(hud, "TAB_TRANSPARENT").setCheckBoxValue(true);
        setting(hud, "TAB_NUMERIC_PING").setCheckBoxValue(true);
        TabLayout custom = new TabLayout(hud, 40, 640);
        check(custom.players == 35 && custom.rows == 12 && custom.columns == 3, "cap before balancing");
        check(custom.transparent && custom.numericPing, "live settings");
        TabLayout empty = new TabLayout(hud, 0, 640);
        check(empty.rows == 0 && empty.columns == 1, "empty player list");
        TabLayout split = new TabLayout(hud, 13, 640);
        check(split.rows == 7 && split.columns == 2, "balanced columns");
        setting(hud, "TAB_ROWS").setSliderValue(5);
        TabLayout narrow = new TabLayout(hud, 35, 320);
        check(narrow.columns == 5 && narrow.players == 25, "fit narrow screen");
        setting(hud, "TAB_NUMERIC_PING").setCheckBoxValue(false);
        GuiPlayerTabOverlay.showPingInTab = true;
        check(new TabLayout(hud, 1, 640).numericPing, "legacy override");
        System.out.println("PASS configurable player list");
    }
}
