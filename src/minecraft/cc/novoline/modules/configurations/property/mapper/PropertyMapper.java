package cc.novoline.modules.configurations.property.mapper;

import cc.novoline.modules.configurations.annotation.Property;
import ninja.leaping.configurate.objectmapping.ObjectMapper;
import ninja.leaping.configurate.objectmapping.ObjectMappingException;
import ninja.leaping.configurate.objectmapping.Setting;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;

/**
 * @author xDelsy
 */
public final class PropertyMapper<T> extends ObjectMapper<T> {

    protected PropertyMapper(Class<T> clazz) throws ObjectMappingException {
        super(clazz);
    }

    @Override
    protected void collectFields(Map<String, FieldData> cachedFields,
                                 @NonNull Class<? super T> clazz) throws ObjectMappingException {
        for (final Field field : clazz.getDeclaredFields()) {
            final int modifiers = field.getModifiers();
            if (Modifier.isStatic(modifiers) || Modifier.isTransient(modifiers) || field.isSynthetic()) continue;

            final Property property = field.getAnnotation(Property.class);
            final Setting setting = field.getAnnotation(Setting.class);
            final boolean isProperty = property != null
                    && cc.novoline.modules.configurations.property.Property.class.isAssignableFrom(field.getType());
            if (!isProperty && setting == null) continue;

            final String path = isProperty ? mapPropertyPath(field, property) : setting.value();
            if (path.isEmpty()) {
                throw new ObjectMappingException("Empty path for field " + field.getName());
            }

            // ObjectMapper visits subclasses first, so a child can override an inherited path.
            if (!cachedFields.containsKey(path)) {
                field.setAccessible(true);
                cachedFields.put(path, isProperty ? new PropertyFieldData(field, null)
                        : new SampleFieldData(field, setting.comment()));
            }
        }
    }

    @NonNull
    public static String mapPropertyPath(@NonNull Field field, @NonNull Property annotation) {
        final String value = annotation.value();
        return value.isEmpty() ? field.getName() : value;
    }

}
