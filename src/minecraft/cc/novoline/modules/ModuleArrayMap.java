package cc.novoline.modules;

import cc.novoline.modules.configurations.holder.ModuleHolder;
import cc.novoline.modules.exceptions.UnregisteredModuleException;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @author xDelsy
 */
public final class ModuleArrayMap extends Object2ObjectArrayMap<@NotNull String, @NotNull ModuleHolder<?>> {

    /* fields */
    public ModuleArrayMap() {
    }

    /* constructors */
    public ModuleArrayMap(Object2ObjectMap<@NotNull String, @NotNull ModuleHolder<?>> m) {
        super(m);
    }

    public ModuleArrayMap(int capacity) {
        super(capacity);
    }

    /* methods */
    void checkKeyAvailable(@NotNull String name) {
        // BindManager resolves registration keys case-insensitively.
        for (String key : keySet()) {
            if (name.equalsIgnoreCase(key)) {
                throw new IllegalStateException("Module key already registered: " + name);
            }
        }
    }

    <Module extends AbstractModule> @Nullable Module findByClass(@NotNull Class<? extends Module> moduleClass) {
        for (ModuleHolder<?> holder : values()) {
            final AbstractModule module = holder.getModule();
            if (module.getClass() == moduleClass) return moduleClass.cast(module);
        }
        return null;
    }

    public <Module extends AbstractModule> @NotNull Module getByClass(@NotNull Class<? extends Module> moduleClass) {
        final Module module = findByClass(moduleClass);
        if (module == null) {
            throw new UnregisteredModuleException("Module " + moduleClass.getCanonicalName() + " is not registered!");
        }
        return module;
    }

    public @NotNull List<AbstractModule> getByCategory(EnumModuleType enumModuleType) {
        return values().stream().map(ModuleHolder::getModule).filter(module -> module.getType() == enumModuleType)
                .collect(Collectors.toCollection(ObjectArrayList::new));
    }

    @SuppressWarnings("unchecked")
    @NotNull
    public <Module extends AbstractModule> ModuleHolder<Module> getHolderByClass(@NotNull Class<? extends Module> moduleClass) {
        return (ModuleHolder<Module>) values().stream()
                .filter(holder -> holder.getModule().getClass() == moduleClass)
                .findFirst()
                .orElseThrow(() -> new UnregisteredModuleException("Module " + moduleClass.getCanonicalName() + " is not registered!"));
    }

    @SuppressWarnings("unchecked")
    public <Module extends AbstractModule> @Nullable Module getByName(@Nullable String name, boolean ignoreCase) {
        if (StringUtils.isBlank(name)) return null;
        return (Module) values().stream().map(ModuleHolder::getModule)
                .filter(module -> ignoreCase ? name.equalsIgnoreCase(module.getName()) : name.equals(module.getName()))
                .findFirst().orElse(null);
    }

    public <Module extends AbstractModule> @Nullable Module getByNameIgnoreCase(@Nullable String name) {
        return getByName(name, true);
    }
}
