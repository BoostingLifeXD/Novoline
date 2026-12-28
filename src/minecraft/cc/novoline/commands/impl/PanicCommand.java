package cc.novoline.commands.impl;

import cc.novoline.Novoline;
import cc.novoline.commands.NovoCommand;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.combat.AntiBot;
import cc.novoline.modules.configurations.holder.ModuleHolder;
import org.checkerframework.checker.nullness.qual.NonNull;

import static cc.novoline.utils.messages.MessageFactory.usage;

public final class PanicCommand extends NovoCommand {

    /* constructors */
    public PanicCommand(@NonNull Novoline novoline) {
        super(novoline, "p", "Disable modules", "panic");
    }

    /* methods */
    @Override
    public void process(String[] args) {
        if (args.length > 1) {
            sendHelp( // @off
                    "Panic help:", ".panic",
                    usage("", "disables all enabled modules except AntiBot"),
                    usage("(module type)", "disables all enabled modules of that type")
            ); // @on
            return;
        }

        if (args.length == 1 && !isModuleType(args[0])) {
            notifyError("Unknown module type: " + args[0]);
            return;
        }

        if (args.length == 0) {
            for (ModuleHolder<?> moduleHolder : this.novoline.getModuleManager().getModuleManager().values()) {
                final AbstractModule module = moduleHolder.getModule();
                if (module.isEnabled() && !(module instanceof AntiBot)) {
                    module.toggle();
                }
            }
        } else {
            for (ModuleHolder<?> moduleHolder : this.novoline.getModuleManager().getModuleManager().values()) {
                final AbstractModule module = moduleHolder.getModule();
                if (module.isEnabled() && !(module instanceof AntiBot) && module.getType().toString().equalsIgnoreCase(args[0])) {
                    module.toggle();
                }
            }
        }
    }

    private boolean isModuleType(String value) {
        for (EnumModuleType type : EnumModuleType.values()) {
            if (type.name().equalsIgnoreCase(value)) {
                return true;
            }
        }

        return false;
    }
}
