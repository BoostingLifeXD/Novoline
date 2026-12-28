package cc.novoline.commands.impl;

import cc.novoline.Novoline;
import cc.novoline.commands.NovoCommand;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.utils.messages.MessageFactory;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Arrays;

public final class RenameCommand extends NovoCommand {

    /* constructors */
    public RenameCommand(@NonNull Novoline novoline) {
        super(novoline, "rename", "Renames the given module", Arrays.asList("modulerename"));
    }

    /* methods */
    @Override
    public void process(String[] args) {
        if (args != null && args.length == 1 && "reset".equalsIgnoreCase(args[0])) {
            for (EnumModuleType type : EnumModuleType.values()) {
                for (AbstractModule module : novoline.getModuleManager().getModuleManager().getByCategory(type)) {
                    module.setDisplayNameProperty(module.getVanillaDisplayName());
                }
            }
            notify("all module names reseted");
            return;
        }

        if (args != null && args.length == 2
                && args[0] != null && !args[0].isEmpty()
                && args[1] != null && !args[1].isEmpty()) {
            AbstractModule module = novoline.getModuleManager().getByNameIgnoreCase(args[0]);

            if (module != null) {
                if (args[1].equalsIgnoreCase("reset")) {
                    module.setDisplayNameProperty(module.getVanillaDisplayName());
                    notify(args[0] + " name reseted");
                } else {
                    String newName = args[1].replace("_", " ").replace("&", "\u00A7");
                    module.setDisplayNameProperty(newName);
                    notify(args[0] + " renamed to " + newName);
                }
                return;
            }
        }

        sendHelp( // @off
                "Rename help:", ".rename",
                MessageFactory.usage("(module name) (new name)", "rename module"),
                MessageFactory.usage("(module name) reset", "resets module name"),
                MessageFactory.usage("reset", "resets names for all modules"));
    }
}
