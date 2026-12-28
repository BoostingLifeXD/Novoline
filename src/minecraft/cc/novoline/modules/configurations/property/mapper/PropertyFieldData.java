package cc.novoline.modules.configurations.property.mapper;

import cc.novoline.modules.configurations.property.Property;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.DoubleProperty;
import cc.novoline.modules.configurations.property.object.FloatProperty;
import cc.novoline.modules.configurations.property.object.IntProperty;
import cc.novoline.modules.configurations.property.object.ListProperty;
import cc.novoline.modules.configurations.property.object.LongProperty;
import cc.novoline.modules.configurations.property.object.StringProperty;
import ninja.leaping.configurate.ConfigurationNode;
import ninja.leaping.configurate.ValueType;
import ninja.leaping.configurate.objectmapping.ObjectMapper;
import ninja.leaping.configurate.objectmapping.ObjectMappingException;
import ninja.leaping.configurate.objectmapping.serialize.TypeSerializer;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;

/**
 * @author xDelsy
 */
public final class PropertyFieldData extends ObjectMapper.SampleFieldData {

    public PropertyFieldData(Field field, String comment) {
        super(field, comment);
        field.setAccessible(true);
    }

    @Override
    protected void deserializeAndSet(Object container, ConfigurationNode node,
                                     TypeSerializer<?> serial) throws ObjectMappingException {
        try {
            if (node.getValueType() == ValueType.LIST) {
                final Property<?> property = (Property<?>) this.field.get(container);
                if (property == null) {
                    throw new ObjectMappingException("Uninitialized property field " + this.field.getName());
                }
                final List<?> values = (List<?>) node.getValue();
                updatePropertyValue(property, values == null ? Collections.emptyList() : values);
                return;
            }

            final Property<?> saved = node.isVirtual() ? null : (Property<?>) serial.deserialize(this.fieldType, node);
            final Property<?> property = (Property<?>) this.field.get(container);
            if (saved == null) {
                if (property != null) serializeTo(container, node);
            } else if (property == null) {
                throw new ObjectMappingException("Uninitialized property field " + this.field.getName());
            } else {
                updatePropertyValue(property, saved.get());
            }
        } catch (IllegalAccessException | RuntimeException e) {
            throw new ObjectMappingException("Unable to deserialize field " + this.field.getName(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private void updatePropertyValue(@NonNull Property<?> property, @Nullable Object value) throws ObjectMappingException {
        // Convert legacy values before calling the setter so a failure inside it is never retried.
        if (property instanceof IntProperty && value instanceof Number) {
            value = ((Number) value).intValue();
        } else if (property instanceof DoubleProperty && value instanceof Number) {
            value = ((Number) value).doubleValue();
        } else if (property instanceof FloatProperty && value instanceof Number) {
            value = ((Number) value).floatValue();
        } else if (property instanceof LongProperty && value instanceof Number) {
            value = ((Number) value).longValue();
        } else if (property instanceof StringProperty && value != null) {
            value = value.toString();
        } else if (property instanceof ListProperty<?> && value != null && !(value instanceof List<?>)) {
            value = Collections.singletonList(value);
        } else if (property instanceof BooleanProperty && value instanceof List<?>) {
            throw new ObjectMappingException("Cannot load a list into boolean field " + this.field.getName());
        }

        ((Property<Object>) property).setFromConfig(value);
    }

}
