package cc.novoline.modules;

import cc.novoline.Novoline;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.events.events.MoveEvent;
import cc.novoline.events.events.StrafeEvent;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.modules.combat.KillAura;
import cc.novoline.modules.move.Flight;
import cc.novoline.modules.move.Scaffold;
import cc.novoline.modules.move.Speed;
import cc.novoline.modules.move.TargetStrafe;
import cc.novoline.modules.visual.HUD;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.potion.Potion;
import net.minecraft.util.*;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Runs the movement handlers in player tick order without launching Minecraft. */
public final class DamageFlyTargetStrafeTest {
    public static void main(String[] args) throws Exception {
        Minecraft mc = allocate(Minecraft.class);
        set(Minecraft.class, "theMinecraft", null, mc);
        Bootstrap.register();
        Novoline client = allocate(Novoline.class);
        set(Novoline.class, "INSTANCE", null, client);
        set(Novoline.class, "mc", client, mc);
        ModuleManager modules = new ModuleManager(client, 3);
        client.setModuleManager(modules);
        modules.register("hud", HUD::new);
        modules.register("scaffold", Scaffold::new);
        modules.register("speed", Speed::new);
        modules.register("flight", Flight::new);
        modules.register("kill-aura", KillAura::new);
        modules.register("target-strafe", TargetStrafe::new);
        Flight flight = modules.getModule(Flight.class);
        KillAura aura = modules.getModule(KillAura.class);
        TargetStrafe strafe = modules.getModule(TargetStrafe.class);
        flight.enabled.set(true);
        aura.enabled.set(true);
        strafe.enabled.set(true);
        setting(flight, "Fly_Mode").setComboBoxValue("Damage");
        setting(flight, "FLY_NCP_DAMAGE").setCheckBoxValue(false);

        TestWorld world = allocate(TestWorld.class);
        mc.world = world;
        mc.timer = allocate(Timer.class);
        EntityPlayerSP player = mc.player = allocate(Player.class);
        player.setEntityBoundingBox(new AxisAlignedBB(0, 64, 0, 1, 66, 1));
        player.abilities = new PlayerAbilities();
        player.setMovementInput(new MovementInput());
        player.movementInput().setMoveForward(1);
        player.moveForward = 1;
        player.posZ = 2.8;
        player.onGround = true;
        Entity target = allocate(Player.class);
        player.posY = target.posY = 64;
        aura.setTarget(target);
        flight.onEnable();
        MoveEvent waiting = new MoveEvent(1, 0.42, 1);
        flight.onMove(waiting);
        check(waiting.getX() == 0 && waiting.getZ() == 0 && waiting.getY() == 0.42, "waiting for takeoff");
        update(flight);
        check(player.motionY == 0.42, "takeoff height");
        player.onGround = false;

        // The first point is 0.8 blocks away. A full Damage step used to
        // bounce across it without ever entering the 0.7 block threshold.
        double speed = checkOrbit(flight, strafe, player, 1.6, 1);

        Setting support = setting(strafe, "TS_MODS");
        support.setSelectBoxValue(Arrays.asList("Fly", "Speed"));
        // Even when one step spans the entire circle, don't steer back across it.
        setting(strafe, "TS_RADIUS").setSliderValue(0.5);
        player.posX = 0.5;
        player.posZ = 0.0001; // Just past a point, where a half turn would cut through the target.
        strafe.setInverted(true);
        checkOrbit(flight, strafe, player, speed, -1);
        strafe.setInverted(false);
        setting(strafe, "TS_RADIUS").setSliderValue(2.0);
        player.posX = 0;
        player.posZ = 2;

        support.setSelectBoxValue(Collections.singletonList("Speed"));
        checkForward(flight, "Speed only");
        support.setSelectBoxValue(Collections.emptyList());
        checkForward(flight, "empty support");
        support.setSelectBoxValue(Collections.singletonList("Fly"));
        strafe.isOnSpace().set(true);
        checkForward(flight, "jump key required");
        strafe.isOnSpace().set(false);
        aura.setTarget(null);
        checkForward(flight, "missing target");
        aura.setTarget(target);
        aura.enabled.set(false);
        checkForward(flight, "disabled KillAura");
        aura.enabled.set(true);
        strafe.enabled.set(false);
        checkForward(flight, "disabled TargetStrafe");
        strafe.enabled.set(true);
        player.moveForward = 0;
        player.movementInput().setMoveForward(0);
        MoveEvent idle = new MoveEvent(0, 0, 0);
        flight.onMove(idle);
        check(idle.getX() == 0 && idle.getZ() == 0, "idle");
        player.moveForward = 1;
        player.movementInput().setMoveForward(1);
        setting(strafe, "TS_EDGES").setCheckBoxValue(true);
        MoveEvent edge = new MoveEvent(1, 0, 1);
        flight.onMove(edge);
        check(edge.getX() == 0 && edge.getZ() == 0, "stop over void");
        world.ground = true;
        flight.onMove(edge);
        check(edge.getX() > 0 && edge.getZ() < 0, "resume over ground");
        setting(strafe, "TS_EDGES").setCheckBoxValue(false);

        setting(flight, "Fly_Mode").setComboBoxValue("Vanilla");
        MoveEvent vanilla = new MoveEvent(0, 0, 0);
        flight.onMove(vanilla);
        check(vanilla.getZ() < 0 && Math.abs(Math.hypot(vanilla.getX(), vanilla.getZ()) - 2.5) < 0.001, "Vanilla");
        setting(flight, "Fly_Mode").setComboBoxValue("Karhu");
        MoveEvent karhu = new MoveEvent(1, 0, 2);
        flight.onMove(karhu);
        check(karhu.getX() == 1 && karhu.getZ() == 2, "Karhu");
        StrafeEvent input = new StrafeEvent(1, 0, 0, 0);
        flight.onStrafe(input);
        check(input.getFriction() == 1, "Karhu strafe");
        flight.enabled.set(false);
        Speed speedModule = modules.getModule(Speed.class);
        speedModule.enabled.set(true);
        check(!strafe.support(), "Fly only");
        support.setSelectBoxValue(Collections.singletonList("Speed"));
        setting(speedModule, "SPEED_MODE").setComboBoxValue("LowHop");
        player.motionZ = 0.3;
        MoveEvent lowHop = new MoveEvent(0, 0, 0.3);
        speedModule.onMove(lowHop);
        check(lowHop.getX() > 0 && lowHop.getZ() < 0, "Speed support");
        world.ground = false;
        speedModule.onMove(lowHop);
        check(lowHop.getX() < 0 && strafe.isInverted(), "Speed reverses at a drop");
        System.out.println("PASS Damage flight orbit, motion, settings and mode checks");
    }

    private static double checkOrbit(Flight flight, TargetStrafe strafe, EntityPlayerSP player, double speed, int direction) {
        double angle = 0;
        for (int i = 0; i < 20; i++) {
            strafe.onTick(new TickUpdateEvent());
            MoveEvent move = new MoveEvent(player.motionX, player.motionY, player.motionZ);
            flight.onMove(move);
            speed *= 158.0 / 159.0;
            check(Math.abs(Math.hypot(move.getX(), move.getZ()) - speed) < 0.001, "speed at " + i);
            check(move.getY() == player.motionY, "vertical motion");
            double cross = player.posZ * move.getX() - player.posX * move.getZ();
            double dot = player.posX * (player.posX + move.getX()) + player.posZ * (player.posZ + move.getZ());
            double turn = direction * Math.atan2(cross, dot);
            check(turn > 0 && turn < Math.PI - 0.01, "orbit stalled, reversed or crossed center at " + i);
            angle += turn;
            player.posX += move.getX();
            player.posZ += move.getZ();
            // The game applies horizontal drag between MoveEvent and PRE.
            player.motionX *= 0.91F;
            player.motionZ *= 0.91F;
            update(flight);
            check(player.motionX == move.getX() * 0.91F && player.motionZ == move.getZ() * 0.91F, "motion overwritten");
            speed *= 158.0 / 159.0;
        }
        check(angle > 2 * Math.PI, "incomplete orbit");
        return speed;
    }

    private static void update(Flight flight) {
        flight.onPre(new MotionUpdateEvent(MotionUpdateEvent.State.PRE));
        flight.onPre(new MotionUpdateEvent(MotionUpdateEvent.State.POST));
    }

    private static void checkForward(Flight flight, String message) {
        MoveEvent move = new MoveEvent(1, 0, 0);
        flight.onMove(move);
        check(move.getX() == 0 && move.getZ() > 0, message);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static Setting setting(AbstractModule module, String name) {
        return Manager.getSettingsByMod(module).stream().filter(s -> name.equals(s.getName())).findFirst().get();
    }

    private static final class Player extends EntityPlayerSP {
        Player() { super(null, null, null, null); }
        @Override public boolean isEntityAlive() { return true; }
        @Override public boolean canEntityBeSeen(Entity entity) { return true; }
        @Override public boolean isPotionActive(Potion potion) { return false; }
        @Override public void jump() {}
    }

    private static final class TestWorld extends WorldClient {
        boolean ground;
        TestWorld() { super(null, null, 0, null, null); }
        @Override public IBlockState getBlockState(BlockPos pos) {
            return (ground && pos.getY() < 64 ? Blocks.stone : Blocks.air).getDefaultState();
        }
        @Override public List<AxisAlignedBB> getCollidingBoundingBoxes(Entity entity, AxisAlignedBB box) {
            return Collections.emptyList();
        }
    }

    private static void set(Class<?> type, String name, Object instance, Object value) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(instance, value);
    }

    private static <T> T allocate(Class<T> type) throws Exception {
        Class<?> unsafe = Class.forName("sun.misc.Unsafe");
        Field field = unsafe.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return type.cast(unsafe.getMethod("allocateInstance", Class.class).invoke(field.get(null), type));
    }
}
