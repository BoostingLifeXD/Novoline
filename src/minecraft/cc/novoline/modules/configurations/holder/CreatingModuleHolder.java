package cc.novoline.modules.configurations.holder;

import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.ModuleManager.ModuleCreator;
import cc.novoline.modules.configurations.property.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.utils.java.Checks;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.Map;

import static cc.novoline.modules.configurations.property.mapper.PropertyMapper.mapPropertyPath;

/**
 * @author xDelsy
 */
public final class CreatingModuleHolder<Module extends AbstractModule> extends ModuleHolder<Module> {

    /* fields */
    @NonNull
    private final ModuleManager moduleManager;
    @NonNull
    private final ModuleCreator<Module> creator;

    @NonNull
    private final Map<@NonNull String, @NonNull PropertyFieldData> fields;

    /* constructors */
    private CreatingModuleHolder(@NonNull ModuleManager moduleManager, @NonNull String name,
                                 @NonNull ModuleCreator<Module> creator) {
        super(name, creator.create(moduleManager));
        this.moduleManager = moduleManager;
        this.creator = creator;
        this.fields = Collections.unmodifiableMap(collectFields(module.getClass()));
    }

    @NonNull
    public static <Module extends AbstractModule> CreatingModuleHolder<Module> of(@NonNull ModuleManager moduleManager,
                                                                                  @NonNull String name,
                                                                                  @NonNull ModuleCreator<Module> creator) {
        Checks.notNull(moduleManager, "module manager");
        Checks.notBlank(name, "name");
        Checks.notNull(creator, "module creator");

        return new CreatingModuleHolder<>(moduleManager, name, creator);
    }

    /* methods */
    @NonNull
    private Map<@NonNull String, @NonNull PropertyFieldData> collectFields(Class<?> type) {
        final Map<String, PropertyFieldData> fields = type == AbstractModule.class
                ? new Object2ObjectArrayMap<>() : collectFields(type.getSuperclass());

        for (final Field field : type.getDeclaredFields()) {
            final int modifiers = field.getModifiers();
            if (Modifier.isStatic(modifiers) || Modifier.isTransient(modifiers) || field.isSynthetic()
                    || !Property.class.isAssignableFrom(field.getType())) continue;

            final cc.novoline.modules.configurations.annotation.Property annotation = field
                    .getAnnotation(cc.novoline.modules.configurations.annotation.Property.class);
            if (annotation == null) continue;

            final String path = mapPropertyPath(field, annotation);
            // As in PropertyMapper, the first field in the most specific class wins.
            final PropertyFieldData previous = fields.get(path);
            if (previous != null && previous.field.getDeclaringClass() == type) continue;

            field.setAccessible(true);
            fields.put(path, type == AbstractModule.class && path.equalsIgnoreCase("enabled")
                    ? new EnabledPropertyFieldData(path, field) : new PropertyFieldData(path, field));
        }

        return fields;
    }

    @NonNull
    public Module createNew() {
        final Module created = this.creator.create(this.moduleManager);
        Checks.notNull(created, "module");
        Checks.check(created.getClass() == module.getClass(), "module creator returned a different class for %s", name);
        return created;
    }

    @NonNull
    public Map<@NonNull String, @NonNull PropertyFieldData> getFields() {
        return this.fields;
    }

    public static class PropertyFieldData {

        @NonNull
        protected final String name;
        @NonNull
        protected final Field field;

        /* constructors */
        private PropertyFieldData(@NonNull String name, @NonNull Field field) {
            this.name = name;
            this.field = field;
        }

        /* methods */
        @SuppressWarnings({"unchecked", "rawtypes"})
        public void copyValue(@NonNull AbstractModule src, @NonNull AbstractModule dest,
                              boolean disable) throws IllegalAccessException {
            Checks.check(dest.getClass().isAssignableFrom(src.getClass()),
                    "cannot copy value of property from different modules");

            final Property srcProperty = (Property) this.field.get(src);
            final Property destProperty = (Property) this.field.get(dest);

            destProperty.setFromConfig(srcProperty.get());
        }

    }

    public static class EnabledPropertyFieldData extends PropertyFieldData {

        private EnabledPropertyFieldData(@NonNull String name, @NonNull Field field) {
            super(name, field);
        }

        @Override
        public void copyValue(@NonNull AbstractModule src, @NonNull AbstractModule dest,
                              boolean disable) throws IllegalAccessException {
            Checks.check(dest.getClass().isAssignableFrom(src.getClass()),
                    "cannot copy value of property from different modules");

            final BooleanProperty srcProperty = (BooleanProperty) this.field.get(src);
            final BooleanProperty destProperty = (BooleanProperty) this.field.get(dest);

            dest.setEnabled(srcProperty.get());
        }

    }

}
