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
import cc.novoline.modules.PlayerManager;
import cc.novoline.modules.configurations.annotation.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.IntProperty;
import cc.novoline.modules.configurations.property.object.PropertyFactory;
import cc.novoline.modules.configurations.property.object.StringProperty;
import cc.novoline.modules.exceptions.UnregisteredModuleException;
import cc.novoline.utils.PlayerUtils;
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

import java.util.Objects;

/** Mirrors the client's radar, notifications and HUD via an adb or hdc port forward. */
public final class PhoneSync extends AbstractModule {

    public static final int PORT = 18877;

    @Property("enabled")
    private final BooleanProperty syncEnabled = PropertyFactory.booleanTrue();

    /** Radar 视野半径（方块），手机雷达图边缘到中心的距离。 */
    @Property("radar-range")
    private final IntProperty radarRange = PropertyFactory.createInt(30).minimum(10).maximum(100);

    /** 无线调试开关：通过 Wi-Fi 连接手机（不插 USB）。 */
    @Property("wireless")
    private final BooleanProperty wireless = PropertyFactory.booleanFalse();

    /**
     * 无线调试地址 {@code ip:port}，例如 {@code 192.168.1.50:5555}（adb）
     * 或 {@code 192.168.1.50:8710}（hdc 无线调试）。留空则不连接。
     */
    @Property("wireless-address")
    private final StringProperty wirelessAddress = PropertyFactory.createString("");

    private volatile PhoneSyncSession session;

    public PhoneSync(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "PhoneSync", "Phone Sync", EnumModuleType.MISC,
                "Mirror Radar, notifications and HUD elements to the phone app");
        Manager.put(new Setting("PS_ENABLED", "Enabled", SettingType.CHECKBOX, this, syncEnabled));
        Manager.put(new Setting("PS_RADAR_RANGE", "Radar Range", SettingType.SLIDER, this, radarRange, 5));
        Manager.put(new Setting("PS_WIRELESS", "Wireless Debug", SettingType.CHECKBOX, this, wireless));
        Manager.put(new Setting("PS_WIRELESS_ADDR", "Wireless Address", SettingType.TEXTBOX, this,
                "ip:port (e.g. 192.168.1.50:5555)", this.wirelessAddress, this.wireless::get));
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

        try {
            final PhoneSync sync = modules.getModule(PhoneSync.class);
            if (sync == null) {
                return false;
            }
            final PhoneSyncSession current = sync.session;
            return sync.isEnabled() && sync.syncEnabled.get() && current != null
                    && current.active(System.currentTimeMillis());
        } catch (UnregisteredModuleException unavailable) {
            return false;
        }
    }

    @Override
    public void onEnable() {
        updateSession();
    }

    @Override
    public synchronized void onDisable() {
        if (session != null) {
            session.close();
            session = null;
        }
    }

    @EventTarget
    public void onUpdate(PlayerUpdateEvent event) {
        updateSession();
    }

    private synchronized void updateSession() {
        if (!isEnabled() || !syncEnabled.get()) {
            onDisable();
            return;
        }

        String address = wireless.get() ? Objects.toString(wirelessAddress.get(), "").trim() : null;
        if (session == null || !Objects.equals(session.address, address)) {
            onDisable();
            session = new PhoneSyncSession(address);
        }
        session.update(System.currentTimeMillis(), this::buildPayload);
    }

    /** Builds the JSON snapshot of everything we mirror. */
    String buildPayload(boolean harmony) {
        final Minecraft mc = Minecraft.getInstance();
        final JsonObject root = new JsonObject();
        root.addProperty("ts", System.currentTimeMillis());

        final JsonObject hud = new JsonObject();
        hud.addProperty("userinfo", buildUserInfo());
        hud.add("armor", buildArmor(mc));
        hud.add("potions", buildPotions(mc));
        root.add("hud", hud);

        root.add("notifications", buildNotifications());
        root.add("radar", buildRadar(mc, harmony));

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
    private JsonObject buildRadar(Minecraft mc, boolean harmony) {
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
            object.addProperty("color", harmony ? tabColor(mc, entity) : androidColor(mc, entity));
            players.add(object);
        }

        radar.addProperty("yaw", mc.player.rotationYaw);
        return radar;
    }

    /** Android uses relationship names. HarmonyOS expects tab-list hex colors. */
    private String androidColor(Minecraft mc, Entity entity) {
        PlayerManager players = novoline.getPlayerManager();
        if (players != null) {
            if (players.hasType(entity.getName(), PlayerManager.EnumPlayerType.TARGET)) {
                return "target";
            }
            if (players.hasType(entity.getName(), PlayerManager.EnumPlayerType.FRIEND)) {
                return "friend";
            }
        }
        return PlayerUtils.inTeam(entity, mc.player) ? "team" : "other";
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
}
