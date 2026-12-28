package cc.novoline.modules;

import cc.novoline.Novoline;
import cc.novoline.utils.java.Checks;
import cc.novoline.utils.java.Helpers;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import ninja.leaping.configurate.ConfigurationNode;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @author xDelsy
 */
public final class PlayerManager {

    /* field */
    private final Logger logger = LogManager.getLogger();
    private final Config config;

    private final Map<String, EnumPlayerType> players = Collections.synchronizedMap(new LinkedHashMap<>());

    /* constructors */
    public PlayerManager(@NotNull Novoline novoline, @NotNull String s) {
        this.config = Config.fromPath(novoline.getDataFolder().resolve(s));
        config.load();

        addPlayersFromConfig();
    }

    /* methods */
    private void addPlayersFromConfig() {
        EnumPlayerType[] types = EnumPlayerType.values();
        Set<? extends Map.Entry<Object, ? extends ConfigurationNode>> entries = config.getRootNode()
                .getChildrenMap().entrySet();

        synchronized (players) {
            for (Map.Entry<Object, ? extends ConfigurationNode> entry : entries) {
                Object configuredName = entry.getKey();

                if (configuredName == null) {
                    logger.warn("Ignoring player entry with null name");
                    continue;
                }

                String name = String.valueOf(configuredName);

                if (Helpers.isBlank(name)) {
                    logger.warn("Ignoring player entry with blank name");
                    continue;
                }

                name = name.toLowerCase(Locale.ROOT);
                ConfigurationNode node = entry.getValue();

                if (node == null) {
                    logger.warn("Ignoring player entry with null value: " + name);
                    continue;
                }

                int ordinal = node.getInt(-1);

                if (ordinal < 0 || ordinal >= types.length) {
                    logger.warn("Ignoring player entry with invalid type: " + name + " = " + ordinal);
                    continue;
                }

                players.put(name, types[ordinal]);
            }
        }
    }

    public List<String> whoHas(@NotNull EnumPlayerType type) {
        Checks.notNull(type, "type");

        synchronized (players) {
            return players.entrySet().stream().filter(e -> e.getValue() == type).map(Map.Entry::getKey)
                    .collect(Collectors.toCollection(ObjectArrayList::new));
        }
    }

    public @Nullable EnumPlayerType getType(@Nullable String name) {
        if (Helpers.isBlank(name)) {
            return null;
        }

        String key = name.toLowerCase(Locale.ROOT);
        return players.get(key);
    }

    public boolean hasType(@Nullable String name, @NotNull EnumPlayerType type) {
        Checks.notNull(type, "type");

        if (Helpers.isBlank(name)) {
            return false;
        }

        String key = name.toLowerCase(Locale.ROOT);
        return players.get(key) == type;
    }

    public boolean setType(String name, @NotNull EnumPlayerType type) {
        Checks.notBlank(name, "name");
        Checks.notNull(type, "type");

        String key = name.toLowerCase(Locale.ROOT);
        synchronized (players) {
            EnumPlayerType currentValue = players.get(key);

            if (currentValue == type) {
                return false;
            }

            players.put(key, type);
            updateConfigNode();
            return true;
        }
    }

    public boolean removeType(@NotNull EnumPlayerType type,
                              @NotNull Predicate<Map.Entry<String, EnumPlayerType>> predicate) {
        Checks.notNull(type, "type");
        Checks.notNull(predicate, "predicate");

        synchronized (players) {
            boolean removed = players.entrySet().removeIf(entry -> entry.getValue() == type && predicate.test(entry));

            if (removed) {
                updateConfigNode();
            }

            return removed;
        }
    }

    public boolean removeType(String name, @NotNull EnumPlayerType type) {
        Checks.notNull(type, "type");

        if (Helpers.isBlank(name)) {
            return false;
        }

        String key = name.toLowerCase(Locale.ROOT);
        synchronized (players) {
            if (players.get(key) != type) {
                return false;
            }

            players.remove(key);
            updateConfigNode();
            return true;
        }
    }

    public boolean removePlayer(String name) {
        Checks.notBlank(name, "name");

        String key = name.toLowerCase(Locale.ROOT);
        synchronized (players) {
            boolean removed = players.remove(key) != null;

            if (removed) {
                updateConfigNode();
            }

            return removed;
        }
    }

    private void updateConfigNode() {
        ConfigurationNode root = config.getLoader().createEmptyNode();

        synchronized (players) {
            for (Map.Entry<String, EnumPlayerType> entry : players.entrySet()) {
                String name = entry.getKey();
                EnumPlayerType type = entry.getValue();

                root.getNode(name).setValue(type.ordinal());
            }

            config.setRootNode(root);
        }
    }

    public Config getConfig() {
        return config;
    }

    public Logger getLogger() {
        return logger;
    }

    /**
     * @author xDelsy
     */
    public enum EnumPlayerType {

        FRIEND(),
        TARGET(),
        ;

    }

}
