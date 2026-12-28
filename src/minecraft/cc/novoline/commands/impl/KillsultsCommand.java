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

    @Override
    public void process(String[] args) {
        if (args.length < 1) {
            sendHelp( // @off
                    "Killsults help:",
                    usage("list", "shows all killsults"),
                    usage("add (\"text\")", "adds a killsult"),
                    usage("remove (index)", "removes a killsult"),
                    usage("clear", "removes all killsults")
            ); //@on
            return;
        }

        String command = args[0].toLowerCase(Locale.ROOT);
        Killsults killsults = novoline.getModuleManager().getModule(Killsults.class);
        List<String> list = killsults.getKillsults();

        switch (command) {
            case "add":
                if (args.length < 2 || !args[1].startsWith("\"")
                        || !args[args.length - 1].endsWith("\"")) {
                    notifyError("message must be enclosed in quotation marks");
                } else {
                    StringBuilder stringBuilder = new StringBuilder();

                    for (int i = 1; i < args.length; i++) {
                        stringBuilder.append(args[i]).append(i == args.length - 1 ? "" : " ");
                    }

                    String quotedSult = stringBuilder.toString();

                    if (quotedSult.length() < 2 || quotedSult.indexOf('"', 1) != quotedSult.length() - 1) {
                        notifyError("message must be enclosed in quotation marks");
                        break;
                    }

                    String sult = quotedSult.substring(1, quotedSult.length() - 1);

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
                    send("Usage: .killsults remove <index>", RED);
                } else {
                    final int index;
                    try {
                        index = Integer.parseInt(args[1]);
                    } catch (NumberFormatException e) {
                        notifyError("please specify the index of the killsult you want to delete");
                        break;
                    }

                    if (index < 0 || index >= list.size()) {
                        notifyError("killsult index is out of range!");
                        break;
                    }

                    final String removed = list.remove(index);
                    killsults.saveSults();
                    notify("removed: " + removed + " from list!");
                }
                break;

            case "clear":
                if (args.length != 1) {
                    notifyError("Usage: .killsults clear");
                    break;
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
                    notifyError("Usage: .killsults list");
                    break;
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
                notifyError("Unknown killsults command: " + args[0]);
        }
    }
}
