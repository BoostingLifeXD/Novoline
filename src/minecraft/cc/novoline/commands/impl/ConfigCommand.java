package cc.novoline.commands.impl;

import cc.novoline.Novoline;
import cc.novoline.commands.NovoCommand;
import cc.novoline.modules.configurations.ConfigManager;
import cc.novoline.modules.exceptions.OutdatedConfigException;
import cc.novoline.modules.exceptions.ReadConfigException;
import cc.novoline.utils.messages.MessageFactory;
import cc.novoline.utils.messages.TextMessage;
import ninja.leaping.configurate.objectmapping.ObjectMappingException;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static cc.novoline.utils.messages.MessageFactory.text;
import static cc.novoline.utils.messages.MessageFactory.usage;
import static cc.novoline.utils.notifications.NotificationType.ERROR;
import static cc.novoline.utils.notifications.NotificationType.SUCCESS;
import static java.nio.charset.StandardCharsets.UTF_8;
import static net.minecraft.util.EnumChatFormatting.*;


public final class ConfigCommand extends NovoCommand {

    /* constructors */
    public ConfigCommand(@NonNull Novoline novoline) {
        super(novoline, "config", "list | load (name) | save (name) | delete (name)",
                Arrays.asList("cfg", "conf", "configs", "configure", "configuration"));
    }

    /* methods */
    @Override
    public void process(String[] args) {
        if (args == null || args.length < 1 || args[0] == null) {
            sendHelp( // @off
                    "Configs help:",
                    usage("list", "shows all configs"),
                    usage("load (name)", "loads a config"),
                    usage("save (name)", "saves a config"),
                    usage("delete (name)", "removes a config")
            ); //@on
            return;
        }

        final ConfigManager configManager = this.novoline.getModuleManager().getConfigManager();
        final String command = args[0].toLowerCase(Locale.ROOT);

        switch (command) {
            case "load":
            case "save":
            case "delete": {
                if (args.length != 2) {
                    send("Usage: .config " + command + " <name>", RED);
                    return;
                }

                final String configName = args[1];

                switch (command) {
                    case "load": {
                        loadConfig(configManager, configName);
                        return;
                    }
                    case "save": {
                        saveConfig(configManager, configName);
                        return;
                    }
                    case "delete": {
                        deleteConfig(configManager, configName);
                        return;
                    }

                }

                return;
            }

            case "list": {
                if (args.length != 1) {
                    send("Usage: .config list", RED);
                    return;
                }

                final List<@NonNull String> configs = configManager.getConfigs();

                final TextMessage text = text("List of configs:");
                if (configs.isEmpty()) text.append(" (empty)", RED);

                send(text, true);
                configs.forEach(name -> send(text("> ", GRAY).append(name, GREEN)));

                return;
            }

            default: {
                notifyError("Unknown command: " + args[0]);
            }
        }
    }

    public static void loadConfig(@NonNull ConfigManager configManager, @NonNull String name) {
        if (!isValidConfigName(configManager, name)) return;

        try {
            configManager.load(name, true);
            Novoline.getInstance().getNotificationManager().pop("Loaded config " + name + "!", 2_000, SUCCESS);
        } catch (FileNotFoundException e) {
            Novoline.getInstance().getNotificationManager().pop("Config not found!", 2_000, ERROR);
        } catch (IOException e) {
            Novoline.getLogger().warn("An I/O error occurred while reading config!", e);
            Novoline.getInstance().getNotificationManager().pop("Cannot read config!", 2_000, ERROR);
        } catch (ObjectMappingException e) {
            Novoline.getLogger().warn("An error occurred while deserializing config!", e);
            Novoline.getInstance().getNotificationManager().pop("Cannot load config!", 2_000, ERROR);
        } catch (OutdatedConfigException e) {
            Novoline.getInstance().getNotificationManager().pop("Config is outdated!", 2_000, ERROR);
        } catch (Throwable e) {
            Novoline.getLogger().warn("An unexpected error occurred while loading config!", e);
            Novoline.getInstance().getNotificationManager().pop("Cannot load config!", 2_000, ERROR);
        }
    }

    public static void saveConfig(@NonNull ConfigManager configManager, @NonNull String name) {
        if (!isValidConfigName(configManager, name)) return;

        try {
            configManager.save(name);
            Novoline.getInstance().getNotificationManager().pop("Saved config " + name + "!", 2_000, SUCCESS);
        } catch (ReadConfigException e) {
            Novoline.getLogger().warn("An I/O error occurred while reading config!", e);
            Novoline.getInstance().getNotificationManager().pop("Cannot read config!", 2_000, ERROR);
        } catch (IOException e) {
            Novoline.getLogger().warn("An I/O error occurred while saving config!", e);
            Novoline.getInstance().getNotificationManager().pop("Cannot save config!", 2_000, ERROR);
        } catch (ObjectMappingException e) {
            Novoline.getLogger().warn("An I/O error occurred while serializing config!", e);
            Novoline.getInstance().getNotificationManager().pop("Cannot save config!", 2_000, ERROR);
        } catch (Throwable t) {
            Novoline.getLogger().warn("An unexpected error occurred while saving config!", t);
            Novoline.getInstance().getNotificationManager().pop("Cannot save config!", 2_000, ERROR);
        }
    }

    public static String saveToString(@NonNull ConfigManager configManager, @NonNull String name) {
        if (!isValidConfigName(configManager, name)) return null;

        try {
            return configManager.saveToString(name);
        } catch (IllegalArgumentException e) {
            Novoline.getLogger().warn("An invalid config name was provided while saving config!", e);
            Novoline.getInstance().getNotificationManager().pop("Cannot save config!", 2_000, ERROR);
        } catch (IOException e) {
            Novoline.getLogger().warn("An I/O error occurred while saving config!", e);
            Novoline.getInstance().getNotificationManager().pop("Cannot save config!", 2_000, ERROR);
        } catch (ObjectMappingException e) {
            Novoline.getLogger().warn("An I/O error occurred while serializing config!", e);
            Novoline.getInstance().getNotificationManager().pop("Cannot save config!", 2_000, ERROR);
        }

        return null;
    }

    public static void deleteConfig(@NonNull ConfigManager configManager, @NonNull String name) {
        if (!isValidConfigName(configManager, name)) return;

        try {
            configManager.delete(name);
            Novoline.getInstance().getNotificationManager().pop("Deleted config " + name + "!", 2_000, SUCCESS);
        } catch (FileNotFoundException e) {
            Novoline.getInstance().getNotificationManager().pop("Config not found!", 2_000, ERROR);
        } catch (IOException e) {
            Novoline.getLogger().error("An I/O error occurred while deleting config!", e);
            Novoline.getInstance().getNotificationManager().pop("Cannot delete config!", 2_000, ERROR);
        } catch (Throwable t) {
            Novoline.getLogger().warn("An unexpected error occurred while deleting config!", t);
            Novoline.getInstance().getNotificationManager().pop("Cannot delete config!", 2_000, ERROR);
        }
    }

    private static boolean isValidConfigName(ConfigManager configManager, String name) {
        if (name == null || name.trim().isEmpty()) {
            Novoline.getInstance().getNotificationManager().pop("Name may not be blank!", 2_000, ERROR);
            return false;
        }

        if (name.indexOf('/') >= 0 || name.indexOf('\\') >= 0) {
            Novoline.getInstance().getNotificationManager().pop("Config name may not contain paths!", 2_000, ERROR);
            return false;
        }

        try {
            final Path configsFolder = configManager.getConfigsFolder().toAbsolutePath().normalize();
            final Path configPath = configManager.getConfigPath(name).toAbsolutePath().normalize();

            if (!configsFolder.equals(configPath.getParent())) {
                Novoline.getInstance().getNotificationManager().pop("Config name may not contain paths!", 2_000, ERROR);
                return false;
            }
        } catch (InvalidPathException e) {
            Novoline.getInstance().getNotificationManager().pop("Invalid config name!", 2_000, ERROR);
            return false;
        } catch (IOException e) {
            Novoline.getLogger().error("An I/O error occurred while validating config path!", e);
            Novoline.getInstance().getNotificationManager().pop("Cannot access configs folder!", 2_000, ERROR);
            return false;
        }

        return true;
    }

}
