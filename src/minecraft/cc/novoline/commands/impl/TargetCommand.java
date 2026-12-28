package cc.novoline.commands.impl;

import cc.novoline.Novoline;
import cc.novoline.commands.NovoCommand;
import cc.novoline.modules.PlayerManager;
import cc.novoline.utils.java.Checks;
import cc.novoline.utils.messages.TextMessage;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.util.EnumChatFormatting;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import static cc.novoline.modules.PlayerManager.EnumPlayerType.FRIEND;
import static cc.novoline.modules.PlayerManager.EnumPlayerType.TARGET;
import static cc.novoline.utils.messages.MessageFactory.text;
import static cc.novoline.utils.messages.MessageFactory.usage;
import static net.minecraft.util.EnumChatFormatting.GRAY;


public final class TargetCommand extends NovoCommand {

    /* constructors */
    public TargetCommand(@NonNull Novoline novoline) {
        super(novoline, "target", "add (name) | remove (name) | list | clear | (name)", "tar");
    }

    private void sendHelp() {
        sendHelp( // @off
                "Targets help:",
                usage("add (name)", "adds a target"),
                usage("remove (name)", "removes a target"),
                usage("list", "shows targets"),
                usage("clear", "removes all targets"),
                usage("(name)", "adds or removes a target")
        ); // @on
    }

    /* methods */
    @Override
    public void process(String[] args) {
        if (args.length < 1) {
            sendHelp();
            return;
        }

        if (args.length == 1) {
            final String arg = args[0];

            switch (arg.toLowerCase(Locale.ROOT)) {
                case "list":
                case "l":
                    final List<String> friends = this.novoline.getPlayerManager().whoHas(TARGET);
                    final TextMessage text = text("Targets list:");

                    if (friends.isEmpty()) {
                        text.append(text(" (empty)", EnumChatFormatting.RED));
                    }

                    send(text, true);

                    for (String target : friends) {
                        send(text(" - ").append(text(target, GRAY)));
                    }

                    break;

                case "clear":
                    final PlayerManager manager = this.novoline.getPlayerManager();

                    if (manager.removeType(TARGET, e -> e.getValue() == TARGET)) {
                        notify("Target list was cleared");

                        try {
                            manager.getConfig().save();
                        } catch (IOException e) {
                            notifyError("Can't save to file");
                            manager.getLogger().warn("An error occurred while saving targets list", e);
                        }
                    } else {
                        notify("Target list is empty");
                    }

                    break;

                case "add":
                case "remove":
                case "delete":
                case "del":
                case "rem":
                    sendHelp();
                    break;

                default:
                    final PlayerManager.EnumPlayerType type = this.novoline.getPlayerManager().getType(arg);

                    if (type == FRIEND || type == null) {
                        add(arg);
                    } else if (type == TARGET) {
                        remove(arg);
                    }

                    break;
            }
        } else if (args.length == 2) {
            final String action = args[0], name = args[1];
            if (name == null || name.trim().isEmpty()) {
                notifyError("Player name may not be blank!");
                return;
            }

            switch (action.toLowerCase(Locale.ROOT)) {
                case "add":
                    add(name);
                    break;
                case "remove":
                case "delete":
                case "del":
                case "rem":
                    remove(name);
                    break;
                default:
                    notifyError("Illegal command specified: " + args[0] + "!");
            }
        } else {
            sendHelp();
        }
    }

    public void add(String name) {
        Checks.notBlank(name, "name");
        final String lowercase = name.toLowerCase(Locale.ROOT);

        final PlayerManager manager = this.novoline.getPlayerManager();
        final PlayerManager.EnumPlayerType type = manager.getType(lowercase);

        if (type != null) {
            switch (type) {
                case FRIEND:
                    notifyError(name + " is friend");
                    return;

                case TARGET:
                    notifyError(name + " is target already!");
                    return;
            }
        }

        final boolean wasSet = manager.setType(lowercase, TARGET);

        if (wasSet) {
            notify("Added " + name + " to targets!");

            try {
                manager.getConfig().save();
            } catch (IOException e) {
                notifyError("Can't save to file");
                manager.getLogger().warn("An error occurred while saving targets list", e);
            }
        } else {
            notifyError("Cannot add " + name + " to targets!");
        }
    }

    public void remove(String name) {
        Checks.notBlank(name, "name");
        final String lowercase = name.toLowerCase(Locale.ROOT);

        final PlayerManager manager = this.novoline.getPlayerManager();

        if (manager.getType(lowercase) != TARGET) {
            notifyError(name + " is not target!");
            return;
        }

        final boolean contained = manager.removePlayer(lowercase);

        if (contained) {
            notify("Removed " + name + " from targets!");

            try {
                manager.getConfig().save();
            } catch (IOException e) {
                notifyError("Can't save to file");
                manager.getLogger().warn("An error occurred while saving targets list", e);
            }
        } else {
            notifyError("Cannot remove " + name + " from targets!");
        }
    }

    @Override
    public @Nullable List<String> completeTabOptions(String[] args) {
        switch (args.length) { // @off
            case 1:
                return completeTab(Stream.of("add", "remove", "list", "clear"), args[0], true);
            case 2:
                final PlayerManager playerManager = this.novoline.getPlayerManager();

                if (args[0].equalsIgnoreCase("add")) {
                    return completeTab(NetHandlerPlayClient.playerInfoMap.values().stream()
                            .map(NetworkPlayerInfo::getGameProfile)
                            .map(GameProfile::getName)
                            .filter(s -> {
                                final PlayerManager.EnumPlayerType type = playerManager.getType(s);
                                return type != TARGET && type != FRIEND;
                            }), args[1], true);
                } else if (args[0].equalsIgnoreCase("remove")) {
                    return completeTab(playerManager.whoHas(TARGET), args[1], true);
                } else {
                    return null;
                }
            default:
                return null;
        } // @on
    }

}
