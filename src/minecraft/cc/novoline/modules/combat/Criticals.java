package cc.novoline.modules.combat;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.AttackEvent;
import cc.novoline.events.events.MotionUpdateEvent;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.events.events.TickUpdateEvent;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.exploits.Blink;
import cc.novoline.modules.move.Speed;
import cc.novoline.utils.DebugUtil;
import cc.novoline.utils.ServerUtils;
import cc.novoline.utils.Timer;
import cc.novoline.utils.notifications.NotificationType;
import net.minecraft.network.play.client.C03PacketPlayer;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.concurrent.ThreadLocalRandom;

import static cc.novoline.gui.screen.setting.Manager.put;
import static cc.novoline.modules.EnumModuleType.COMBAT;
import static cc.novoline.modules.configurations.property.object.PropertyFactory.booleanFalse;

public final class Criticals extends AbstractModule {

    /** Minimum gap between two "Crit" alerts, so the chat does not get spammed. */
    private static final long ALERT_DELAY_MS = 1000L;

    private Timer timer = new Timer();

    @Property("alerts")
    private final BooleanProperty alerts = booleanFalse();
    private boolean rotating;

    /* constructors @on */
    public Criticals(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "Criticals", COMBAT, "");
        put(new Setting("ALERTS", "Alerts", SettingType.CHECKBOX, this, alerts));
    }

    public boolean shouldCrit(KillAura killAura) {
        return isEnabled() && killAura.shouldAttack() && killAura.isValidEntity(killAura.getTarget())
                && !this.mc.playerController.isBreakingBlock() && this.mc.player.onGround
                && !this.mc.player.isInLiquid() && !this.mc.player.isInsideBlock() && !mc.player.movementInput().jump();
    }

    private boolean neededHurtTime(KillAura killAura) {
        double aps = killAura.getAps().get();
        int hurtTime = killAura.getTarget().hurtResistantTime;

        return aps < 7.0 && hurtTime >= 14 || aps < 3.0 && hurtTime >= 10 || aps == 1.0 || hurtTime >= 18;
    }


    public void onCrit(PacketEvent event) {
        if (event.getState().equals(PacketEvent.State.OUTGOING)) {
            if (getModule(Blink.class).isEnabled() || isEnabled(Speed.class) && mc.player.isMoving()) {
                return;
            }

            if (event.getPacket() instanceof C03PacketPlayer) {
                C03PacketPlayer packet = (C03PacketPlayer) event.getPacket();

                if (isEnabled(KillAura.class)) {
                    KillAura killAura = getModule(KillAura.class);

                    if (shouldCrit(killAura)) {
                        if (mc.player.ticksExisted % 5 != 0) {
                            packet.setOnGround(true);
                            packet.setY(packet.getY() + ThreadLocalRandom.current().nextDouble(secretShit));

                        }
                    }
                }
            }
        }
    }
    @EventTarget
    public void onMotion(MotionUpdateEvent event) {

        if (event.getState().equals(MotionUpdateEvent.State.PRE)) {
            if (getModule(Blink.class).isEnabled() || isEnabled(Speed.class) && mc.player.isMoving()) {
                return;
            }

            if (isEnabled(KillAura.class)) {
                KillAura killAura = getModule(KillAura.class);

                if (shouldCrit(killAura)) {
                    int hurt = killAura.getTarget().hurtResistantTime;

                    switch (hurt) {
                        case 17:
                            event.setOnGround(false);
                            event.setY(event.getY() + 0.00163166800276);
                            break;
                        case 18:
                            event.setOnGround(false);
                            event.setY(event.getY() + 0.11921599284565);
                            break;
                        case 19:
                            event.setOnGround(false);
                            event.setY(event.getY() + 0.15919999545217);
                            break;
                        case 20:
                            event.setOnGround(false);
                            event.setY(event.getY() + 0.11999999731779);
                    }
                }
            }
        }
    }

    /**
     * Fires only when KillAura actually sends an attack packet, so an alert means
     * a crit really went out — not just that the conditions were met on this tick.
     */
    @EventTarget
    public void onAttack(AttackEvent event) {
        if (!alerts.get() || !isEnabled()) {
            return;
        }
        if (!isEnabled(KillAura.class)) {
            return;
        }

        final KillAura killAura = getModule(KillAura.class);

        if (!shouldCrit(killAura) || !timer.delay(ALERT_DELAY_MS)) {
            return;
        }

        DebugUtil.log(true, "Crit");
    }

    @EventTarget
    public void onMotion(PacketEvent event) {
        if (ServerUtils.isHypixel()) {
            if (event.getState().equals(PacketEvent.State.OUTGOING)) {
                if (getModule(Blink.class).isEnabled() || isEnabled(Speed.class) && mc.player.isMoving()) {
                    return;
                }

                if (isEnabled(KillAura.class)) {
                    KillAura killAura = getModule(KillAura.class);

                    if (shouldCrit(killAura)) {
                        if (event.getPacket() instanceof C03PacketPlayer) {
                            C03PacketPlayer packet = (C03PacketPlayer) event.getPacket();

                            if (packet.isMoving()) {
                                int resistantTime = killAura.getTarget().hurtResistantTime;

                                switch (resistantTime) {
                                    case 17:
                                        packet.setOnGround(false);
                                        packet.setY(packet.getY() + ThreadLocalRandom.current().nextDouble(min17, max17));
                                        break;
                                    case 18:
                                        packet.setOnGround(false);
                                        packet.setY(packet.getY() + ThreadLocalRandom.current().nextDouble(min18, max18));
                                        break;
                                    case 19:
                                        packet.setOnGround(false);
                                        packet.setY(packet.getY() + ThreadLocalRandom.current().nextDouble(min19, max19));
                                        break;
                                    case 20:
                                        packet.setOnGround(false);
                                        packet.setY(packet.getY() + ThreadLocalRandom.current().nextDouble(min20, max20));
                                }
                            }
                        }
                    }
                }
            } else {
                onCrit(event);
            }
        }
    }

    @EventTarget
    public void onTick(TickUpdateEvent event) {
        setSuffix("NCP/Vulcan");
    }

    @Override
    public void onEnable() {
        setSuffix("NCP/Vulcan");
        novoline.getNotificationManager().pop(getDisplayName(), "主播开刀爆是想把自己的户籍爆出来吗? Enabled Criticals", NotificationType.SUCCESS);
    }

    public void onDisable() {
        novoline.getNotificationManager().pop(getDisplayName(), "Disabled Criticals", NotificationType.ERROR);
    }
}
