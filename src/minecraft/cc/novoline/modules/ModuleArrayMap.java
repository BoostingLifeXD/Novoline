package cc.novoline.modules;

import cc.novoline.modules.configurations.holder.ModuleHolder;
import cc.novoline.modules.exceptions.UnregisteredModuleException;
import cc.novoline.utils.java.Checks;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
        Checks.notNull(m, "map");

        for (Map.Entry<@NotNull String, @NotNull ModuleHolder<?>> entry : m.object2ObjectEntrySet()) {
            put(entry.getKey(), entry.getValue());
        }
    }

    public ModuleArrayMap(int capacity) {
        super(capacity);
    }

    /* methods */
    private static @NotNull String normalizeKey(@NotNull String key) {
        return key.toLowerCase(Locale.ROOT);
    }

    private static @Nullable String normalizeLookupKey(@Nullable Object key) {
        if (!(key instanceof String) || StringUtils.isBlank((String) key)) {
            return null;
        }

        return normalizeKey((String) key);
    }

    void checkKeyAvailable(@NotNull String name) {
        Checks.notBlank(name, "module name");
        if (containsKey(name)) {
            throw new IllegalStateException("Module key already registered: " + name);
        }
    }

    @Override
    public synchronized @Nullable ModuleHolder<?> put(@NotNull String key, @NotNull ModuleHolder<?> value) {
        Checks.notBlank(key, "module name");
        Checks.notNull(value, "module holder");
        return super.put(normalizeKey(key), value);
    }

    @Override
    public synchronized void putAll(@NotNull Map<? extends String, ? extends ModuleHolder<?>> map) {
        Checks.notNull(map, "map");

        for (Map.Entry<? extends String, ? extends ModuleHolder<?>> entry : map.entrySet()) {
            put(entry.getKey(), entry.getValue());
        }
    }

    @Override
    public synchronized @Nullable ModuleHolder<?> get(@Nullable Object key) {
        String normalizedKey = normalizeLookupKey(key);
        return normalizedKey == null ? null : super.get(normalizedKey);
    }

    @Override
    public synchronized boolean containsKey(@Nullable Object key) {
        String normalizedKey = normalizeLookupKey(key);
        return normalizedKey != null && super.containsKey(normalizedKey);
    }

    @Override
    public synchronized @Nullable ModuleHolder<?> remove(@Nullable Object key) {
        String normalizedKey = normalizeLookupKey(key);
        return normalizedKey == null ? null : super.remove(normalizedKey);
    }

    @Override
    public synchronized void clear() {
        super.clear();
    }

    @Override
    public synchronized int size() {
        return super.size();
    }

    @Override
    public synchronized boolean isEmpty() {
        return super.isEmpty();
    }

    @Override
    public synchronized boolean containsValue(@Nullable Object value) {
        return super.containsValue(value);
    }

    /**
     * Return snapshots so callers can iterate without racing a registration or clear operation.
     */
    @Override
    public synchronized @NotNull ObjectSet<String> keySet() {
        ObjectArraySet<String> keys = new ObjectArraySet<>(super.size());

        for (String key : super.keySet()) {
            keys.add(key);
        }

        return keys;
    }

    @Override
    public synchronized @NotNull ObjectCollection<ModuleHolder<?>> values() {
        ObjectArrayList<ModuleHolder<?>> values = new ObjectArrayList<>(super.size());

        for (ModuleHolder<?> holder : super.values()) {
            values.add(holder);
        }

        return values;
    }

    @Override
    public synchronized @NotNull Object2ObjectMap.FastEntrySet<String, ModuleHolder<?>> object2ObjectEntrySet() {
        Object2ObjectArrayMap<String, ModuleHolder<?>> snapshot = new Object2ObjectArrayMap<>(super.size());

        for (Object2ObjectMap.Entry<String, ModuleHolder<?>> entry : super.object2ObjectEntrySet()) {
            snapshot.put(entry.getKey(), entry.getValue());
        }

        return snapshot.object2ObjectEntrySet();
    }

    @SuppressWarnings("unchecked")
    <Module extends AbstractModule> @Nullable Module findByClass(@NotNull Class<? extends Module> moduleClass) {
        Checks.notNull(moduleClass, "module class");

        synchronized (this) {
            for (ModuleHolder<?> holder : super.values()) {
                AbstractModule module = holder.getModule();
                if (module != null && module.getClass() == moduleClass) {
                    return (Module) module;
                }
            }
        }

        return null;
    }

    @SuppressWarnings("unchecked")
    public <Module extends AbstractModule> @NotNull Module getByClass(@NotNull Class<? extends Module> moduleClass) {
        Checks.notNull(moduleClass, "module class");

        synchronized (this) {
            for (ModuleHolder<?> holder : super.values()) {
                AbstractModule module = holder.getModule();

                if (module != null && module.getClass() == moduleClass) {
                    return (Module) module;
                }
            }
        }

        throw new UnregisteredModuleException("Module " + moduleClass.getCanonicalName() + " is not registered!");
    }

    public @NotNull List<AbstractModule> getByCategory(EnumModuleType enumModuleType) {
        Checks.notNull(enumModuleType, "module type");
        ObjectArrayList<AbstractModule> modules = new ObjectArrayList<>();

        synchronized (this) {
            for (ModuleHolder<?> holder : super.values()) {
                AbstractModule module = holder.getModule();

                if (module != null && module.getType() == enumModuleType) {
                    modules.add(module);
                }
            }
        }

        return modules;
    }

    @SuppressWarnings("unchecked")
    @NotNull
    public <Module extends AbstractModule> ModuleHolder<Module> getHolderByClass(@NotNull Class<? extends Module> moduleClass) {
        Checks.notNull(moduleClass, "module class");

        synchronized (this) {
            for (ModuleHolder<?> holder : super.values()) {
                AbstractModule module = holder.getModule();

                if (module != null && module.getClass() == moduleClass) {
                    //noinspection CastToConcreteClass
                    return (ModuleHolder<Module>) holder;
                }
            }
        }

        throw new UnregisteredModuleException("Module " + moduleClass.getCanonicalName() + " is not registered!");
    }

    @SuppressWarnings("unchecked")
    public <Module extends AbstractModule> @Nullable Module getByName(@Nullable String name, boolean ignoreCase) {
        if (StringUtils.isBlank(name)) {
            return null;
        }

        synchronized (this) {
            for (Object2ObjectMap.Entry<String, ModuleHolder<?>> entry : super.object2ObjectEntrySet()) {
                ModuleHolder<?> holder = entry.getValue();
                AbstractModule module = holder.getModule();

                if (module == null) {
                    continue;
                }

                String moduleName = module.getName();
                String key = entry.getKey();
                boolean matches = ignoreCase
                        ? key.equalsIgnoreCase(name) || moduleName.equalsIgnoreCase(name)
                        : key.equals(name) || moduleName.equals(name);

                if (matches) {
                    return (Module) module;
                }
            }
        }

        return null;
    }

    public <Module extends AbstractModule> @Nullable Module getByNameIgnoreCase(@Nullable String name) {
        return getByName(name, true);
    }
}
