package cc.novoline.commands.impl;

import cc.novoline.Novoline;
import cc.novoline.commands.NovoCommand;
import cc.novoline.utils.ServerUtils;
import cc.novoline.utils.notifications.NotificationType;
import org.checkerframework.checker.nullness.qual.NonNull;

import static cc.novoline.utils.messages.MessageFactory.usage;

public class StatusCommand extends NovoCommand {

    public StatusCommand(@NonNull Novoline novoline) {
        super(novoline, "status");
    }


    @Override
    public void process(String[] args) {
        if (args.length != 0) {
            sendHelp( // @off
                    "Status help:", ".status",
                    usage("", "shows AutoBypass status")
            ); // @on
            return;
        }

        boolean enabled = ServerUtils.isHypixel();
        String status = "Status: " + (enabled ? "Enabled" : "Disabled");
        NotificationType type = enabled ? NotificationType.SUCCESS : NotificationType.ERROR;

        notifyClient("AutoBypass", status, 5000, type);
    }
}
