package cc.novoline.modules.configurations.property.object;

import cc.novoline.modules.configurations.property.AbstractProperty;
import cc.novoline.modules.configurations.property.exception.UnacceptableValueException;
import cc.novoline.utils.java.Checks;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class StringProperty extends AbstractProperty<String> {

    /* fields */
    private List<String> acceptableValues;

    /* constructors */
    public StringProperty(@Nullable String value) {
        super(value);
    }

    public StringProperty() {
        this("");
    }

    public static @NotNull StringProperty of(@Nullable String value) {
        return new StringProperty(value);
    }

    public static @NotNull StringProperty create() {
        return new StringProperty();
    }

    /* methods */
    @Override
    public void set(@Nullable String value) {
        validate(value, getAcceptableValues());
        super.set(value);
    }

    private void validate(@Nullable String value, @NotNull List<String> options) {
        if (value != null && !options.isEmpty() && !options.contains(value)) {
            throw new UnacceptableValueException("Unacceptable value: " + value, this);
        }
    }

    public boolean equals(@Nullable String s) {
        if(s == null) return value == null;
        return s.equals(value);
    }

    public boolean equalsIgnoreCase(@Nullable String s) {
        if(s == null) return value == null;
        return s.equalsIgnoreCase(value);
    }

    public StringProperty append(@Nullable Object o) {
        if (o != null) {
            set((value != null ? value : "") + o);
        }
        return this;
    }

    public StringProperty acceptableValues(@NotNull Collection<String> values) {
        Checks.noneNull(values, "Acceptable values");
        List<String> options = new ObjectArrayList<>(values);
        validate(value, options);
        this.acceptableValues = Collections.unmodifiableList(options);
        return this;
    }

    public final StringProperty acceptableValues(@NotNull String... values) {
        Checks.notNull(values, "Acceptable values");
        return acceptableValues(Arrays.asList(values));
    }

    //region Lombok
    public @NotNull List<String> getAcceptableValues() {
        return acceptableValues != null ? acceptableValues : Collections.emptyList();
    }
    //endregion
}
