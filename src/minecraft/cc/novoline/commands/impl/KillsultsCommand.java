package cc.novoline.commands.impl;

import cc.novoline.Novoline;
import cc.novoline.commands.NovoCommand;
import cc.novoline.modules.misc.Killsults;
import cc.novoline.utils.messages.TextMessage;
import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static cc.novoline.utils.messages.MessageFactory.text;
import static cc.novoline.utils.messages.MessageFactory.usage;
import static net.minecraft.util.EnumChatFormatting.GREEN;
import static net.minecraft.util.EnumChatFormatting.RED;

public class KillsultsCommand extends NovoCommand {

    public KillsultsCommand(@NonNull Novoline novoline) {
        super(novoline, "killsults", "list | add (\"text\") | remove (index) | clear", Arrays.asList("ks", "sults"));
    }

    private void sendHelp() {
        sendHelp( // @off
                "Killsults help:", ".killsults",
                usage("list", "shows all killsults"),
                usage("add (\"text\")", "add a killsults"),
                usage("remove (index)", "removes a killsults"),
                usage("clear", "removes all killsults")
        ); //@on
    }

    @Override
    public void process(String[] args) {
        if (args == null || args.length < 1 || args[0] == null || args[0].trim().isEmpty()) {
            sendHelp();
            return;
        }

        String command = args[0].toLowerCase(Locale.ROOT);
        Killsults killsults = novoline.getModuleManager().getModule(Killsults.class);

        if (killsults == null) {
            notifyError("Killsults module is unavailable");
            return;
        }

        List<String> list = killsults.getKillsults();

        switch (command) {
            case "add":
                if (args.length < 2) {
                    sendHelp();
                    return;
                }

                StringBuilder messageBuilder = new StringBuilder(args[1] == null ? "" : args[1]);

                for (int i = 2; i < args.length; i++) {
                    messageBuilder.append(' ').append(args[i] == null ? "" : args[i]);
                }

                String quotedMessage = messageBuilder.toString();

                if (quotedMessage.length() < 2 || quotedMessage.charAt(0) != '"' ||
                        quotedMessage.charAt(quotedMessage.length() - 1) != '"'
                        || quotedMessage.indexOf('"', 1) != quotedMessage.length() - 1) {
                    notifyError("message must be enclosed in quotation marks");
                } else {
                    String sult = quotedMessage.substring(1, quotedMessage.length() - 1);
                    if (sult.trim().isEmpty()) {
                        notifyError("message is empty!");
                    } else {
                        if (!list.contains(sult)) {
                            list.add(sult);
                            killsults.saveSults();
                            notify("added: \"" + sult + "\" to list!");
                        } else {
                            notifyError("list already contains that line!");
                        }
                    }
                }
                break;

            case "remove":
                if (args.length != 2) {
                    sendHelp();
                    return;
                }

                final int index;

                try {
                    index = Integer.parseInt(args[1]);
                } catch (NumberFormatException e) {
                    notifyError("please specify the index of the killsult you want to delete");
                    return;
                }

                if (index < 0 || index >= list.size()) {
                    notifyError("killsult index is out of range");
                    return;
                }

                String remove = list.remove(index);
                killsults.saveSults();
                notify("removed: " + remove + " from list!");
                break;

            case "clear":
                if (args.length != 1) {
                    sendHelp();
                    return;
                }

                if (list.isEmpty()) {
                    notifyError("list is empty!");
                } else {
                    list.clear();
                    killsults.saveSults();
                    notify("list cleared!");
                }
                break;

            case "list":
                if (args.length != 1) {
                    sendHelp();
                    return;
                }

                killsults.loadSults();

                if (list.isEmpty()) {
                    notifyError("list is empty!");
                } else {
                    final TextMessage text = text("List of killsults:");
                    send(text, true);

                    for (String sults : list) {
                        String sult = "> " + list.indexOf(sults) + ": " + GREEN + sults;

                        if (sult.contains("%s")) {
                            send(sult.replace("%s", RED + "%s" + GREEN));
                        } else {
                            send(sult);
                        }
                    }
                }
                break;

            default:
                sendHelp();
                break;
        }
    }
}
