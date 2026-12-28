package cc.novoline.modules.player;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.LoadWorldEvent;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFurnace;
import net.minecraft.init.Blocks;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C0APacketAnimation;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.lwjgl.input.Keyboard;

import java.util.concurrent.ThreadLocalRandom;

public final class AntiObbyTrap extends AbstractModule {

    private float currentDamage;
    private boolean digging;
    private BlockPos diggingPos;

    public AntiObbyTrap(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "AntiObbyTrap", "Anti Obby Trap", Keyboard.KEY_NONE, EnumModuleType.PLAYER,
                "Stop being a bot and falling for obby traps");
    }

    @EventTarget
    public void onPre(MotionUpdateEvent event) {
        if (event.getState() != MotionUpdateEvent.State.PRE) {
            return;
        }
        if (mc.player == null || mc.world == null || mc.playerController == null) {
            stopDigging();
            return;
        }

        if (this.mc.world.getBlockState(new BlockPos(event.getX(), event.getY() + 1, event.getZ()))
                    .getBlock() == Blocks.obsidian || this.mc.world.getBlockState(new BlockPos(event.getX(), event.getY() + 1, event.getZ()))
                    .getBlock() == Blocks.cobblestone || this.mc.world.getBlockState(new BlockPos(event.getX(), event.getY() + 2, event.getZ()))
                    .getBlock() instanceof BlockFurnace) {
            event.setPitch(89 + ThreadLocalRandom.current().nextFloat());
            BlockPos pos = new BlockPos(event.getX(), event.getY() - 1, event.getZ());
            if (digging && !pos.equals(diggingPos)) {
                stopDigging();
            }
            Block currentBlock = this.mc.world.getBlockState(pos).getBlock();

            if (!digging) {
                this.currentDamage = 0.0F;
                this.digging = true;
                this.diggingPos = pos;
                sendPacket(new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.START_DESTROY_BLOCK, pos, EnumFacing.UP));
            }

            mc.player.updateTool(pos);
            sendPacket(new C0APacketAnimation());
            this.currentDamage += currentBlock.getPlayerRelativeBlockHardness(this.mc.player, this.mc.world, pos);
            this.mc.world.sendBlockBreakProgress(this.mc.player.getEntityID(), pos, (int) (this.currentDamage * 10.0F) - 1);

            if (this.currentDamage >= 1.0F) {
                sendPacket(new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.STOP_DESTROY_BLOCK, pos, EnumFacing.UP));
                this.mc.playerController.onPlayerDestroyBlock(pos, EnumFacing.UP);
                this.currentDamage = 0.0F;
                this.digging = false;
                this.diggingPos = null;
            }
        } else {
            stopDigging();
        }
    }

    private void stopDigging() {
        if (digging && diggingPos != null) {
            sendPacket(new C07PacketPlayerDigging(C07PacketPlayerDigging.Action.ABORT_DESTROY_BLOCK, diggingPos, EnumFacing.UP));
            if (mc.player != null && mc.world != null) {
                mc.world.sendBlockBreakProgress(mc.player.getEntityID(), diggingPos, -1);
            }
        }
        currentDamage = 0.0F;
        digging = false;
        diggingPos = null;
    }

    @Override
    public void onDisable() {
        stopDigging();
    }

    @EventTarget
    public void onLoadWorld(LoadWorldEvent event) {
        stopDigging();
    }

    public boolean isDigging() {
        return digging;
    }

}
