package cc.novoline.modules.player;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.*;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.FloatProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.exploits.Blink;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.network.play.client.C03PacketPlayer;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.lwjgl.input.Keyboard;

public final class Freecam extends AbstractModule {

    /* fields */
    private EntityOtherPlayerMP freecamEntity;
    private EntityPlayerSP freecamPlayer;
    private WorldClient freecamWorld;

    /* properties @off */
    @Property("freecam-speed")
    private final FloatProperty freecamSpeed = PropertyFactory.createFloat(4.0F).minimum(1.0F).maximum(5.0F);

    /* constructors @on */
    public Freecam(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "Freecam", "Freecam", Keyboard.KEY_NONE, EnumModuleType.MOVEMENT, "Ghost Walking");
        Manager.put(new Setting("FC_SPEED", "Speed", SettingType.SLIDER, this, this.freecamSpeed, 1.0F));
    }

    /* methods */
    @Override
    public void onDisable() {
        if (this.freecamEntity != null) {
            if (this.mc.player == this.freecamPlayer && this.mc.world == this.freecamWorld) {
                this.mc.player.setPositionAndRotation(this.freecamEntity.posX, this.freecamEntity.posY, this.freecamEntity.posZ,
                        this.freecamEntity.rotationYaw, this.freecamEntity.rotationPitch);
            }
            if (this.freecamWorld != null) {
                this.freecamWorld.removeEntityFromWorld(this.freecamEntity.getEntityID());
            }
        }
        this.freecamEntity = null;
        this.freecamPlayer = null;
        this.freecamWorld = null;
        if (this.mc.player != null) {
            this.mc.player.noClip = false;
        }
    }

    @Override
    public void onEnable() {
        if (this.mc.player == null || this.mc.world == null) return;
        checkModule(Blink.class);
        this.freecamPlayer = this.mc.player;
        this.freecamWorld = this.mc.world;
        this.freecamEntity = new EntityOtherPlayerMP(this.mc.world, mc.player.getGameProfile());
        this.freecamEntity.inventory = this.mc.player.inventory;
        this.freecamEntity.inventoryContainer = this.mc.player.inventoryContainer;
        this.freecamEntity.setPositionAndRotation(this.mc.player.posX, this.mc.player.posY,
                this.mc.player.posZ, this.mc.player.rotationYaw, this.mc.player.rotationPitch);
        this.freecamEntity.rotationYawHead = this.mc.player.rotationYawHead;
        this.freecamEntity.setEntityUniqueID(this.mc.player.getEntityUniqueID());
        this.mc.world.addEntityToWorld(this.freecamEntity.getEntityID(), this.freecamEntity);
    }

    @EventTarget
    public void onEvent(MotionUpdateEvent event) {
        if (isActive() && event.getState().equals(MotionUpdateEvent.State.PRE)) {
            this.mc.player.noClip = true;
        }
    }

    @EventTarget
    public void onEvent(PacketEvent event) {
        if (isActive() && event.getState().equals(PacketEvent.State.OUTGOING)) {
            if (event.getPacket() instanceof C03PacketPlayer) {
                event.setCancelled(true);
            }
        }
    }

    @EventTarget
    public void onEvent(CollideWithBlockEvent event) {
        if (isActive()) {
            event.setBoundingBox(null);
        }
    }

    @EventTarget
    public void onEvent(MoveEvent event) {
        if (!isActive()) {
            return;
        }
        float speed = this.freecamSpeed.get();
        if (this.mc.player.movementInput().jump()) {
            event.setY(this.mc.player.motionY = speed);
        } else if (this.mc.player.movementInput().sneak()) {
            event.setY(this.mc.player.motionY = -speed);
        } else {
            event.setY(this.mc.player.motionY = 0.0D);
        }

        event.setMoveSpeed(speed);
    }

    @EventTarget
    public void onEvent(PushBlockEvent event) {
        if (isActive()) {
            event.setCancelled(true);
        }
    }

    private boolean isActive() {
        return freecamEntity != null && mc.player == freecamPlayer && mc.world == freecamWorld;
    }

    //region Lombok
    public EntityOtherPlayerMP getFreecamEntity() {
        return this.freecamEntity;
    }
    //endregion

}
