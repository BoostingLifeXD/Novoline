package cc.novoline.modules.configurations.property.object;

import cc.novoline.modules.binds.KeyboardKeybind;
import cc.novoline.modules.binds.MouseKeybind;
import cc.novoline.modules.configurations.property.AbstractImmutableProperty;
import cc.novoline.modules.configurations.property.Property;
import cc.novoline.modules.configurations.property.exception.NumberLimitsException;
import cc.novoline.modules.configurations.property.exception.PropertyException;
import cc.novoline.modules.configurations.property.exception.UnacceptableValueException;
import java.util.Arrays;
import java.util.Collections;
import org.lwjgl.input.Keyboard;

/** Standalone checks for property updates without a running Minecraft client. */
public final class PropertyObjectTest {

    public static void main(String[] args) {
        checkBooleans();
        checkImmutableProperties();
        checkExceptionGuards();
        checkNumbers();
        checkBounds();
        checkColors();
        checkStrings();
        checkBindings();
    }

    private static void checkBooleans() {
        BooleanProperty flag = BooleanProperty.of(null);
        flag.invert();
        if (!flag.get()) throw new AssertionError("Expected null to default to false");
        flag.set(null);
        if (flag.get()) throw new AssertionError("Null update did not reset flag");
        loadSavedValue(flag, 1);
        if (!flag.get()) throw new AssertionError("Numeric flag was not converted");
        loadSavedValue(flag, "false");
        if (flag.get()) throw new AssertionError("String flag was not converted");

        BooleanProperty yes = BooleanProperty.alwaysTrue();
        BooleanProperty no = BooleanProperty.alwaysFalse();
        expect(UnsupportedOperationException.class, yes::invert);
        expect(UnsupportedOperationException.class, no::setTrue);
        expect(UnsupportedOperationException.class, () -> yes.setFromConfig(null));
        if (!yes.get() || no.get()) throw new AssertionError("Modified a constant");
    }

    private static void checkImmutableProperties() {
        ImmutableTestProperty property = new ImmutableTestProperty("fixed");
        if (!"fixed".equals(property.get())) throw new AssertionError("Immutable value was not initialized");
        expect(UnsupportedOperationException.class, () -> property.set("changed"));
        expect(UnsupportedOperationException.class, () -> property.setFromConfig("changed"));

        ImmutableTestProperty empty = new ImmutableTestProperty();
        if (empty.get() != null) throw new AssertionError("Null immutable value was not preserved");
        expect(UnsupportedOperationException.class, () -> empty.set("changed"));
    }

    private static void checkExceptionGuards() {
        expect(NullPointerException.class, () -> new PropertyException((Property<?>) null));
        expect(NullPointerException.class, () -> new PropertyException("message", (Property<?>) null));
        expect(NullPointerException.class,
                () -> new PropertyException("message", new RuntimeException(), (Property<?>) null));
        expect(NullPointerException.class,
                () -> new PropertyException(new RuntimeException(), (Property<?>) null));
    }

    private static void checkNumbers() {
        IntProperty i = IntProperty.of(null).minimum(-2).maximum(2);
        i.add(null);
        expect(NumberLimitsException.class, () -> i.add(3));
        if (i.get() != null || i.greaterThan(1) || i.lessThan(1)) throw new AssertionError("Null integer");
        i.subtract(2);
        i.add(4);
        expect(NumberLimitsException.class, () -> i.add(1));
        if (i.get() != 2 || i.greaterThan(null) || i.lessThan(null)) throw new AssertionError("Integer limits");
        i.maximum(null).minimum(null).set(Integer.MAX_VALUE);
        expect(ArithmeticException.class, () -> i.add(1));
        if (i.get() != Integer.MAX_VALUE) throw new AssertionError("Integer overflow");

        LongProperty l = LongProperty.of(null).minimum(-1L).maximum(1L);
        l.add(1L);
        l.subtract(null);
        expect(NumberLimitsException.class, () -> l.subtract(3L));
        if (l.get() != 1L) throw new AssertionError("Long limits");
        l.minimum(null).maximum(null).set(Long.MIN_VALUE);
        expect(ArithmeticException.class, () -> l.subtract(1L));
        if (l.get() != Long.MIN_VALUE) throw new AssertionError("Long underflow");

        FloatProperty f = FloatProperty.of(null).maximum(1F);
        f.add(1F);
        f.add(null);
        expect(NumberLimitsException.class, () -> f.add(0.5F));
        f.maximum(null);
        expect(NumberLimitsException.class, () -> f.set(Float.NaN));
        if (f.get() != 1F) throw new AssertionError("Float limits");

        DoubleProperty d = DoubleProperty.of(null).minimum(-1D);
        d.subtract(1D);
        d.subtract(null);
        expect(NumberLimitsException.class, () -> d.subtract(0.5D));
        d.minimum(null);
        expect(NumberLimitsException.class, () -> d.set(Double.POSITIVE_INFINITY));
        if (d.get() != -1D) throw new AssertionError("Double limits");
    }

    private static void checkBounds() {
        IntProperty i = IntProperty.of(null).minimum(2);
        expect(IllegalArgumentException.class, () -> i.maximum(1));
        i.maximum(2).set(2);
        i.maximum(null);
        expect(IllegalArgumentException.class, () -> i.minimum(3));
        if (i.getMinimum() != 2 || i.getMaximum() != null) throw new AssertionError("Changed integer limits");

        LongProperty l = LongProperty.of(null).maximum(Long.MAX_VALUE - 1);
        expect(IllegalArgumentException.class, () -> l.minimum(Long.MAX_VALUE));
        if (l.getMinimum() != null) throw new AssertionError("Invalid minimum was stored");

        FloatProperty f = FloatProperty.of(null).minimum(1F);
        expect(IllegalArgumentException.class, () -> f.maximum(Float.NaN));
        expect(IllegalArgumentException.class, () -> f.maximum(0F));
        f.set(1F);

        DoubleProperty d = DoubleProperty.of(1D).maximum(2D);
        expect(IllegalArgumentException.class, () -> d.minimum(Double.NEGATIVE_INFINITY));
        expect(IllegalArgumentException.class, () -> d.maximum(Double.NaN));
        d.set(2D);
        d.maximum(null).set(Double.MAX_VALUE);
        expect(NumberLimitsException.class, () -> d.add(Double.MAX_VALUE));
        if (d.get() != Double.MAX_VALUE) throw new AssertionError("Double overflow");
    }

    private static void checkColors() {
        ColorProperty color = ColorProperty.of(null);
        color.setRGBA(0x123456AB);
        if (color.getARGB() != 0xAB123456) throw new AssertionError("RGBA conversion");
        color.setRGBA(null);
        if (color.get() != null || color.getAlpha() != 0) throw new AssertionError("Null color");
        color.minimum(0).maximum(255);
        color.setRGBA(0x0000FF00);
        expect(NumberLimitsException.class, () -> color.setRGBA(0x00000001));
        expect(NumberLimitsException.class, () -> color.setARGB(-1));
        if (color.get() != 255) throw new AssertionError("Color limits");
    }

    private static void checkStrings() {
        StringProperty text = StringProperty.of(null);
        if (!text.getAcceptableValues().isEmpty()) throw new AssertionError("Unexpected choices");
        text.append(null).append("a").append(null);
        text.acceptableValues("a", "b");
        expect(UnacceptableValueException.class, () -> text.append("x"));
        expect(UnacceptableValueException.class, () -> text.acceptableValues(Collections.singleton("b")));
        expect(IllegalArgumentException.class, () -> text.acceptableValues("a", null));
        expect(UnsupportedOperationException.class, () -> text.getAcceptableValues().clear());
        if (!text.equals("a") || !text.getAcceptableValues().equals(Arrays.asList("a", "b"))) {
            throw new AssertionError("Invalid update changed the value or choices");
        }
        text.set(null);
        text.set("b");
    }

    private static void checkBindings() {
        KeyBindProperty key = new KeyBindProperty(null);
        if (key.isHeld()) throw new AssertionError("Null key");
        for (int code : new int[]{-1, Keyboard.KEYBOARD_SIZE}) {
            expect(IllegalArgumentException.class, () -> KeyboardKeybind.of(code));
        }
        for (int code : new int[]{Keyboard.KEY_NONE, Keyboard.KEYBOARD_SIZE - 1, Keyboard.KEY_A}) {
            key.set(KeyboardKeybind.of(code));
            if (key.isHeld()) throw new AssertionError("Unexpected keyboard input");
        }
        MouseKeybind mouse = MouseKeybind.of(3);
        loadSavedValue(key, mouse);
        if (key.isHeld()) throw new AssertionError("Unexpected mouse input");
        expect(UnacceptableValueException.class, () -> loadSavedValue(key, "invalid"));
        if (key.get() != mouse) throw new AssertionError("Invalid config replaced the binding");
        loadSavedValue(key, null);
        if (key.get() != null || key.isHeld()) throw new AssertionError("Binding did not clear");
    }

    // The property mapper applies deserialized values through this erased interface.
    @SuppressWarnings("unchecked")
    private static void loadSavedValue(Property<?> property, Object value) {
        ((Property<Object>) property).setFromConfig(value);
    }

    private static void expect(Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            if (type.isInstance(e)) return;
            throw e;
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static final class ImmutableTestProperty extends AbstractImmutableProperty<String> {

        private ImmutableTestProperty(String value) {
            super(value);
        }

        private ImmutableTestProperty() {
            super();
        }
    }
}
