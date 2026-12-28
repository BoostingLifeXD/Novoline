package cc.novoline.modules.configurations.property.object;

import cc.novoline.modules.configurations.property.AbstractNumberProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class LongProperty extends AbstractNumberProperty<LongProperty, Long> {

    /* constructors */
    public LongProperty(@Nullable Long value) {
        super(value);
    }

    public LongProperty() {
        this(0L);
    }

    public static @NotNull LongProperty of(@Nullable Long value) {
        return new LongProperty(value);
    }

    public static @NotNull LongProperty create() {
        return new LongProperty();
    }

    /* methods */
    @Override
    public LongProperty minimum(@Nullable Long minimum) {
        if (minimum != null && maximum != null && minimum > maximum) {
            throw new IllegalArgumentException("Invalid minimum: " + minimum);
        }
        return super.minimum(minimum);
    }

    @Override
    public LongProperty maximum(@Nullable Long maximum) {
        if (minimum != null && maximum != null && minimum > maximum) {
            throw new IllegalArgumentException("Invalid maximum: " + maximum);
        }
        return super.maximum(maximum);
    }

    @Override
    protected void add(@Nullable Long number) {
        if (number != null) {
            set(Math.addExact(value != null ? value : 0L, number));
        }
    }

    @Override
    protected void subtract(@Nullable Long number) {
        if (number != null) {
            set(Math.subtractExact(value != null ? value : 0L, number));
        }
    }

    @Override
    protected boolean greaterThan(@Nullable Long number) {
        return value != null && number != null && value > number;
    }

    @Override
    protected boolean lessThan(@Nullable Long number) {
        return value != null && number != null && value < number;
    }

    @Override
    protected boolean inLimits(@NotNull Long number) {
        return (minimum == null || number >= minimum) && (maximum == null || number <= maximum);
    }

    @Override
    protected LongProperty self() {
        return this;
    }
}
