package cc.novoline.commands.impl;

import cc.novoline.Novoline;
import cc.novoline.commands.NovoCommand;
import cc.novoline.modules.AbstractModule;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Arrays;

import static cc.novoline.utils.messages.MessageFactory.usage;

public final class HideCommand extends NovoCommand {

    public HideCommand(@NonNull Novoline novoline) {
        super(novoline, "Hide", "Hides or shows modules in the array list", Arrays.asList("hide", "h"));
    }

    @Override
    public void process(String[] args) {
        if (args.length != 1) {
            sendHelp();
            return;
        }

        final String arg = args[0];
        final AbstractModule module = this.novoline.getModuleManager().getByNameIgnoreCase(arg);

        if (module == null) {
            notifyError("Module " + arg + " was not found!");
            return;
        }

        module.setHidden(!module.isHidden());
        notify((module.isHidden() ? "Hidden" : "Shown") + " " + module.getName());
    }

    private void sendHelp() {
        sendHelp( // @off
                "Hide help:", ".hide",
                usage("(module)", "hides or shows a module")
        ); // @on
    }

}
