package cc.novoline;

import cc.novoline.commands.NovoCommandHandler;
import cc.novoline.gui.screen.alt.repository.AltRepositoryGUI;
import cc.novoline.gui.screen.click.DiscordGUI;
import cc.novoline.gui.screen.dropdown.DropdownGUI;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.PlayerManager;
import cc.novoline.utils.fonts.api.FontManager;
import cc.novoline.utils.fonts.impl.SimpleFontManager;
import cc.novoline.utils.notifications.NotificationManager;
import cc.novoline.utils.tasks.TaskManager;
import com.thealtening.api.response.Account;
import com.thealtening.api.retriever.AsynchronousDataRetriever;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
//import net.skidunion.irc.IRCClient;
//import net.skidunion.irc.entities.UserEntity;
//import net.skidunion.security.Protection;
import ninja.leaping.configurate.objectmapping.ObjectMappingException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.CompletableFuture;

public final class Novoline {

    /* fields */
    private final boolean BETA = true;
    private final boolean Special = false;
    private final boolean HOTFIX = false;

    private final boolean AD = false;


    private static Novoline INSTANCE;

    private final Minecraft mc = Minecraft.getInstance();
    private final Path dataFolder;

    public String version = "@VERSION@";

    /* managers */ // todo public fields
    private final NovoCommandHandler novoCommandHandler = new NovoCommandHandler(this);
    private ModuleManager moduleManager;
    public TaskManager taskManager;
    public PlayerManager playerManager;
    private final AsynchronousDataRetriever dataRetriever = new AsynchronousDataRetriever(null);
    public NotificationManager notificationManager;
    public FontManager fontManager = SimpleFontManager.create();

    /** Stable user identifier shown in the HUD, derived from the local user and host. */
    //public static final String UserID = computeUserId();
    public static String UserID = "3381";
    private static final Logger LOGGER = LogManager.getLogger();

    private static String computeUserId() {
        String seed = (System.getProperty("user.name", "user") + "@" + getHostName()).toLowerCase();
        return String.format("%08X", seed.hashCode()).substring(0, 8) + "-" + Integer.toHexString(seed.length()).toUpperCase();
    }

    private static String getHostName() {
        try {
            return java.net.InetAddress.getLocalHost().getHostName();
        } catch (Exception ignored) {
            return "localhost";
        }
    }

    /**
     * 当前登录的客户端用户名，登录成功后由 {@link #setLoggedInUser} 设置。
     * 在聊天栏和玩家列表里显示为 {@code Name (username)}：自己的名字用这个值，
     * 其他玩家通过验证服务的 roster 映射得到，所以所有客户端都能互相看到。
     */
    private static String LOCAL_USERNAME = "BoostingLife";

    /** 当前登录用户的用户组（Admin / Beta / Default / Youtube）。 */
    private static String LOCAL_ROLE = cc.novoline.auth.UserRole.DEFAULT;

    /**
     * 多用户验证：向内部验证服务查询 username 对应的 UID 是否与 {@code uid} 匹配。
     * 数据库与账号信息在服务端，客户端只做 HTTP 请求。
     */
    public static boolean isValidUser(@Nullable String username, @Nullable String uid) {
        return cc.novoline.auth.UserAuth.verify(username, uid);
    }

    /**
     * Switches the active client user after a successful login.
     */
    public static void setLoggedInUser(@Nullable String username, @Nullable String uid) {
        if (username != null && uid != null) {
            LOCAL_USERNAME = username;
            UserID = uid;
            LOCAL_ROLE = cc.novoline.auth.UserAuth.getLastRole();
        }
    }

    /** @return the user group of the logged-in user. */
    public static String getLocalRole() {
        return LOCAL_ROLE;
    }

    /** @return the username of the local user, or {@code null} when unknown. */
    public static @Nullable String getLocalUsername() {
        return LOCAL_USERNAME;
    }

    /**
     * @return the {@code §7(coloured username§7)} suffix used after the local
     * player's name, or an empty string when there is no username.
     */
    public static String getLocalUsernameTag() {
        final String username = getLocalUsername();
        return username == null ? "" : buildUsernameTag(username, LOCAL_ROLE);
    }

    /**
     * @return the client username shown after {@code mcName}: our own session name
     *         maps to the logged-in username, other players come from the roster.
     */
    public static @Nullable String getUsernameForPlayer(@Nullable String mcName) {
        if (mcName == null) {
            return null;
        }

        final String ownName = Minecraft.getInstance().getSession().getUsername();

        if (ownName != null && ownName.equals(mcName)) {
            return LOCAL_USERNAME;
        }

        return cc.novoline.auth.UserRoster.getUsername(mcName);
    }

    /** @return the user group (Admin/Beta/Default/Youtube) for {@code mcName}. */
    public static @Nullable String getRoleForPlayer(@Nullable String mcName) {
        if (mcName == null) {
            return null;
        }

        final String ownName = Minecraft.getInstance().getSession().getUsername();

        if (ownName != null && ownName.equals(mcName)) {
            return LOCAL_ROLE;
        }

        return cc.novoline.auth.UserRoster.getRole(mcName);
    }

    /**
     * @return the {@code §7(coloured username§7)} suffix for {@code mcName}, or an
     * empty string when the player is not a registered client user.
     */
    public static String getUsernameTag(@Nullable String mcName) {
        final String username = getUsernameForPlayer(mcName);
        return username == null || username.isEmpty() ? "" : buildUsernameTag(username, getRoleForPlayer(mcName));
    }

    /** Builds the {@code §7(<username in its group colour>§7)} suffix. */
    public static String buildUsernameTag(String username, String role) {
        return "\u00A77(" + cc.novoline.auth.UserRole.colored(username, role) + "\u00A77)\u00A7r";
    }

    /* gui */
    public DiscordGUI discordGUI;
    public DropdownGUI dropDownGUI;
    public AltRepositoryGUI altRepositoryGUI;
    public cc.novoline.gui.screen.click.ModernGUI modernGUI;

//    public IRCClient irc;
//    private Protection protection;

    /* misc */
    private ServerData lastConnectedServer;

    /* constructors */
    public Novoline() {
        if (INSTANCE != null) {
            throw new IllegalStateException("Cannot instantiate " + getClass().getCanonicalName() + " twice");
        }
    }
    /* methods */
    public void onStart() {
    }

    public void onLoaded() {
    }

    public void onDisable() {
        try {
            getModuleManager().getConfigManager().save("default");
        } catch (IOException e) {
            getLogger().warn("An I/O error occurred while " + e.getMessage() + "!", e);
        } catch (ObjectMappingException e) {
            getLogger().warn("An I/O error occurred while serializing config!", e);
        }
    }

    {
        this.dataFolder = Paths.get(mc.mcDataDir.getAbsolutePath()).resolve("Novoline");
    }

//    public IRCClient getIRC() {
//        return irc;
//    }

    public NovoCommandHandler getNovoCommandHandler() {
        return novoCommandHandler;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    public PlayerManager getPlayerManager() {
        return playerManager;
    }

    public TaskManager getTaskManager() {
        return taskManager;
    }

    public AsynchronousDataRetriever getDataRetriever() {
        return dataRetriever;
    }

    public DiscordGUI getDiscordGUI() {
        return discordGUI;
    }

    public DropdownGUI getDropDownGUI() {
        return dropDownGUI;
    }

    public cc.novoline.gui.screen.click.ModernGUI getModernGUI() {
        return modernGUI;
    }

    public AltRepositoryGUI getAltRepositoryGUI() {
        return altRepositoryGUI;
    }

    public String getVersion() {
        String version = /*this.version.toCharArray()[0] != '@' ? this.version :*/ new SimpleDateFormat("270101").format(new Date());
        return version + (BETA ? "-BETA" : "") + (HOTFIX ? "-H" : "")+(Special ? "-SL" : "") +(AD ? "-the BEST alts shop | minecraft.net |" : "")  ;
    }

    public Path getDataFolder() {
        return dataFolder/*Paths.get(this.mc.mcDataDir.getAbsolutePath() + "\\Novoline")*/;
    }

    public String getPathString() {
        return mc.mcDataDir.getAbsolutePath() + "\\Novoline\\";
    }

    public CompletableFuture<Account> generateAlteningAlt() {
        return dataRetriever.getAccountDataAsync();
    }

    public ServerData getLastConnectedServer() {
        return lastConnectedServer;
    }

    public void setLastConnectedServer(@NotNull ServerData lastConnectedServer) {
        this.lastConnectedServer = lastConnectedServer;
    }

    public void init() {

    }

    public String Xor(Object obj, String key) {
        StringBuilder sb = new StringBuilder();
        char[] keyChars = key.toCharArray();

        int i = 0;

        for (char c : obj.toString().toCharArray()) {
            sb.append((char) (c ^ keyChars[i % keyChars.length]));
            i++;
        }

        return sb.toString();
    }

    public boolean isAnythingNull() {
        return moduleManager == null || playerManager == null || notificationManager == null;
    }

    public NotificationManager getNotificationManager() {
        return notificationManager;
    }

    public FontManager getFontManager() {
        return fontManager;
    }

    public Minecraft getMinecraft() {
        return mc;
    }

    public static Logger getLogger() {
        return LOGGER;
    }

    public static Novoline getInstance() {
        try {
            if (INSTANCE == null) INSTANCE = new Novoline();
            return INSTANCE;
        } catch (Throwable t) {
            LOGGER.warn(t);
            throw t;
        }
    }

    public void setModuleManager(ModuleManager moduleManager) {
        this.moduleManager = moduleManager;
    }

//    public Protection getProtection() {
//        return protection;
//    }

//    public void setProtection(Protection protection) {
//        this.protection = protection;
//    }
    //endregion

//    public UserEntity getIRCUser(String name) {
//        return irc.getUserManager().findByNickname(name);
//    }

    public int viaVersion() {
        return 404;
    }
}
