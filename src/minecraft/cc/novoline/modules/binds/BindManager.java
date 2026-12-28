package cc.novoline.modules.binds;

import cc.novoline.Novoline;
import static cc.novoline.Novoline.getLogger;
import cc.novoline.modules.ModuleArrayMap;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.holder.ModuleHolder;
import cc.novoline.modules.serializers.KeybindSerializer;
import cc.novoline.utils.java.Checks;
import cc.novoline.utils.notifications.NotificationType;
import com.google.common.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import ninja.leaping.configurate.ConfigurationNode;
import ninja.leaping.configurate.ConfigurationOptions;
import ninja.leaping.configurate.hocon.HoconConfigurationLoader;
import ninja.leaping.configurate.objectmapping.ObjectMappingException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @author xDelsy
 */
public final class BindManager {

	/* fields */
	private final ModuleManager moduleManager;

	private Path bindsFile;

	/* constructors */
	public BindManager(@NotNull ModuleManager moduleManager) {
		Checks.notNull(moduleManager, "module manager");
		this.moduleManager = moduleManager;
	}

	/* methods */
	public void load() {
		ModuleArrayMap modules = moduleManager.getModuleManager();
		Map<@Nullable String, @Nullable ModuleKeybind> binds = readBindsFromFile();

		for(Map.Entry<String, ModuleHolder<?>> holderEntry : modules.entrySet()) {
			ModuleKeybind keybind = findKeybind(binds, holderEntry.getKey());
			if(keybind != null) holderEntry.getValue().getModule().setKeyBind(keybind);
		}
	}

	private @Nullable ModuleKeybind findKeybind(Map<@Nullable String, @Nullable ModuleKeybind> binds, @Nullable String moduleName) {
		if(binds == null || moduleName == null) return null;

		ModuleKeybind exactKeybind = binds.get(moduleName);
		if(exactKeybind != null) return exactKeybind;

		String selectedName = null;
		ModuleKeybind selectedKeybind = null;
		for(Map.Entry<String, ModuleKeybind> bindEntry : binds.entrySet()) {
			String bindName = bindEntry.getKey();
			ModuleKeybind keybind = bindEntry.getValue();
			if(bindName == null || keybind == null || !bindName.equalsIgnoreCase(moduleName)) continue;

			// Choose a stable alias when duplicate names differ only by case.
			if(selectedName == null || bindName.compareTo(selectedName) < 0) {
				selectedName = bindName;
				selectedKeybind = keybind;
			}
		}

		return selectedKeybind;
	}

	public boolean save() {
		boolean logged = false;

		try {
			Path path = getBindsFileAndCreateIfNotExists();
			if(path == null) return false;

			ModuleArrayMap moduleManager = this.moduleManager.getModuleManager();
			Map<String, ModuleKeybind> modules = new LinkedHashMap<>();
			for(Map.Entry<String, ModuleHolder<?>> entry : moduleManager.entrySet()) {
				modules.put(entry.getKey(), entry.getValue().getModule().getKeybind().get());
			}

			ConfigurationOptions options = defaultOptions();
			HoconConfigurationLoader loader = HoconConfigurationLoader.builder().setDefaultOptions(options).setPath(path).build();
			ConfigurationNode node;

			try {
				node = loader.load(options);
			} catch(IOException e) {
				getLogger().warn("An I/O error occurred while reading binds file!", e);
				logged = true;
				throw e;
			}

			try {
				node.setValue(new TypeToken<Map<String, ModuleKeybind>>() {}, modules);
			} catch(ObjectMappingException e) {
				getLogger().warn("An I/O error occurred while serializing binds!", e);
				logged = true;
				throw e;
			}

			try {
				loader.save(node);
			} catch(IOException e) {
				getLogger().warn("An I/O error occurred while creating binds file!", e);
				logged = true;
				throw e;
			}

			return true;
		} catch(Throwable t) {
			Novoline.getInstance().getNotificationManager().pop("Cannot save binds!", 5_000, NotificationType.ERROR);

			if(!logged) {
				getLogger().warn("An unexpected error occurred while deleting config file!", t);
			}

			return false;
		}
	}

	private @NotNull Map<@Nullable String, @Nullable ModuleKeybind> readBindsFromFile() {
		Path path = getBindsFile();

		if(Files.notExists(path)) {
			getLogger().error("Binds file doesn't exist");
			return Collections.emptyMap();
		}

		ConfigurationOptions options = defaultOptions();
		HoconConfigurationLoader loader = HoconConfigurationLoader.builder().setDefaultOptions(options).setPath(path).build();
		ConfigurationNode node;

		try {
			node = loader.load(options);
		} catch(IOException e) {
			getLogger().error("An I/O error occurred while reading binds", e);
			return Collections.emptyMap();
		}

		Map<String, ModuleKeybind> bindMap = Collections.emptyMap();

		try {
			bindMap = node.getValue(new TypeToken<Map<String, ModuleKeybind>>() {});

			if(bindMap == null) {
				return Collections.emptyMap();
			}

			return bindMap;
		} catch(ObjectMappingException e) {
			getLogger().error("An I/O error occurred while deserializing binds", e);
			return bindMap;
		}
	}

	private @Nullable Path getBindsFileAndCreateIfNotExists() {
		Path path = getBindsFile();

		if(Files.notExists(path)) {
			try {
				Files.createFile(path);
			} catch(IOException e) {
				getLogger().warn("An I/O error occurred while creating binds file!", e);
				return null;
			}
		}

		return path;
	}

	public @NotNull Path getBindsFile() {
		if(bindsFile == null) return this.bindsFile = moduleManager.getNovoline().getDataFolder().resolve("binds.novo");
		return bindsFile;
	}

	//region Hocon-loader options
	private static ConfigurationOptions DEFAULT_OPTIONS;

	private @NotNull ConfigurationOptions defaultOptions() {
		if(DEFAULT_OPTIONS == null) {
			ConfigurationOptions defaults = ConfigurationOptions.defaults();
			defaults.getSerializers().registerType(TypeToken.of(ModuleKeybind.class), new KeybindSerializer());

			return DEFAULT_OPTIONS = defaults;
		} else {
			return DEFAULT_OPTIONS;
		}
	}
	//endregion

}
