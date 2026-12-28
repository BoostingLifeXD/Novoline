package cc.novoline.modules.configurations.property.object;

import cc.novoline.modules.binds.KeyboardKeybind;
import cc.novoline.modules.binds.ModuleKeybind;
import cc.novoline.modules.binds.MouseKeybind;
import cc.novoline.modules.configurations.property.AbstractProperty;
import cc.novoline.modules.configurations.property.exception.UnacceptableValueException;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

/**
 * @author Artyom Popov
 * @since March 14, 2021 @ 11:34 AM
 */
public final class KeyBindProperty extends AbstractProperty<ModuleKeybind> {

	@Contract(pure = true)
	public KeyBindProperty(@Nullable ModuleKeybind value) {
		super(value);
	}

	@Override
	protected Object coerce(@Nullable Object value) {
		if (value != null && !(value instanceof ModuleKeybind)) {
			throw new UnacceptableValueException("Expected a module key binding", this);
		}
		return value;
	}

	public boolean isHeld() {
		ModuleKeybind value = this.value;
		if (value == null) return false;

		int key = value.getKey();

		if (value instanceof KeyboardKeybind) {
			return key > Keyboard.KEY_NONE && key < Keyboard.KEYBOARD_SIZE
					&& Keyboard.isCreated() && Keyboard.isKeyDown(key);
		}
		return value instanceof MouseKeybind && key >= 0 && Mouse.isCreated() && Mouse.isButtonDown(key);
	}
}
