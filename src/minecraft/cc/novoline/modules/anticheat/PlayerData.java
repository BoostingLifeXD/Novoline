package cc.novoline.modules.anticheat;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;

public class PlayerData {
    public double speed;
    public int aboveVoidTicks;
    public int fastTick;
    public int autoBlockTicks;
    public int ticksExisted;
    public int lastSneakTick;
    public double posZ;
    public int sneakTicks;
    public int noSlowTicks;
    public double posY;
    public boolean sneaking;
    public double posX;
    public double serverPosX;
    public double serverPosY;
    public double serverPosZ;
    private int lastObservedTick;
    private boolean hasObservedTick;

    public void update(EntityPlayer entityPlayer) {
        if (entityPlayer == null) {
            return;
        }

        final int ticksExisted = entityPlayer.ticksExisted;
        // Respawns can reset the entity tick count, so discard counters from the old entity.
        if (hasObservedTick && ticksExisted < lastObservedTick) {
            resetForNewEntity();
        }
        lastObservedTick = ticksExisted;
        hasObservedTick = true;

        this.posX = entityPlayer.posX - entityPlayer.lastTickPosX;
        this.posY = entityPlayer.posY - entityPlayer.lastTickPosY;
        this.posZ = entityPlayer.posZ - entityPlayer.lastTickPosZ;
        this.ticksExisted = ticksExisted;
        this.speed = Math.max(Math.abs(this.posX), Math.abs(this.posZ));
        if (this.speed >= 0.07) {
            ++this.fastTick;
        }
        else {
            this.fastTick = 0;
        }
        if (Math.abs(this.posY) >= 0.1) {
            this.aboveVoidTicks = ticksExisted;
        }
        if (entityPlayer.isSneaking()) {
            this.lastSneakTick = ticksExisted;
        }
        if (entityPlayer.isSwingInProgress && entityPlayer.isBlocking()) {
            ++this.autoBlockTicks;
        }
        else {
            this.autoBlockTicks = 0;
        }
        if (entityPlayer.isSprinting() && entityPlayer.isUsingItem()) {
            ++this.noSlowTicks;
        }
        else {
            this.noSlowTicks = 0;
        }
        if (entityPlayer.rotationPitch >= 70.0f && entityPlayer.getHeldItem() != null && entityPlayer.getHeldItem().getItem() instanceof ItemBlock) {
            if (entityPlayer.swingProgressInt == 1) {
                if (!this.sneaking && entityPlayer.isSneaking()) {
                    ++this.sneakTicks;
                }
                else {
                    this.sneakTicks = 0;
                }
            }
        }
        else {
            this.sneakTicks = 0;
        }
    }

    private void resetForNewEntity() {
        this.speed = 0;
        this.aboveVoidTicks = 0;
        this.fastTick = 0;
        this.autoBlockTicks = 0;
        this.ticksExisted = 0;
        this.lastSneakTick = 0;
        this.posZ = 0;
        this.sneakTicks = 0;
        this.noSlowTicks = 0;
        this.posY = 0;
        this.sneaking = false;
        this.posX = 0;
        this.serverPosX = 0;
        this.serverPosY = 0;
        this.serverPosZ = 0;
    }

    public void updateSneak(final EntityPlayer entityPlayer) {
        if (entityPlayer == null) {
            return;
        }

        this.sneaking = entityPlayer.isSneaking();
    }

    public void updateServerPos(EntityPlayer entityPlayer) {
        if (entityPlayer == null) {
            return;
        }

        this.serverPosX = entityPlayer.serverPosX / 32D;
        this.serverPosY = entityPlayer.serverPosY / 32D;
        this.serverPosZ = entityPlayer.serverPosZ / 32D;
    }
}
