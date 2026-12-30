package cc.novoline.modules.misc;

import cc.novoline.Novoline;
import cc.novoline.events.EventTarget;
import cc.novoline.events.events.PlayerUpdateEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.IntProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.utils.notifications.Notification;
import cc.novoline.utils.notifications.NotificationManager;
import cc.novoline.utils.notifications.NotificationType;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Mirrors the client's Radar, notification feed and the PotionHUD / UserInfo /
 * ArmorHUD elements to an Android app over a local ADB-forwarded HTTP channel.
 *
 * <p>Phone app listens on 127.0.0.1:18877 (inside the phone); we run
 * {@code adb forward tcp:18877 tcp:18877} so that address reaches it from the PC.
 * While the phone confirms it is receiving data, the client hides those elements
 * locally so they only appear on the phone.</p>
 */
public final class PhoneSync extends AbstractModule {

    /** Port the phone app listens on, forwarded by adb. */
    public static final int PORT = 18877;

    /** Where the client thinks adb is; falls back to PATH lookup. */
    private static final String DEFAULT_ADB = "adb";

    @Property("enabled")
    private final BooleanProperty enabled = PropertyFactory.booleanTrue();

    /** Radar 视野半径（方块），手机雷达图边缘到中心的距离。 */
    @Property("radar-range")
    private final IntProperty radarRange = PropertyFactory.createInt(30).minimum(10).maximum(100);

    private final List<String> unknownAdb = new CopyOnWriteArrayList<>();

    private volatile boolean forwarded;
    private volatile boolean phoneActive;
    private volatile long lastPushAt;
    private long lastConnectAttemptAt;
    private boolean portTried;

    /** Wall-clock time of the last successful POST. */
    private volatile long lastOkAt;
    /** Consecutive failed POSTs; the phone is considered gone after a few. */
    private volatile int consecutiveFailures;

    /** How many consecutive failures before we consider the phone disconnected. */
    private static final int FAILURE_TOLERANCE = 3;

    public PhoneSync(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "PhoneSync", "Phone Sync", EnumModuleType.MISC,
                "Mirror Radar, notifications and HUD elements to the phone app");
        Manager.put(new Setting("PS_ENABLED", "Enabled", SettingType.CHECKBOX, this, enabled));
        Manager.put(new Setting("PS_RADAR_RANGE", "Radar Range", SettingType.SLIDER, this, radarRange, 5));
    }

    /** @return whether the phone app confirmed it is showing the mirrored data. */
    public static boolean isPhoneActive() {
        final Novoline novoline = Novoline.getInstance();

        if (novoline == null) {
            return false;
        }

        final ModuleManager modules = novoline.getModuleManager();

        if (modules == null) {
            return false;
        }

        final PhoneSync sync = modules.getModule(PhoneSync.class);
        return sync != null && sync.isEnabled() && sync.phoneActive;
    }

    @Override
    public void onEnable() {
        forwarded = false;
        phoneActive = false;
        lastConnectAttemptAt = 0L;
        startAdbForward();
    }

    @Override
    public void onDisable() {
        phoneActive = false;
        forwarded = false;
        sendHide(false);
    }

    /** Runs {@code adb forward tcp:18877 tcp:18877} once, off the main thread. */
    private void startAdbForward() {
        final Thread thread = new Thread(() -> {
            try {
                final Process process = new ProcessBuilder(DEFAULT_ADB, "forward",
                        "tcp:" + PORT, "tcp:" + PORT).redirectErrorStream(true).start();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while (reader.readLine() != null) {
                        // drain output so the process can exit
                    }
                }

                forwarded = process.waitFor() == 0;

                if (!forwarded) {
                    unknownAdb.add("adb forward failed");
                }
            } catch (Exception e) {
                unknownAdb.add("adb unavailable: " + e.getMessage());
            }
        }, "novoline-phone-adb");

        thread.setDaemon(true);
        thread.start();
    }

    @EventTarget
    public void onUpdate(PlayerUpdateEvent event) {
        if (!enabled.get()) {
            return;
        }

        final long now = System.currentTimeMillis();

        // push at most ~10 times a second
        if (now - lastPushAt < 100L) {
            return;
        }

        lastPushAt = now;

        if (!forwarded && now - lastConnectAttemptAt > 5000L) {
            lastConnectAttemptAt = now;
            startAdbForward();
        }

        // Snapshot and HTTP must not run on the game thread.
        if (pushInFlight) {
            return;
        }

        pushInFlight = true;

        // Take the snapshot on the game thread (it reads world/player state), then
        // do the HTTP call on a worker thread so the game never blocks on it.
        final String json = buildPayload();

        final Thread thread = new Thread(() -> {
            try {
                final boolean ok = post(json);

                if (ok) {
                    lastOkAt = System.currentTimeMillis();
                    consecutiveFailures = 0;
                    phoneActive = true;
                } else {
                    // A single timeout (phone hiccup, adb forward jitter) must not flip
                    // the HUD back on: only mark the phone gone after a few failures.
                    if (++consecutiveFailures >= FAILURE_TOLERANCE) {
                        phoneActive = false;
                    }
                }
            } finally {
                pushInFlight = false;
            }
        }, "novoline-phone-push");

        thread.setDaemon(true);
        thread.start();
    }

    /** True while a snapshot is being taken/pushed (main thread reads this to skip). */
    private volatile boolean pushInFlight;

    /** Tells the phone whether it should show (or stop showing) the HUD data. */
    private void sendHide(boolean hide) {
        final Thread thread = new Thread(() -> post("{\"hide\":" + hide + "}"), "novoline-phone-hide");
        thread.setDaemon(true);
        thread.start();
    }

    /** Builds the JSON snapshot of everything we mirror. */
    private String buildPayload() {
        final Minecraft mc = Minecraft.getInstance();
        final JsonObject root = new JsonObject();
        root.addProperty("ts", System.currentTimeMillis());

        final JsonObject hud = new JsonObject();
        hud.addProperty("userinfo", buildUserInfo());
        hud.add("armor", buildArmor(mc));
        hud.add("potions", buildPotions(mc));
        root.add("hud", hud);

        root.add("notifications", buildNotifications());
        root.add("radar", buildRadar(mc));

        return root.toString();
    }

    private String buildUserInfo() {
        final Novoline novoline = Novoline.getInstance();
        return "Build - " + novoline.getVersion() + " | UID - " + Novoline.UserID;
    }

    /** Armor slots and durability (mirrors ArmorHUD). */
    private JsonArray buildArmor(Minecraft mc) {
        final JsonArray array = new JsonArray();

        if (mc.player == null) {
            return array;
        }

        for (int slot = 3; slot >= 0; --slot) {
            final ItemStack armor = mc.player.inventory.armorInventory[slot];

            if (armor == null) {
                continue;
            }

            array.add(armorJson(armor, slot));
        }

        if (mc.player.getCurrentEquippedItem() != null) {
            array.add(armorJson(mc.player.getCurrentEquippedItem(), 4));
        }

        return array;
    }

    private JsonObject armorJson(ItemStack stack, int slot) {
        final JsonObject object = new JsonObject();
        object.addProperty("slot", slot);
        object.addProperty("name", stack.getDisplayName());
        object.addProperty("damage", stack.getMaxDamage() - stack.getItemDamage());
        object.addProperty("maxDamage", stack.getMaxDamage());
        object.addProperty("stackSize", stack.stackSize);
        return object;
    }

    /** Potion effects with amplifier and remaining duration (mirrors PotionHUD). */
    private JsonArray buildPotions(Minecraft mc) {
        final JsonArray array = new JsonArray();

        if (mc.player == null) {
            return array;
        }

        for (PotionEffect effect : mc.player.getActivePotionEffects()) {
            final int id = effect.getPotionID();

            if (id < 0 || id >= Potion.potionTypes.length || Potion.potionTypes[id] == null) {
                continue;
            }

            final Potion potion = Potion.potionTypes[id];
            final JsonObject object = new JsonObject();
            object.addProperty("name", potion.getName());
            object.addProperty("level", effect.getAmplifier() + 1);
            object.addProperty("duration", effect.getDuration());
            array.add(object);
        }

        return array;
    }

    /** Current notifications (title, text, type, delay). */
    private JsonArray buildNotifications() {
        final JsonArray array = new JsonArray();
        final Novoline novoline = Novoline.getInstance();
        final NotificationManager manager = novoline.getNotificationManager();

        if (manager == null) {
            return array;
        }

        for (Notification notification : manager.getNotifications()) {
            final JsonObject object = new JsonObject();
            object.addProperty("title", notification.getCallReason());
            object.addProperty("message", notification.getMessage());
            object.addProperty("type", notification.getType() == null ? NotificationType.INFO.name()
                    : notification.getType().name());
            object.addProperty("delay", notification.getDelay());
            array.add(object);
        }

        return array;
    }

    /** Nearby players relative to the local player (mirrors the Radar drawing). */
    private JsonObject buildRadar(Minecraft mc) {
        final JsonObject radar = new JsonObject();
        radar.addProperty("active", mc.player != null && mc.world != null);
        radar.addProperty("range", radarRange.get());

        final JsonArray players = new JsonArray();
        radar.add("players", players);

        if (mc.player == null || mc.world == null) {
            return radar;
        }

        for (Entity entity : mc.world.getLoadedEntityList()) {
            if (entity == mc.player || !(entity instanceof EntityPlayer) || entity.isInvisible()) {
                continue;
            }

            // Bots and NPCs are hidden from the radar.
            if (isBotOrNpc(entity)) {
                continue;
            }

            final JsonObject object = new JsonObject();
            object.addProperty("name", entity.getName());
            object.addProperty("dx", entity.posX - mc.player.posX);
            object.addProperty("dy", entity.posY - mc.player.posY);
            object.addProperty("dz", entity.posZ - mc.player.posZ);
            object.addProperty("color", tabColor(mc, entity));
            players.add(object);
        }

        radar.addProperty("yaw", mc.player.rotationYaw);
        return radar;
    }

    /** Bot/NPC detection shared with the rest of the client. */
    private boolean isBotOrNpc(Entity entity) {
        // NPC: §8[NPC] nametag (same check as Notifier)
        if (entity.getDisplayName() != null
                && entity.getDisplayName().getFormattedText().contains("\u00A78[NPC]")) {
            return true;
        }

        // Bots: generic anti-bot heuristic (UUID version 2, dead/missing name...)
        return cc.novoline.modules.anticheat.AnticheatUtils.isInvalidTarget(entity);
    }

    /**
     * Dot colour taken from the player tab list: the first colour code of the
     * name that the tab shows (team colour / server prefix), as "#RRGGBB".
     */
    private String tabColor(Minecraft mc, Entity entity) {
        try {
            if (mc.getNetHandler() != null && mc.ingameGUI != null) {
                final net.minecraft.client.network.NetworkPlayerInfo info =
                        mc.getNetHandler().getPlayerInfo(entity.getName());

                if (info != null) {
                    final String displayName = mc.ingameGUI.getTabList().getPlayerDisplayName(info);
                    final String hex = colorCodeToHex(displayName);

                    if (hex != null) {
                        return hex;
                    }
                }
            }
        } catch (Exception ignored) {
            // fall through to the white default
        }

        return "#FFFFFF";
    }

    /** Finds the first § colour code in {@code text} and maps it to "#RRGGBB". */
    private static String colorCodeToHex(String text) {
        if (text == null) {
            return null;
        }

        for (int i = 0; i + 1 < text.length(); i++) {
            if (text.charAt(i) != '\u00A7') {
                continue;
            }

            final int index = "0123456789abcdef".indexOf(Character.toLowerCase(text.charAt(i + 1)));

            if (index >= 0) {
                return String.format("#%06X", CHAT_COLORS[index]);
            }
        }

        return null;
    }

    /** The 16 Minecraft chat colour codes as 0xRRGGBB. */
    private static final int[] CHAT_COLORS = {
            0x000000, 0x0000AA, 0x00AA00, 0x00AAAA,
            0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF,
            0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
    };

    /** POSTs JSON to the phone; returns whether the phone accepted it. */
    private boolean post(String json) {
        HttpURLConnection connection = null;

        try {
            connection = (HttpURLConnection) new URL("http://127.0.0.1:" + PORT + "/sync").openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(800);
            connection.setReadTimeout(800);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("User-Agent", "Novoline-PhoneSync");

            try (OutputStream out = connection.getOutputStream()) {
                out.write(json.getBytes(StandardCharsets.UTF_8));
            }

            final int code = connection.getResponseCode();
            return code >= 200 && code < 300;
        } catch (Exception ignored) {
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
