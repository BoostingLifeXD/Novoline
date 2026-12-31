package cc.novoline.modules;

import cc.novoline.events.events.CollideWithBlockEvent;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.events.events.MoveEvent;
import cc.novoline.events.events.StepConfirmEvent;
import cc.novoline.modules.move.Flight;
import cc.novoline.modules.move.HClip;
import cc.novoline.modules.move.Speed;
import cc.novoline.modules.move.Sprint;
import cc.novoline.modules.move.Step;
import cc.novoline.modules.move.WaterWalk;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovementInput;

import static cc.novoline.modules.ModuleTestClient.*;

public final class MovementModesTest {
    public static void main(String[] args) throws Exception {
        ModuleTestClient client = new ModuleTestClient();
        Player player = allocate(Player.class);
        client.mc.player = player;
        player.worldObj = client.mc.world;
        MovementInput input = new MovementInput();
        player.setMovementInput(input);
        player.setEntityBoundingBox(new AxisAlignedBB(0, 1, 0, 1, 2.8, 1));
        MotionUpdateEvent pre = new MotionUpdateEvent(MotionUpdateEvent.State.PRE);
        MotionUpdateEvent post = new MotionUpdateEvent(MotionUpdateEvent.State.POST);

        Speed speed = new Speed(client.modules);
        check(setting(speed, "SPEED_MODE").getComboBoxValue().equals("Strafe"), "old Speed default");
        setting(speed, "SPEED_MODE").setComboBoxValue("Motion");
        input.setMoveForward(1);
        player.moveForward = 1;
        player.onGround = true;
        speed.onMotion(post);
        check(player.jumps == 0, "no post jump");
        speed.onMotion(pre);
        check(player.jumps == 1 && Math.abs(player.motionZ - 1.69 * 0.3) < 0.001, "motion jump");
        MoveEvent move = new MoveEvent(1, 2, 3);
        speed.onMove(move);
        check(move.getY() == 2 && move.getZ() == 3, "legacy movement cannot overwrite Motion");
        player.onGround = false;
        setting(speed, "SPEED_STRAFE_MODE").setComboBoxValue("Vanilla");
        player.rotationYaw = 90;
        speed.onMotion(pre);
        check(player.jumps == 1 && Math.abs(player.motionX + 1.69 * 0.3) < 0.001, "airborne turn");

        Flight flight = new Flight(client.modules);
        setting(flight, "Fly_Mode").setComboBoxValue("Motion");
        setting(flight, "FLY_GLIDE").setCheckBoxValue(true);
        flight.onPre(pre);
        check(player.motionY == -0.024, "glide");
        input.setJump(true);
        flight.onPre(pre);
        check(player.motionY == 0.42F, "ascend");
        input.setJump(false);
        input.setSneak(true);
        flight.onPre(pre);
        check(player.motionY == -0.42F, "descend");

        WaterWalk water = new WaterWalk(client.modules);
        setting(water, "WW_MODE").setComboBoxValue("Solid");
        CollideWithBlockEvent collision = new CollideWithBlockEvent(Blocks.water, BlockPos.ORIGIN, null);
        water.onCollision(collision);
        check(collision.getBoundingBox() == null, "sneak to dive");
        input.setSneak(false);
        water.onCollision(collision);
        check(collision.getBoundingBox().maxY == 1, "solid surface");
        setting(water, "WW_MODE").setComboBoxValue("Bounce");
        player.liquid = true;
        water.onPreUpdate(pre);
        check(player.motionY == 0.12, "bounce");
        player.motionY = 0;
        pre.setCancelled(true);
        water.onPreUpdate(pre);
        check(player.motionY == 0, "cancelled motion");
        pre.setCancelled(false);

        Sprint sprint = new Sprint(client.modules);
        setting(sprint, "SPRINT_MODE").setComboBoxValue("Basic");
        player.isCollidedHorizontally = true;
        sprint.onMotion(pre);
        check(!player.sprinting, "collision stops sprinting");

        Step step = new Step(client.modules);
        setting(step, "STEP_MODE").setComboBoxValue("Motion");
        step.onStepConfirm(new StepConfirmEvent());
        HClip clip = new HClip(client.modules);
        clip.enable();
        check(!clip.isEnabled(), "no integrated server");
        System.out.println("PASS movement settings, motion directions, water collision and local world guard");
    }

    private static final class Player extends EntityPlayerSP {
        boolean liquid, sprinting = true;
        int jumps;
        Player() { super(null, null, null, null); }
        @Override public void jump() { jumps++; }
        @Override public boolean isInLiquid() { return liquid; }
        @Override public double getBaseMoveSpeed(boolean sprint, double multiplier) { return 0.3; }
        @Override public void setSprinting(boolean value) { sprinting = value; }
    }
}
