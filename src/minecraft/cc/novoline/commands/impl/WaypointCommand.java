package cc.novoline.commands.impl;

import cc.novoline.Novoline;
import cc.novoline.commands.NovoCommand;
import cc.novoline.modules.visual.Waypoints;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;

import static cc.novoline.utils.messages.MessageFactory.usage;
import static cc.novoline.utils.notifications.NotificationType.ERROR;

public final class WaypointCommand extends NovoCommand {

    /* constructors */
    public WaypointCommand(@NonNull Novoline novoline) {
        super(novoline, "waypoint", "add (x) (y) (z) (name) | remove (name) | clear | list",
                Arrays.asList("waypoints", "wp"));
    }

    /* methods */
    private void sendHelp() {
        sendHelp( // @off
                "Waypoints help:",
                usage("add (x) (y) (z) (name)", "adds a waypoint"),
                usage("remove (name)", "removes a waypoint"),
                usage("clear", "removes all waypoints"),
                usage("list", "shows the waypoint list")
        ); // @on
    }

    @Override
    public void process(String[] args) {
        if (args == null || args.length == 0 || args[0] == null || args[0].trim().isEmpty()) {
            sendHelp();
            return;
        }

        final Waypoints module = novoline.getModuleManager().getModule(Waypoints.class);

        if (module == null) {
            notifyError("Waypoints module is unavailable");
            return;
        }

        final String action = args[0].toLowerCase(Locale.ROOT);

        switch (action) {
            case "add": {
                if (args.length != 5) {
                    sendHelp();
                    return;
                }

                if (args[4] == null || args[4].trim().isEmpty()) {
                    notifyError("Waypoint name may not be blank!");
                    return;
                }

                final int x;
                final int y;
                final int z;

                try {
                    x = Integer.parseInt(args[1]);
                    y = Integer.parseInt(args[2]);
                    z = Integer.parseInt(args[3]);
                } catch (NumberFormatException e) {
                    notifyError("Waypoint coordinates must be valid integers!");
                    return;
                }

                module.addWaypoint(Waypoints.Waypoint.of(args[4], x, y, z));

                if (saveWaypoints(module)) {
                    notify("Waypoint " + args[4] + " was added successfully!", 5_000);
                }

                break;
            }

            case "remove":
            case "delete":
            case "del": {
                if (args.length != 2) {
                    sendHelp();
                    return;
                }

                if (args[1] == null || args[1].trim().isEmpty()) {
                    notifyError("Waypoint name may not be blank!", 5_000);
                    return;
                }

                if (module.removeWaypoint(args[1])) {
                    notify("Removed " + args[1] + " waypoint!", 5_000);
                    saveWaypoints(module);
                } else {
                    notifyError("Waypoint doesn't exist!", 5_000);
                }

                break;
            }

            case "clear": {
                if (args.length != 1) {
                    sendHelp();
                    return;
                }

                if (module.getWaypointsList().isEmpty()) {
                    notify("Waypoint list is empty");
                    break;
                }

                for (Waypoints.Waypoint waypoint : new ArrayList<>(module.getWaypointsList())) {
                    if (waypoint != null) {
                        module.removeWaypoint(waypoint.getName());
                    }
                }

                if (saveWaypoints(module)) {
                    notify("Waypoint list cleared!", 5_000);
                }

                break;
            }

            case "list": {
                if (args.length != 1) {
                    sendHelp();
                    return;
                }

                send("Waypoints:");

                if (module.getWaypointsList().isEmpty()) {
                    send(" - (empty)");
                    break;
                }

                for (Waypoints.Waypoint waypoint : module.getWaypointsList()) {
                    if (waypoint == null) {
                        continue;
                    }

                    send(" - name: \u00A73" + waypoint.getName() + "\u00A7r, " +
                            "coordinates: \u00A78X:\u00A7r " + waypoint.getX() + " \u00A78Y:\u00A7r " + waypoint.getY() + " \u00A78Z:\u00A7r " + waypoint.getZ());
                }

                break;
            }

            default:
                sendHelp();
                break;
        }
    }

    private boolean saveWaypoints(Waypoints module) {
        try {
            module.getConfig().save();
            return true;
        } catch (IOException e) {
            novoline.getNotificationManager().pop("Can't save to file", ERROR);
            module.getLogger().warn("An error occurred while saving waypoints list", e);
            return false;
        }
    }

}
