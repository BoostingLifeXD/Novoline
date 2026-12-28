package cc.novoline.commands.impl;

import cc.novoline.Novoline;
import cc.novoline.commands.NovoCommand;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.configurations.holder.ModuleHolder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import static cc.novoline.utils.messages.MessageFactory.usage;

public final class ToggleCommand extends NovoCommand {

    /* constructors */
    public ToggleCommand(@NonNull Novoline novoline) {
        super(novoline, "t", "Toggles module", "toggle");
    }

    /* methods */
    @Override
    public void process(String[] args) {
        if (args.length < 1) {
            sendHelp( // @off
                    "Toggle help:", ".toggle",
                    usage("(module...)", "toggles one or more modules")
            ); // @on
            return;
        }

        for (String arg : args) {
            if (arg != null) {
                final AbstractModule module = Novoline.getInstance().getModuleManager().getByNameIgnoreCase(arg);

                if (module == null) {
                    notifyError("Module " + arg + " was not found!");
                    continue;
                }

                notify((module.toggle() ? "Enabled" : "Disabled") + " " + module.getName());
            }
        }
    }

    @Override
    public @NonNull List<String> completeTabOptions(@NonNull String[] args) {
        final String arg = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        return this.novoline.getModuleManager().getModuleManager().values().stream().map(ModuleHolder::getModule)
                .map(AbstractModule::getName).map(s -> s.toLowerCase(Locale.ROOT)).filter(s -> s.startsWith(arg))
                .collect(Collectors.toCollection(ObjectArrayList::new));
    }
}
