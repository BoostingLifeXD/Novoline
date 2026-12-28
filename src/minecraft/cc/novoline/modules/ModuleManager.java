package cc.novoline.modules;

import cc.novoline.Novoline;
import cc.novoline.modules.binds.BindManager;
import cc.novoline.modules.configurations.ConfigManager;
import cc.novoline.modules.configurations.holder.CreatingModuleHolder;
import cc.novoline.utils.java.Checks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ModuleManager {

    /* fields */
    private final Novoline novoline;
    private final ConfigManager configManager;
    // Publish complete maps so readers can iterate in registration order without locking.
    private volatile ModuleArrayMap moduleManager = new ModuleArrayMap();
    private final BindManager bindManager;

    private final List<AbstractModule> abstractModules = new CopyOnWriteArrayList<>();

    /* constructors */
    public ModuleManager(@NotNull Novoline novoline, int configVersion) {
        this.novoline = novoline;
        this.configManager = new ConfigManager(this, configVersion);
        this.bindManager = new BindManager(this, configVersion);
    }

    /* methods */
    public <Module extends AbstractModule> @NotNull Module getModule(@NotNull Class<? extends Module> moduleClass) {
        return moduleManager.getByClass(moduleClass);
    }

    public <Module extends AbstractModule> @Nullable Module getByNameIgnoreCase(@Nullable String name) {
        return moduleManager.getByNameIgnoreCase(name);
    }

    public @NotNull List<AbstractModule> getModuleListByCategory(@NotNull EnumModuleType enumModuleType) {
        return moduleManager.getByCategory(enumModuleType);
    }

    public <Module extends AbstractModule> void register(@NotNull String name, @NotNull ModuleCreator<Module> moduleCreator) {
        Checks.notBlank(name, "name");
        moduleManager.checkKeyAvailable(name);

        final CreatingModuleHolder<Module> holder = CreatingModuleHolder.of(this, name, moduleCreator);
        final Class<? extends AbstractModule> moduleClass = holder.getModule().getClass();

        synchronized (this) {
            // Another registration may have completed while the creator ran.
            moduleManager.checkKeyAvailable(name);
            if (isRegistered(moduleClass)) {
                throw new IllegalStateException("Module class already registered: " + moduleClass.getName());
            }

            final ModuleArrayMap updated = new ModuleArrayMap(moduleManager);
            updated.put(name, holder);
            moduleManager = updated;
        }
    }

    public boolean isRegistered(@Nullable Class<? extends AbstractModule> moduleClass) {
        return moduleClass != null && moduleManager.findByClass(moduleClass) != null;
    }

    /** The map is a snapshot. Its holders still refer to the live modules. */
    public @NotNull ModuleArrayMap getModuleManager() {
        return new ModuleArrayMap(moduleManager);
    }

    //region Lombok
    public @NotNull Novoline getNovoline() { return novoline; }
    public @NotNull ConfigManager getConfigManager() { return configManager; }
    public @NotNull BindManager getBindManager() { return bindManager; }
    public @NotNull List<AbstractModule> getAbstractModules() { return abstractModules; }
    //endregion

    @FunctionalInterface
    public interface ModuleCreator<Module extends AbstractModule> {

        @NotNull Module create(@NotNull ModuleManager moduleManager);
    }
}
