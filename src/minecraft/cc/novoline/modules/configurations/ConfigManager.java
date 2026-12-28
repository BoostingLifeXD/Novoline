package cc.novoline.modules.configurations;

import cc.novoline.modules.ModuleArrayMap;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.annotation.DelsyConfig;
import cc.novoline.modules.configurations.holder.CreatingModuleHolder;
import cc.novoline.modules.configurations.holder.ModuleHolder;
import cc.novoline.modules.configurations.property.Property;
import cc.novoline.modules.configurations.property.mapper.PropertyMapperFactory;
import cc.novoline.modules.exceptions.ReadConfigException;
import cc.novoline.modules.serializers.ConfigSerializer;
import cc.novoline.modules.serializers.ModuleMapSerializer;
import cc.novoline.modules.serializers.PropertySerializer;
import cc.novoline.utils.java.Checks;
import com.google.common.reflect.TypeToken;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import ninja.leaping.configurate.ConfigurationNode;
import ninja.leaping.configurate.ConfigurationOptions;
import ninja.leaping.configurate.hocon.HoconConfigurationLoader;
import ninja.leaping.configurate.objectmapping.ObjectMappingException;
import ninja.leaping.configurate.objectmapping.serialize.TypeSerializerCollection;
import ninja.leaping.configurate.objectmapping.serialize.TypeSerializers;
import org.jetbrains.annotations.NotNull;

import java.io.BufferedWriter;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static cc.novoline.Novoline.getLogger;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.COPY_ATTRIBUTES;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;


public final class ConfigManager {

    /* fields */
    private final ModuleManager moduleManager;
    private final int configVersion;

    /* constructors */
    public ConfigManager(@NotNull ModuleManager moduleManager, int configVersion) {
        this.moduleManager = moduleManager;
        this.configVersion = configVersion;
    }

    /* methods */
    public void load(@NotNull String name, boolean disable) throws IOException, ObjectMappingException {
        final Path path = getConfigPath(name);
        load(path, disable);
    }

    public synchronized void load(@NotNull Path path, boolean disable) throws IOException, ObjectMappingException {
        if (Files.notExists(path)) {
            throw new FileNotFoundException(path.toString());
        }

        final HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                .setDefaultOptions(defaultOptions()).setPath(path).build();
        final ClientConfig value = ClientConfig.read(readConfig(loader, path), this.configVersion);
        final ModuleArrayMap destModulesMap = this.moduleManager.getModuleManager();

        if (disable) {
            for (final ModuleHolder<?> moduleHolder : destModulesMap.values()) {
                moduleHolder.getModule().setEnabled(false);
            }
        }

        ObjectMappingException failure = null;
        for (final Map.Entry<String, ModuleHolder<?>> moduleEntry : value.getModules().entrySet()) {
            final String moduleName = moduleEntry.getKey();
            final ModuleHolder<?> srcHolder = moduleEntry.getValue();
            final CreatingModuleHolder<?> destHolder = (CreatingModuleHolder<?>) destModulesMap.get(moduleName);

            if (destHolder == null) continue;

            for (final Map.Entry<String, CreatingModuleHolder.PropertyFieldData> property : destHolder.getFields().entrySet()) {
                try {
                    property.getValue().copyValue(srcHolder.getModule(), destHolder.getModule(), disable);
                } catch (IllegalAccessException | RuntimeException e) {
                    getLogger().warn("An error occurred while updating property: value: " + property.getKey()
                            + ", module: " + destHolder.getName(), e);
                    if (failure == null) {
                        failure = new ObjectMappingException("Could not apply all properties from " + path);
                    }
                    failure.addSuppressed(new ObjectMappingException(moduleName + "." + property.getKey(), e));
                }
            }
        }
        if (failure != null) throw failure;
    }

    private static ConfigurationNode readConfig(HoconConfigurationLoader loader, Path path) throws ReadConfigException {
        try {
            return loader.load();
        } catch (IOException e) {
            throw new ReadConfigException("Cannot read config " + path, e);
        }
    }

    public synchronized String saveToString(@NotNull String name) throws IOException, ObjectMappingException {
        final Path path = getConfigPath(name);
        final StringWriter config = new StringWriter();
        final HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                .setDefaultOptions(defaultOptions()).setPath(path)
                .setSink(() -> new BufferedWriter(config)).build();

        // Configurate supplies an empty node for new files and preserves existing headers.
        final ConfigurationNode node = readConfig(loader, path);
        node.setValue(TypeToken.of(ClientConfig.class), ClientConfig.of(this, name));
        loader.save(node);
        return config.toString();
    }

    public synchronized boolean save(@NotNull String name) throws IOException, ObjectMappingException {
        final Path path = getConfigPath(name);
        getConfigsFolder();
        final String config = saveToString(name);

        // Configurate's atomic writer leaves its temporary file behind if a lock blocks the move.
        final Path temporary = Files.createTempFile(path.getParent(), "config-", ".tmp");
        try {
            if (Files.exists(path)) {
                // Preserve file attributes without creating a read-only temporary file.
                if (!Files.isWritable(path)) throw new AccessDeniedException(path.toString());
                Files.copy(path, temporary, COPY_ATTRIBUTES, REPLACE_EXISTING);
            }
            Files.write(temporary, config.getBytes(UTF_8));
            Files.move(temporary, path, ATOMIC_MOVE, REPLACE_EXISTING);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanup) {
                e.addSuppressed(cleanup);
            }
            throw e;
        }
        return true;
    }

    public synchronized boolean delete(@NotNull String name) throws IOException {
        final Path path = getConfigPath(name);

        if (!Files.deleteIfExists(path)) {
            throw new FileNotFoundException(path.toString());
        }

        return true;
    }

    @NotNull
    public List<@NotNull String> getConfigs() {
        try (Stream<Path> files = Files.walk(getConfigsFolder())) {
            return files.filter(Files::isRegularFile)
                    .map(Path::getFileName)
                    .map(Path::toString)
                    .filter(s -> s.endsWith(EXTENSION))
                    .map(s -> s.substring(0, s.length() - EXTENSION.length()))
                    .collect(Collectors.toCollection(ObjectArrayList::new));
        } catch (IOException | UncheckedIOException e) {
            getLogger().error("An I/O error occurred while getting contents of configs folder", e);
            return Collections.emptyList();
        }
    }

    @NotNull
    public Path getConfigPath(@NotNull String name) {
        Checks.notBlank(name, "name");
        final Path configsFolder = configsFolderPath().toAbsolutePath().normalize();
        final Path configPath = configsFolder.resolve(name + EXTENSION).normalize();

        if (!configPath.startsWith(configsFolder)) {
            throw new IllegalArgumentException("config name must stay within the configs folder");
        }

        return configPath;
    }

    //region Lombok
    @NotNull
    public ModuleManager getModuleManager() {
        return this.moduleManager;
    }

    public int getConfigVersion() {
        return this.configVersion;
    }

    private Path configsFolderPath() {
        return this.moduleManager.getNovoline().getDataFolder().resolve("configs");
    }

    @NotNull
    public synchronized Path getConfigsFolder() throws IOException {
        final Path folder = configsFolderPath();
        try {
            if (Files.isRegularFile(folder)) {
                for (int i = 1; ; i++) {
                    try {
                        Files.move(folder, folder.resolveSibling("configs-" + i));
                        break;
                    } catch (FileAlreadyExistsException occupied) {
                        // Preserve existing backups and try the next suffix.
                    }
                }
            }
            return Files.createDirectories(folder);
        } catch (IOException e) {
            getLogger().error("An I/O error occurred while creating configs folder", e);
            throw e;
        }
    }

    //endregion
    //region Hocon-loader options
    private ConfigurationOptions options;

    private @NotNull ConfigurationOptions defaultOptions() {
        if (this.options == null) {
            ConfigurationOptions options = ConfigurationOptions.defaults()
                    .setObjectMapperFactory(new PropertyMapperFactory());
            TypeSerializerCollection serializers = TypeSerializers.newCollection();
            serializers.registerType(new TypeToken<Property<?>>() {
            }, new PropertySerializer());
            serializers.registerType(TypeToken.of(ModuleArrayMap.class), new ModuleMapSerializer(this.moduleManager));
            serializers.registerPredicate(input -> {
                Class<? super Object> rawType = input.getRawType();
                boolean b;

                do {
                    if (!(b = rawType.isAnnotationPresent(DelsyConfig.class))) {
                        rawType = rawType.getSuperclass();
                    }
                } while (!b && rawType != null && rawType.getSuperclass() != null);

                return b;
            }, new ConfigSerializer(this.moduleManager));
            serializers = TypeSerializers.getDefaultSerializers().and(serializers);
            options = options.setSerializers(serializers);

            this.options = options;
        }
        return this.options;
    }

    private static final String EXTENSION = ".novoline";

    public static String getExtension() {
        return EXTENSION;
    }
    //endregion

}
