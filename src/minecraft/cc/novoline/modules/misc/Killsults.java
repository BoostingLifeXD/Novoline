package cc.novoline.modules.misc;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.LoadWorldEvent;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.events.events.PlayerUpdateEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.combat.KillAura;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.utils.ServerUtils;
import cc.novoline.utils.Servers;
import cc.novoline.utils.Timer;
import cc.novoline.utils.tasks.FutureTask;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.play.client.C01PacketChatMessage;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S2FPacketSetSlot;
import net.minecraft.network.play.server.S38PacketPlayerListItem;
import net.minecraft.util.MathHelper;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import static cc.novoline.gui.screen.setting.SettingType.CHECKBOX;
import static cc.novoline.modules.configurations.property.object.PropertyFactory.booleanFalse;
import static cc.novoline.utils.notifications.NotificationType.WARNING;

public final class Killsults extends AbstractModule {

    /* fields */
    private List<EntityPlayer> lastTargets = new CopyOnWriteArrayList<>();
    private List<String> killsults = new CopyOnWriteArrayList<>();
    private final Timer timer = new Timer();
    private Path path = Paths.get(novoline.getPathString() + "Killsults.novo");
    private int order;
    private volatile int stateGeneration;
    private boolean spectator;

    /* properties @off */
    @Property("random-order")
    private final BooleanProperty randomOrder = booleanFalse();

    @Property("chat-detect")
    private final BooleanProperty chat_detect = PropertyFactory.booleanTrue();

    /* constructors @on */
    public Killsults(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "Killsults", "Killsults", EnumModuleType.MISC, "Insults your opponents");
        Manager.put(new Setting("KS_RANDOM", "Random Order", CHECKBOX, this, this.randomOrder));
        Manager.put(new Setting("KS_CHAT", "Chat Detect", CHECKBOX, this, this.chat_detect));
    }

    /* methods */
    @Override
    public void onDisable() {
        stateGeneration++;

        if (!lastTargets.isEmpty()) {
            lastTargets.clear();
        }

        spectator = false;
        order = 0;
    }

    @Override
    public void onEnable() {
        loadSults();
    }

    public void loadSults() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                Files.newInputStream(path), StandardCharsets.UTF_8))) {

            List<String> list = reader.lines().collect(Collectors.toList());

            for (String str : list) {
                if (!str.trim().isEmpty() && !killsults.contains(str)) {
                    killsults.add(str);
                }
            }
        } catch (IOException e) {
            novoline.getNotificationManager().pop("Killsults: cannot read " + path.getFileName(), WARNING);
        }
    }

    private int delay() {
         String name = mc.player.getDisplayName().getFormattedText();
         return name.contains("VIP") || name.contains("MVP") ? 1100 : 3100;
     }

     public int neededDelay() {
         return (int) (delay() - MathHelper.clamp_float(timer.getCurrentMS() - timer.getLastMS(), 0, (float) delay()));
    }

    private void sendSultMessage(EntityPlayer player) {
        sendInsult(player.getName());
        lastTargets.remove(player);
    }

     //events
    @EventTarget
       public void onMessage(PacketEvent event) {
        if (event.getState().equals(PacketEvent.State.INCOMING)) {
            if (event.getPacket() instanceof S2FPacketSetSlot) {
                S2FPacketSetSlot packet = (S2FPacketSetSlot) event.getPacket();

                if (packet.getItem() != null) {
                    String displayName = packet.getItem().getDisplayName();

                    if (displayName.contains("\u00A7") && displayName.contains("Spectator")) {
                        spectator = true;
                    }
                }
            }

            if (!ServerUtils.serverIs(Servers.PRE) && !ServerUtils.serverIs(Servers.LOBBY)) {
                if (!spectator
                        && event.getPacket() instanceof S38PacketPlayerListItem
                        && mc.world != null
                        && mc.player != null) {
                    S38PacketPlayerListItem packet = (S38PacketPlayerListItem) event.getPacket();

                    for (S38PacketPlayerListItem.AddPlayerData playerData : packet.playersDataList()) {
                        EntityPlayer player = mc.world.getPlayerEntityByUUID(playerData.getProfile().getId());

                        if (packet.getAction().equals(S38PacketPlayerListItem.Action.REMOVE_PLAYER)
                                && player != null
                                && player != mc.player) {
                            if (playerData.getProfile().getName() == null && player.getHealth() < player.getMaxHealth() && lastTargets.contains(player)) {
                                if (timer.delay(delay())) {
                                    sendSultMessage(player);
                                } else {
                                    final int generation = stateGeneration;

                                    novoline.getTaskManager().queue(new FutureTask(neededDelay()) {
                                        @Override
                                        public void execute() {
                                            if (isEnabled() && generation == stateGeneration && lastTargets.contains(player)) {
                                                sendSultMessage(player);
                                            }
                                        }

                                        @Override
                                        public void run() {

                                        }
                                    });
                                }
                            }
                        }
                    }
                }

            } else if (spectator) {
                spectator = false;
            }
        }
    }

    @EventTarget
    public void onLoadWorld(LoadWorldEvent event) {
        stateGeneration++;

        if (!lastTargets.isEmpty()) {
            lastTargets.clear();
        }

        spectator = false;
        order = 0;
    }

    @EventTarget
    public void onUpdate(PlayerUpdateEvent event) {
        if (isEnabled(KillAura.class) && getModule(KillAura.class).shouldAttack()) {
            KillAura killAura = getModule(KillAura.class);

            if (killAura.getTarget() != null && killAura.getTarget() instanceof EntityPlayer) {
                EntityPlayer target = (EntityPlayer) killAura.getTarget();

                if (!lastTargets.contains(target)) {
                    lastTargets.add(target);
                }
            }
        }
    }

    /**
     * Detects kill announcements in chat (e.g. "Player was slain by &lt;name&gt;") and
     * insults the victim. Ported from Tenacity's {@code Killsults}.
     */
    @EventTarget
    public void onChat(PacketEvent event) {
        if (!chat_detect.get()) {
            return;
        }
        if (!event.getState().equals(PacketEvent.State.INCOMING)) {
            return;
        }
        if (!(event.getPacket() instanceof S02PacketChat)) {
            return;
        }
        if (mc.player == null) {
            return;
        }

        final String message = ((S02PacketChat) event.getPacket()).getChatComponent().getUnformattedText();

        if (message.contains(":")) {
            return;
        }

        final String name = mc.player.getName();

        if (message.contains("by " + name)
                || message.contains("para " + name)
                || message.contains("fue destrozado a manos de " + name)) {
            sendInsult(message.trim().split(" ")[0]);
        }
    }

    /**
     * Sends the next insult, substituting the victim's name for the {@code {player}},
     * {@code {}} or {@code %s} placeholder.
     */
    private void sendInsult(String victimName) {
        String[] available = killsults.toArray(new String[0]);

        if (available.length == 0) {
            return;
        }

        if (randomOrder.get()) {
            order = ThreadLocalRandom.current().nextInt(available.length);
        } else {
            order = Math.floorMod(order + 1, available.length);
        }

        String message = available[order].replace("\u00A7", "");
        message = message.replace("{player}", victimName).replace("{}", victimName).replace("%s", victimName);

        // Sprinkle zero-width joiners so the server's chat filter does not catch the literal.
        final StringBuilder obfuscated = new StringBuilder(message.length() * 2);

        for (char c : message.toCharArray()) {
            obfuscated.append(c);

            for (int i = 0; i < ThreadLocalRandom.current().nextInt(0, 3); i++) {
                obfuscated.append('\u05fc');
            }
        }

        sendPacketNoEvent(new C01PacketChatMessage(obfuscated.toString()));
        timer.reset();
    }

    public List<String> getKillsults() {
        return killsults;
    }

    /**
     * Writes the current insult list back to {@link #path} as UTF-8 so that
     * changes made through {@code .killsults add/remove/clear} survive a restart.
     */
    public void saveSults() {
        try {
            Files.createDirectories(path.getParent());
            Files.write(path, killsults, StandardCharsets.UTF_8);
        } catch (IOException e) {
            novoline.getNotificationManager().pop("Killsults: cannot save " + path.getFileName(), WARNING);
        }
    }

    public Path getPath() {
        return path;
    }
}
