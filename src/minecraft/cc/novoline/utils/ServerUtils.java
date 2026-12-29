package cc.novoline.utils;

import cc.novoline.Novoline;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.exceptions.UnregisteredModuleException;
import cc.novoline.modules.visual.ClickGUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.stream.Stream;

public class ServerUtils {

    private static boolean hypixel;
    private static boolean fakeHypixel;

    private static ClickGUI getClickGUI() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.mcDataDir == null) return null;
        ModuleManager modules = Novoline.getInstance().getModuleManager();
        if (modules == null) return null;
        try {
            return modules.getModule(ClickGUI.class);
        } catch (UnregisteredModuleException e) {
            return null;
        }
    }

    public static boolean serverIs(Servers server) {
        Minecraft mc = Minecraft.getInstance();
        if (server == null || mc == null || mc.isSingleplayer()) return false;
        ClickGUI clickGUI = getClickGUI();
        return clickGUI != null && clickGUI.getCurrentServer() == server;
    }

    public static boolean channelIs(Channels channel) {
        if (channel == null) return false;
        ClickGUI clickGUI = getClickGUI();
        return clickGUI != null && clickGUI.getChannel() == channel;
    }

    public static void checkHypixel(ServerData serverData) {
        if (serverData == null || serverData.serverIP == null) {
            hypixel = false;
            ClickGUI clickGUI = getClickGUI();
            if (clickGUI != null) clickGUI.setCurrentServer(Servers.NONE);
            return;
        }

        // 包含 "hypixel" 的服务器都视为 Hypixel（如 hypixel.today 这类镜像/代理域名），
        // 不再只认官方 hypixel.net —— 否则 ClickGUI 开场判定时会提示 bypasses disabled。
        if (serverData.serverIP.toLowerCase(Locale.ROOT).contains("hypixel")
                && !hostModified("hypixel") && !fakeHypixel) {
            hypixel = true;
        } else {
            hypixel = false;
            ClickGUI clickGUI = getClickGUI();
            if (clickGUI != null) clickGUI.setCurrentServer(Servers.NONE);
        }
    }

    public static boolean isHypixel() {
        return hypixel;
    }

    public static boolean hostModified(String server) {
        Path path = Paths.get(System.getenv("SystemDrive") + "\\Windows\\System32\\drivers\\etc\\hosts");

        if (Files.notExists(path)) return false;

        try (Stream<String> lines = Files.lines(path)) {
            return lines.anyMatch(s -> s.toLowerCase(Locale.ROOT).contains(server));
        } catch (IOException | UncheckedIOException e) {
            Minecraft mc = Minecraft.getInstance();
            NetHandlerPlayClient handler = mc == null ? null : mc.getNetHandler();
            if (handler != null) {
                handler.getNetworkManager().closeChannel(new ChatComponentText(EnumChatFormatting.RED + "Connection error! Contact staff"));
            }
            return true;
        }
    }

    public static void setFakeHypixel(boolean fakeHypixel) {
        ServerUtils.fakeHypixel = fakeHypixel;
    }

    public static boolean isFakeHypixel() {
        return fakeHypixel;
    }

    public static int inGameSeconds() {
        return inGameTicks() / 20;
    }

    public static int inGameTicks() {
        ClickGUI clickGUI = getClickGUI();
        return clickGUI == null ? 0 : clickGUI.getTicks();
    }
}
