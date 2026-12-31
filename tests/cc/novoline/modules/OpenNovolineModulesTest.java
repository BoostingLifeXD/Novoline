package cc.novoline.modules;

import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.modules.configurations.property.object.IntProperty;
import cc.novoline.modules.exploits.StaffAnalyzer;
import cc.novoline.modules.move.AutoJump;
import net.minecraft.client.entity.EntityPlayerSP;

import static cc.novoline.modules.ModuleTestClient.*;

public final class OpenNovolineModulesTest {
    public static void main(String[] args) throws Exception {
        ModuleTestClient client = new ModuleTestClient();
        client.modules.register("staff-analyzer", StaffAnalyzer::new);
        client.modules.register("auto-jump", AutoJump::new);
        StaffAnalyzer analyzer = client.modules.getModule(StaffAnalyzer.class);
        Setting slider = setting(analyzer, "SA_DELAY");
        IntProperty delay = (IntProperty) slider.getSliderNumber();
        check(delay.get() == 60 && slider.getIncrement() == 5, "delay in seconds");
        check(delay.getMinimum() == 10 && delay.getMaximum() == 180, "delay bounds");
        slider.setSliderValue(125);
        check(delay.get() == 125 && !setting(analyzer, "ALERTS").getCheckBoxProperty().get(), "independent settings");

        AutoJump jump = client.modules.getModule(AutoJump.class);
        check(!jump.isEnabled() && !analyzer.isEnabled(), "opt in");
        MotionUpdateEvent pre = new MotionUpdateEvent(MotionUpdateEvent.State.PRE);
        jump.onMotion(pre);
        Player player = allocate(Player.class);
        client.mc.player = player;
        jump.onMotion(pre);
        player.onGround = true;
        jump.onMotion(new MotionUpdateEvent(MotionUpdateEvent.State.POST));
        pre.setCancelled(true);
        jump.onMotion(pre);
        check(player.jumps == 0, "airborne, post or cancelled");
        pre.setCancelled(false);
        jump.onMotion(pre);
        player.isDead = true;
        jump.onMotion(pre);
        player.isDead = false;
        client.mc.world = null;
        jump.onMotion(pre);
        check(player.jumps == 1, "jump once on a live, grounded pre update");
        System.out.println("PASS StaffAnalyzer settings and AutoJump");
    }

    private static final class Player extends EntityPlayerSP {
        int jumps;
        Player() { super(null, null, null, null); }
        @Override public boolean isEntityAlive() { return !isDead; }
        @Override public void jump() { jumps++; }
    }
}
