package cc.novoline.modules.configurations;

import cc.novoline.modules.ModuleArrayMap;
import cc.novoline.modules.exceptions.OutdatedConfigException;
import cc.novoline.utils.java.Checks;
import com.google.common.reflect.TypeToken;
import ninja.leaping.configurate.ConfigurationNode;
import ninja.leaping.configurate.Types;
import ninja.leaping.configurate.objectmapping.ObjectMappingException;
import ninja.leaping.configurate.objectmapping.Setting;
import ninja.leaping.configurate.objectmapping.serialize.ConfigSerializable;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * @author xDelsy
 */
@ConfigSerializable
public final class ClientConfig {

    /* fields @off */
    @Setting("modules")
    private ModuleArrayMap modules;
    @Setting("config-version")
    private int configVersion;

    /* constructors @on */
    public ClientConfig() {
    }

    private ClientConfig(@Nullable ModuleArrayMap options, int configVersion) {
        this.modules = options;
        this.configVersion = configVersion;
    }

    @NonNull
    public static ClientConfig of(@NonNull String name, @Nullable ModuleArrayMap options, int configVersion) {
        Checks.notNull(options, "modules");
        return new ClientConfig(options, configVersion);
    }

    @NonNull
    public static ClientConfig of(@NonNull ConfigManager configManager, @NonNull String name) {
        Checks.notNull(configManager, "module manager");
        return new ClientConfig(configManager.getModuleManager().getModuleManager(), configManager.getConfigVersion());
    }

    /* methods */
    static ClientConfig read(ConfigurationNode node, int expectedVersion) throws ObjectMappingException {
        // The mapper defaults missing numbers to zero. Startup deletes outdated configs.
        final Integer version = Types.asInt(node.getNode("config-version").getValue());
        final ConfigurationNode modules = node.getNode("modules");
        if (version == null || !modules.hasMapChildren()) {
            throw new ObjectMappingException("Expected a config version and a modules map");
        }
        if (version != expectedVersion) {
            throw new OutdatedConfigException();
        }
        for (ConfigurationNode module : modules.getChildrenMap().values()) {
            if (!module.hasMapChildren()) {
                throw new ObjectMappingException("Expected settings for module " + module.getKey());
            }
        }

        final ClientConfig config = node.getValue(TypeToken.of(ClientConfig.class));
        if (config == null || config.modules == null || config.modules.isEmpty()) {
            throw new ObjectMappingException("Config contains no loadable modules");
        }
        return config;
    }

    //region Lombok
    public ModuleArrayMap getModules() {
        return this.modules;
    }

    public int getConfigVersion() {
        return this.configVersion;
    }

    @Override
    @NonNull
    public String toString() {
        return "ClientConfig{options=" + this.modules + ", configVersion=" + this.configVersion + '}';
    }
    //endregion

}
