package cc.novoline.modules.move;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.events.events.SettingEvent;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.configurations.property.object.StringProperty;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import static net.minecraft.network.play.client.C0BPacketEntityAction.Action.START_SPRINTING;
import static net.minecraft.network.play.client.C0BPacketEntityAction.Action.STOP_SPRINTING;

public final class Sprint extends AbstractModule {

    private boolean sprinting;
    private boolean forcedSprintKey;
    @Property("mode")
    private final StringProperty Sprint_mode = PropertyFactory.createString("Legit").acceptableValues("Legit", "AllDirection", "Basic");
    @Property("all-directions")
    private final BooleanProperty allDirections = PropertyFactory.booleanTrue();

    /* constructors @on */
    public Sprint(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "Sprint", "Sprint", Keyboard.KEY_NONE, EnumModuleType.MOVEMENT);
        Manager.put(new Setting("SPRINT_MODE", "Sprint mode", SettingType.COMBOBOX, this, Sprint_mode));
        Manager.put(new Setting("SPRINT_ALL_DIRECTIONS", "All Directions", SettingType.CHECKBOX, this, allDirections,
                () -> Sprint_mode.get().equals("Basic")));

    }

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (mc.player == null) {
            return;
        }

        switch (Sprint_mode.get()) {
            case "AllDirection": {
                if (event.getState().equals(PacketEvent.State.OUTGOING)) {
                    if (event.getPacket() instanceof C0BPacketEntityAction) {
                        C0BPacketEntityAction packet = (C0BPacketEntityAction) event.getPacket();

                        if (packet.getAction().name().toLowerCase().contains("sprint")) {
                            if (mc.player.onGround) {
                                if (packet.getAction().equals(START_SPRINTING)) {
                                    sprinting = true;
                                } else if (packet.getAction().equals(STOP_SPRINTING)) {
                                    sprinting = false;
                                }
                            }

                            event.setCancelled(true);
                        }
                    }
                }
                break;
            }
        }
    }

    /* events */
    @EventTarget
    public void onMotion(MotionUpdateEvent event) {
        if (mc.player == null || mc.world == null || !event.isPre() || event.isCancelled()) {
            return;
        }

        switch (Sprint_mode.get()) {
            case "Basic":
                boolean moving = allDirections.get() ? mc.player.isMoving() : mc.player.moveForward > 0;
                mc.player.setSprinting(moving && !mc.player.isSneaking() && !mc.player.isCollidedHorizontally
                        && !mc.player.isUsingItem() && !isEnabled(Scaffold.class)
                        && (mc.player.getFoodStats().getFoodLevel() > 6 || mc.player.abilities.isAllowFlying()));
                break;
            case "AllDirection": {
                mc.player.setSprinting(mc.player.isMoving());

                if (mc.player.onGround && !isEnabled(Scaffold.class)) {
                    if (mc.player.isSprinting() != sprinting) {
                        sprinting = mc.player.isSprinting();
                    }
                }
                break;
            }
        }
    }
    @EventTarget
    public void onTick(TickUpdateEvent event){
        if (Sprint_mode.get().equals("Legit") && mc.player != null && mc.world != null
                && mc.gameSettings != null && mc.inGameHasFocus) {
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), true);
            forcedSprintKey = true;
        } else {
            restoreForcedSprintKey();
        }
    }

    @EventTarget
    public void onSetting(SettingEvent event) {
        if (event.getSettingName().equals("SPRINT_MODE") && !Sprint_mode.get().equals("Legit")) {
            restoreForcedSprintKey();
        }
    }

    @Override
    public void onEnable() {
        sprinting = false;
        forcedSprintKey = false;
    }

    @Override
    public void onDisable() {
        restoreForcedSprintKey();
        sprinting = false;
    }

    private void restoreForcedSprintKey() {
        if (!forcedSprintKey || mc.gameSettings == null) {
            forcedSprintKey = false;
            return;
        }

        final int keyCode = mc.gameSettings.keyBindSprint.getKeyCode();
        final boolean physicallyDown = keyCode < 0
                ? Mouse.isButtonDown(keyCode + 100)
                : keyCode > 0 && Keyboard.isKeyDown(keyCode);
        KeyBinding.setKeyBindState(keyCode, physicallyDown);
        forcedSprintKey = false;
    }
}
