package cc.novoline.modules.misc;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.LoadWorldEvent;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.PlayerManager;
import cc.novoline.modules.anticheat.AnticheatUtils;
import cc.novoline.modules.anticheat.PlayerData;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.DoubleProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import net.minecraft.block.BlockAir;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static cc.novoline.modules.EnumModuleType.MISC;

/**
 * Port of RavenBS's {@code keystrokesmod.module.impl.other.Anticheat}.
 * <p>
 * Watches every other player and flags Autoblock, NoFall, NoSlow, Scaffold and
 * Legit Scaffold. Flagged players are listed in the {@code Anticheat} HUD element.
 */
public final class Anticheat extends AbstractModule {

    /* settings */
    @Property("interval")
    private final DoubleProperty interval = PropertyFactory.createDouble(20D).minimum(0D).maximum(60D);

    @Property("enemy-add")
    private final BooleanProperty enemyAdd = PropertyFactory.booleanFalse();

    @Property("auto-report")
    private final BooleanProperty autoReport = PropertyFactory.booleanFalse();

    @Property("ignore-teammates")
    private final BooleanProperty ignoreTeammates = PropertyFactory.booleanFalse();

    @Property("should-ping")
    private final BooleanProperty shouldPing = PropertyFactory.booleanTrue();

    @Property("show-hud")
    private final BooleanProperty showHud = PropertyFactory.booleanTrue();

    /* detected cheats */
    @Property("check-autoblock")
    private final BooleanProperty autoBlock = PropertyFactory.booleanTrue();

    @Property("check-nofall")
    private final BooleanProperty noFall = PropertyFactory.booleanTrue();

    @Property("check-noslow")
    private final BooleanProperty noSlow = PropertyFactory.booleanTrue();

    @Property("check-scaffold")
    private final BooleanProperty scaffold = PropertyFactory.booleanTrue();

    @Property("check-legit-scaffold")
    private final BooleanProperty legitScaffold = PropertyFactory.booleanTrue();

    /* state */
    private final Map<UUID, Map<String, Long>> flags = new HashMap<>();
    private final Map<UUID, PlayerData> players = new HashMap<>();
    private final List<Alert> alerts = new ArrayList<>();
    private final Set<String> flaggedNames = new HashSet<>();
    private long lastAlert;
    private volatile long lastClientBoundPacketTime;

    public Anticheat(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "Anticheat", "Anticheat", MISC, "Tries to detect cheaters");
        Manager.put(new Setting("AC_INTERVAL", "Flag interval", SettingType.SLIDER, this, interval, 1.0));
        Manager.put(new Setting("AC_ENEMY", "Add as enemy", SettingType.CHECKBOX, this, enemyAdd));
        Manager.put(new Setting("AC_REPORT", "Auto report", SettingType.CHECKBOX, this, autoReport));
        Manager.put(new Setting("AC_IGNORE_TEAM", "Ignore teammates", SettingType.CHECKBOX, this, ignoreTeammates));
        Manager.put(new Setting("AC_PING", "Should ping", SettingType.CHECKBOX, this, shouldPing));
        Manager.put(new Setting("AC_HUD", "Show HUD", SettingType.CHECKBOX, this, showHud));
        Manager.put(new Setting("AC_AUTOBLOCK", "Detect Autoblock", SettingType.CHECKBOX, this, autoBlock));
        Manager.put(new Setting("AC_NOFALL", "Detect NoFall", SettingType.CHECKBOX, this, noFall));
        Manager.put(new Setting("AC_NOSLOW", "Detect NoSlow", SettingType.CHECKBOX, this, noSlow));
        Manager.put(new Setting("AC_SCAFFOLD", "Detect Scaffold", SettingType.CHECKBOX, this, scaffold));
        Manager.put(new Setting("AC_LEGIT", "Detect LegitScaffold", SettingType.CHECKBOX, this, legitScaffold));
    }

    @Override
    public void onEnable() {
        reset();
    }

    @Override
    public void onDisable() {
        reset();
    }

    private void reset() {
        players.clear();
        flags.clear();
        alerts.clear();
        flaggedNames.clear();
        lastAlert = 0L;
    }

    /* ------------------------------------------------------------------ */
    /* Events                                                             */
    /* ------------------------------------------------------------------ */

    @EventTarget
    public void onLoadWorld(LoadWorldEvent event) {
        reset();
    }

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (event.getState() == PacketEvent.State.INCOMING) {
            lastClientBoundPacketTime = System.currentTimeMillis();
        }
    }

    @EventTarget
    public void onUpdate(cc.novoline.events.events.PlayerUpdateEvent event) {
        if (mc.isSingleplayer() || mc.world == null || mc.player == null) {
            return;
        }
        for (final EntityPlayer player : mc.world.getPlayerEntities()) {
            if (player == null || player == mc.player || AnticheatUtils.isInvalidTarget(player)) {
                continue;
            }
            PlayerData data = players.get(player.getUniqueID());

            if (data == null) {
                data = new PlayerData();
            }
            data.update(player);
            performCheck(player, data);
            data.updateServerPos(player);
            data.updateSneak(player);
            players.put(player.getUniqueID(), data);
        }
    }

    /* ------------------------------------------------------------------ */
    /* Checks                                                             */
    /* ------------------------------------------------------------------ */

    private void performCheck(EntityPlayer player, PlayerData data) {
        if (autoBlock.get() && data.autoBlockTicks >= 10) {
            alert(player, "Autoblock");
            return;
        }
        if (legitScaffold.get() && data.sneakTicks >= 3) {
            alert(player, "LegitScaffold");
            return;
        }
        if (noSlow.get() && data.noSlowTicks == 11 && data.speed >= 0.08) {
            alert(player, "NoSlow");
            return;
        }
        if (scaffold.get() && player.isSwingInProgress && player.rotationPitch >= 70.0F
                && player.getHeldItem() != null && player.getHeldItem().getItem() instanceof ItemBlock
                && data.fastTick >= 20
                && player.ticksExisted - data.lastSneakTick >= 30
                && player.ticksExisted - data.aboveVoidTicks >= 20) {
            boolean overAir = true;
            BlockPos pos = player.getPosition().down(2);

            for (int i = 0; i < 4; ++i) {
                if (!(AnticheatUtils.getBlock(pos) instanceof BlockAir)) {
                    overAir = false;
                    break;
                }
                pos = pos.down();
            }
            if (overAir) {
                alert(player, "Scaffold");
                return;
            }
        }
        if (noFall.get() && !player.abilities.isFlying()
                && System.currentTimeMillis() - lastClientBoundPacketTime <= 150) {
            final double serverPosX = player.serverPosX / 32D;
            final double serverPosY = player.serverPosY / 32D;
            final double serverPosZ = player.serverPosZ / 32D;
            final double deltaX = Math.abs(data.serverPosX - serverPosX);
            final double deltaY = data.serverPosY - serverPosY;
            final double deltaZ = Math.abs(data.serverPosZ - serverPosZ);

            if (deltaY >= 5 && deltaX <= 10 && deltaZ <= 10 && deltaY <= 40) {
                if (!AnticheatUtils.overVoid(serverPosX, serverPosY, serverPosZ)
                        && AnticheatUtils.distanceToGround(player) > 3
                        && !AnticheatUtils.onLadder(player)
                        && !player.isInWater()
                        && !player.isInLava()) {
                    alert(player, "NoFall");
                }
            }
        }
    }

    /* ------------------------------------------------------------------ */
    /* Reporting                                                          */
    /* ------------------------------------------------------------------ */

    private void alert(EntityPlayer player, String checkName) {
        if (player == null || mc.player == null) {
            return;
        }

        if (ignoreTeammates.get() && mc.player.isOnSameTeam(player)) {
            return;
        }
        final long now = System.currentTimeMillis();

        if (interval.get() > 0) {
            final Map<String, Long> playerFlags = flags.computeIfAbsent(player.getUniqueID(), k -> new HashMap<>());
            final Long last = playerFlags.get(checkName);

            if (last != null && AnticheatUtils.timeBetween(last, now) <= interval.get() * 1000D) {
                return;
            }
            playerFlags.put(checkName, now);
        }

        flaggedNames.add(player.getName());
        if (enemyAdd.get() && !novoline.getPlayerManager().hasType(player.getName(), PlayerManager.EnumPlayerType.FRIEND)) {
            novoline.getPlayerManager().setType(player.getName(), PlayerManager.EnumPlayerType.TARGET);
        }
        alerts.add(0, new Alert(player.getName(), checkName, now));

        while (alerts.size() > 64) {
            alerts.remove(alerts.size() - 1);
        }

        final ChatComponentText message = new ChatComponentText(
                EnumChatFormatting.LIGHT_PURPLE + "Novoline"
                        + EnumChatFormatting.GRAY + " \u00BB "
                        + EnumChatFormatting.WHITE + player.getName()
                        + EnumChatFormatting.GRAY + " detected for "
                        + EnumChatFormatting.LIGHT_PURPLE + checkName);

        if (mc.player != null) {
            mc.player.addChatMessage(message);
        }

        if (shouldPing.get() && mc.player != null && AnticheatUtils.timeBetween(lastAlert, now) >= 1500L) {
            mc.player.playSound("note.pling", 1.0F, 1.0F);
            lastAlert = now;
        }

        if (autoReport.get()) {
            sendPacketNoEvent(new net.minecraft.network.play.client.C01PacketChatMessage(
                    "/wdr " + AnticheatUtils.stripColor(player.getName())));
        }
    }

    /* ------------------------------------------------------------------ */
    /* Accessors for the HUD                                              */
    /* ------------------------------------------------------------------ */

    public boolean shouldRenderHud() {
        return showHud.get();
    }

    public List<Alert> getAlerts() {
        return alerts;
    }

    public Set<String> getFlaggedNames() {
        return flaggedNames;
    }

    /** One recorded cheat flag. */
    public static final class Alert {

        private final String playerName;
        private final String check;
        private final long time;

        Alert(String playerName, String check, long time) {
            this.playerName = playerName;
            this.check = check;
            this.time = time;
        }

        public String getPlayerName() {
            return playerName;
        }

        public String getCheck() {
            return check;
        }

        public long getTime() {
            return time;
        }

    }

}
