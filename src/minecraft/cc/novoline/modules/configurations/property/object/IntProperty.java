package cc.novoline.modules.configurations.property.object;

import cc.novoline.modules.configurations.property.AbstractNumberProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class IntProperty extends AbstractNumberProperty<IntProperty, Integer> {

    /* constructors */
    public IntProperty(@Nullable Integer value) {
        super(value);
    }

    public IntProperty() {
        this(0);
    }

    public static @NotNull IntProperty of(@Nullable Integer value) {
        return new IntProperty(value);
    }

    public static @NotNull IntProperty create() {
        return new IntProperty();
    }

    /* methods */
    @Override
    public IntProperty minimum(@Nullable Integer minimum) {
        if (minimum != null && maximum != null && minimum > maximum) {
            throw new IllegalArgumentException("Invalid minimum: " + minimum);
        }
        return super.minimum(minimum);
    }

    @Override
    public IntProperty maximum(@Nullable Integer maximum) {
        if (minimum != null && maximum != null && minimum > maximum) {
            throw new IllegalArgumentException("Invalid maximum: " + maximum);
        }
        return super.maximum(maximum);
    }

    @Override
    protected boolean inLimits(@NotNull Integer number) {
        return (minimum == null || number >= minimum) && (maximum == null || number <= maximum);
    }

    @Override
    public void add(@Nullable Integer number) {
        if (number != null) {
            set(Math.addExact(value != null ? value : 0, number));
        }
    }

    @Override
    public void subtract(@Nullable Integer number) {
        if (number != null) {
            set(Math.subtractExact(value != null ? value : 0, number));
        }
    }

    @Override
    public boolean greaterThan(@Nullable Integer number) {
        return value != null && number != null && value > number;
    }

    @Override
    public boolean lessThan(@Nullable Integer number) {
        return value != null && number != null && value < number;
    }

    @Override
    protected IntProperty self() {
        return this;
    }

}
