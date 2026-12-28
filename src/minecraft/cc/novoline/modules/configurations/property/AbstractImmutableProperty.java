package cc.novoline.modules.configurations.property;

import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * @author xDelsy
 */
public abstract class AbstractImmutableProperty<T> extends AbstractProperty<T> implements ImmutableProperty<T> {

    protected AbstractImmutableProperty(@Nullable T value) {
        super(value);
    }

    protected AbstractImmutableProperty() {
        super();
    }

    @Override
    public final void set(@Nullable T value) {
        if (!isInitializing()) {
            throw new UnsupportedOperationException("Tried to change immutable property");
        }
        super.set(value);
    }

}
