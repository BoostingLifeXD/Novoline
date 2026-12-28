package cc.novoline.modules.configurations.holder;

import cc.novoline.modules.AbstractModule;
import cc.novoline.utils.java.Checks;
import com.google.common.reflect.TypeToken;
import org.jetbrains.annotations.NotNull;

/**
 * @author xDelsy
 */
public abstract class ModuleHolder<Module extends AbstractModule> implements Cloneable {

	/* fields */
	protected final String name;
	protected volatile Module module;

	/* constructors */
	public ModuleHolder(@NotNull String name, @NotNull Module module) {
		this.name = Checks.notBlank(name, "name");
		Checks.notNull(module, "module");
		this.module = module;
	}

	/* methods */

	//region Lombok
	public @NotNull String getName() {
		return name;
	}

	public @NotNull Module getModule() {
		return module;
	}

	@SuppressWarnings("unchecked")
	public @NotNull TypeToken<Module> getTypeToken() {
		// A storing holder can replace its module with another concrete subtype.
		return TypeToken.of((Class<Module>) module.getClass());
	}

	@Override
	public Object clone() throws CloneNotSupportedException {
		return super.clone();
	}

	@Override
	public String toString() {
		return "ModuleHolder{" + "name='" + name + '\'' + ", module=" + module + '}';
	}
	//endregion
}
