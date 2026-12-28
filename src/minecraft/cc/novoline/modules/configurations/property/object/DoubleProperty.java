package cc.novoline.modules.configurations.property.object;

import cc.novoline.modules.configurations.property.AbstractNumberProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @author xDelsy
 */
public final class DoubleProperty extends AbstractNumberProperty<DoubleProperty, Double> {

    /* constructors */
    public DoubleProperty(@Nullable Double value) {
        super(value);
    }

    public DoubleProperty() {
        super(0.0D);
    }

    public static @NotNull DoubleProperty of(@Nullable Double value) {
        return new DoubleProperty(value);
    }

    public static @NotNull DoubleProperty create() {
        return new DoubleProperty();
    }

    /* methods */
    @Override
    public DoubleProperty minimum(@Nullable Double minimum) {
        if (minimum != null && (!Double.isFinite(minimum) || maximum != null && minimum > maximum)) {
            throw new IllegalArgumentException("Invalid minimum: " + minimum);
        }
        return super.minimum(minimum);
    }

    @Override
    public DoubleProperty maximum(@Nullable Double maximum) {
        if (maximum != null && (!Double.isFinite(maximum) || minimum != null && minimum > maximum)) {
            throw new IllegalArgumentException("Invalid maximum: " + maximum);
        }
        return super.maximum(maximum);
    }

    @Override
    protected void add(@Nullable Double number) {
        if (number != null) {
            set((value != null ? value : 0.0D) + number);
        }
    }

    @Override
    protected void subtract(@Nullable Double number) {
        if (number != null) {
            set((value != null ? value : 0.0D) - number);
        }
    }

    @Override
    protected boolean greaterThan(@Nullable Double number) {
        return value != null && number != null && value > number;
    }

    @Override
    protected boolean lessThan(@Nullable Double number) {
        return value != null && number != null && value < number;
    }

    @Override
    protected boolean inLimits(@NotNull Double number) {
        return Double.isFinite(number) && (minimum == null || number >= minimum)
                && (maximum == null || number <= maximum);
    }

    @Override
    protected DoubleProperty self() {
        return this;
    }

}
