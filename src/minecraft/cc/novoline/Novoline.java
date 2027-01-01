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
import cc.novoline.web.WebSettingsServer;
import com.thealtening.api.response.Account;
import com.thealtening.api.retriever.AsynchronousDataRetriever;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.util.Session;
import ninja.leaping.configurate.objectmapping.ObjectMappingException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.CompletableFuture;

public final class Novoline {

    /* fields */
    private final boolean BETA = true;
    private final boolean Special = false;
    private final boolean HOTFIX = false;

    private final boolean AD = false;


    private static volatile Novoline INSTANCE;

    private final Minecraft mc;
    private final Path dataFolder;

    public String version = "@VERSION@";

    // Keep managers behind getters because startup assigns them in stages.
    private final NovoCommandHandler novoCommandHandler;
    private final AsynchronousDataRetriever dataRetriever;
    private final SimpleFontManager fontManager;
    private ModuleManager moduleManager;
    private WebSettingsServer webSettings;
    private TaskManager taskManager;
    private PlayerManager playerManager;
    private NotificationManager notificationManager;

    /** User identifier shown in the HUD, updated after login. */
    public static String UserID = "3381";
    private static final Logger LOGGER = LogManager.getLogger();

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

    private static boolean isLocalPlayer(@NotNull String mcName) {
        final Minecraft client = Minecraft.getInstance();
        final Session session = client == null ? null : client.getSession();
        return session != null && mcName.equals(session.getUsername());
    }

    /**
     * @return the client username shown after {@code mcName}: our own session name
     *         maps to the logged-in username, other players come from the roster.
     */
    public static @Nullable String getUsernameForPlayer(@Nullable String mcName) {
        if (mcName == null) {
            return null;
        }

        if (isLocalPlayer(mcName)) {
            return LOCAL_USERNAME;
        }

        return cc.novoline.auth.UserRoster.getUsername(mcName);
    }

    /** @return the user group (Admin/Beta/Default/Youtube) for {@code mcName}. */
    public static @Nullable String getRoleForPlayer(@Nullable String mcName) {
        if (mcName == null) {
            return null;
        }

        if (isLocalPlayer(mcName)) {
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

    /* misc */
    private ServerData lastConnectedServer;

    /* constructors */
    private Novoline() {
        mc = Minecraft.getInstance();
        if (mc == null || mc.mcDataDir == null) {
            throw new IllegalStateException("Minecraft must initialize its data directory before starting Novoline");
        }

        dataFolder = mc.mcDataDir.toPath().toAbsolutePath().resolve("Novoline");
        novoCommandHandler = new NovoCommandHandler(this);
        dataRetriever = new AsynchronousDataRetriever(null);
        fontManager = SimpleFontManager.create();
    }

    /* methods */
    public void onStart() {
        // Both renderers reload in place. Keep the original for packs that supply crack.png.
        FontRenderer crack = mc.fontRendererCrack;
        ((IReloadableResourceManager) mc.getResourceManager()).registerReloadListener(resources -> {
            fontManager.onResourceManagerReload(resources);
            mc.fontRendererCrack = fontManager.useAsciiFont() ? mc.fontRendererObj : crack;
        });
    }

    void onModulesRegistered() {
        playerManager = new PlayerManager(this, "players.novo");
        taskManager = new TaskManager();
        notificationManager = new NotificationManager();
    }

    public void onLoaded() {
    }

    void startWebSettings() {
        if (webSettings == null) webSettings = WebSettingsServer.start(this);
    }

    public void onDisable() {
        if (webSettings != null) {
            webSettings.close();
            webSettings = null;
        }
        if (moduleManager == null) {
            return;
        }

        try {
            moduleManager.getConfigManager().save("default");
        } catch (IOException e) {
            getLogger().warn("An I/O error occurred while " + e.getMessage() + "!", e);
        } catch (ObjectMappingException e) {
            getLogger().warn("An I/O error occurred while serializing config!", e);
        }
    }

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
        String version = new SimpleDateFormat("270101").format(new Date());
        return version + (BETA ? "-BETA" : "") + (HOTFIX ? "-H" : "")+(Special ? "-SL" : "") +(AD ? "-the BEST alts shop | minecraft.net |" : "")  ;
    }

    public Path getDataFolder() {
        return dataFolder;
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

    public boolean isAnythingNull() {
        return moduleManager == null || playerManager == null || taskManager == null || notificationManager == null;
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
        final Novoline instance = INSTANCE;
        return instance != null ? instance : initializeInstance();
    }

    private static synchronized Novoline initializeInstance() {
        try {
            if (INSTANCE == null) {
                INSTANCE = new Novoline();
            }
            return INSTANCE;
        } catch (Throwable t) {
            LOGGER.warn(t);
            throw t;
        }
    }

    public void setModuleManager(ModuleManager moduleManager) {
        this.moduleManager = moduleManager;
    }

    public int viaVersion() {
        return 404;
    }
}
