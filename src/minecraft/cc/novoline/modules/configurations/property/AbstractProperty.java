package cc.novoline.modules.configurations.property;

import org.jetbrains.annotations.Nullable;

public abstract class AbstractProperty<Type> implements Property<Type> {

	/* fields */
	protected Type value;
	private boolean initializing;

	/* constructors */
	protected AbstractProperty(@Nullable Type value) {
		initializing = true;
		try {
			set(value);
		} finally {
			initializing = false;
		}
	}

	protected AbstractProperty() {
		this(null);
	}

	/* methods */
	@Override
	public Type get() {
		return value;
	}

	@Override
	public void set(@Nullable Type value) {
		this.value = (Type) coerce(value);
	}

	/**
	 * Turns a value into the type this property expects. Generics are erased at
	 * runtime, so an old config can hand a number (or string) to a boolean
	 * property without any cast error; it would only blow up later when the value
	 * is read as a Boolean. Subclasses override this to normalise such values.
	 */
	protected Object coerce(@Nullable Object value) {
		return value;
	}

	protected final boolean isInitializing() {
		return initializing;
	}

	@Override
	public String toString() {
		return value != null ? value.toString() : "null";
	}
}
