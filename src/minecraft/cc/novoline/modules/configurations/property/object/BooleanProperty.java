package cc.novoline.modules.configurations.property.object;

import cc.novoline.modules.configurations.property.AbstractProperty;
import cc.novoline.utils.java.Lazy;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @author xDelsy
 */
public class BooleanProperty extends AbstractProperty<Boolean> {

    /* fields */
    private static final Lazy<BooleanProperty> TRUE = Lazy.createThreadSafe(() -> new ImmutableBooleanProperty(true));
    private static final Lazy<BooleanProperty> FALSE = Lazy.createThreadSafe(() -> new ImmutableBooleanProperty(false));

    /* constructors */
    public BooleanProperty(@Nullable Boolean value) {
        super(value != null ? value : false);
    }

    public BooleanProperty() {
        this(false);
    }

    public static @NotNull BooleanProperty of(@Nullable Boolean value) {
        return new BooleanProperty(value);
    }

    public static @NotNull BooleanProperty create() {
        return new BooleanProperty();
    }

    /* methods */
    public static BooleanProperty alwaysTrue() {
        return TRUE.get();
    }

    public static BooleanProperty alwaysFalse() {
        return FALSE.get();
    }

    public void setTrue() {
        set(true);
    }

    public void setFalse() {
        set(false);
    }

    public void invert() {
        set(!Boolean.TRUE.equals(value));
    }

    /**
     * Configs written while this field was a number (or a mode string) still hold
     * an Integer / String here. Normalise it so the value stays a Boolean and the
     * later unboxing never throws.
     */
    @Override
    protected Object coerce(@Nullable Object value) {
        if (value instanceof Boolean) {
            return value;
        } else if (value instanceof Number) {
            return ((Number) value).doubleValue() != 0.0;
        } else if (value != null) {
            return Boolean.parseBoolean(value.toString());
        }
        return false;
    }

    /* inner classes */
    private static final class ImmutableBooleanProperty extends BooleanProperty {

        private ImmutableBooleanProperty(@Nullable Boolean value) {
            super(value);
        }

        @Override
        public void set(@Nullable Boolean value) {
            // AbstractProperty calls set during construction. Booleans are non-null after that.
            if (this.value != null) {
                throw new UnsupportedOperationException("Tried to change immutable property");
            }
            super.set(value);
        }
    }
}
