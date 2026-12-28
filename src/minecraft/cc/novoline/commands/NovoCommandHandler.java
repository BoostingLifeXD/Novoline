package cc.novoline.commands;

import cc.novoline.Novoline;
import cc.novoline.commands.impl.*;
import net.minecraft.command.CommandHandler;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * @author xDelsy
 */

//@Protect
public class NovoCommandHandler extends CommandHandler {

	public NovoCommandHandler(@NotNull Novoline novoline) {
		super(".");
		registerCommands(novoline);
	}

	public void registerCommands(Novoline novoline) {
		registerCommand(new TargetCommand(novoline));
		registerCommand(new BindCommand(novoline));
		registerCommand(new ConfigCommand(novoline));
		registerCommand(new FriendCommand(novoline));
		registerCommand(new NameCommand(novoline));
		registerCommand(new ToggleCommand(novoline));
		registerCommand(new VClipCommand(novoline));
		registerCommand(new WaypointCommand(novoline));
		registerCommand(new PanicCommand(novoline));
		registerCommand(new HideCommand(novoline));
		registerCommand(new StatusCommand(novoline));
		registerCommand(new KillsultsCommand(novoline));
		registerCommand(new TeleportCommand(novoline));
		registerCommand(new RenameCommand(novoline));

		registerCommand(new TestCommand(novoline));
	}

	@Override
	public int executeCommand(ICommandSender sender, String rawCommand) {
		if (sender == null) {
			return 0;
		}

		if (rawCommand == null) {
			sendHelp(sender);
			return 0;
		}

		String command = rawCommand.trim();
		if (command.startsWith(".")) {
			command = command.substring(1).trim();
		}

		if (command.isEmpty()) {
			sendHelp(sender);
			return 0;
		}

		command = command.replaceAll("\\s+", " ");
		String[] parts = command.split(" ", 2);
		String commandName = parts[0].toLowerCase(Locale.ROOT);
		if (!getCommands().containsKey(commandName)) {
			sendError(sender, "Unknown command: " + parts[0] + ". Type . to list commands.");
			return 0;
		}

		return super.executeCommand(sender, parts.length == 1 ? commandName : commandName + " " + parts[1]);
	}

	private void sendHelp(ICommandSender sender) {
		List<String> commandNames = new ArrayList<String>();
		for (ICommand command : getPossibleCommands(sender)) {
			commandNames.add(command.getCommandName().toLowerCase(Locale.ROOT));
		}
		Collections.sort(commandNames);

		sender.addChatMessage(new ChatComponentText("Available commands: ." + String.join(", .", commandNames)));
	}

	private void sendError(ICommandSender sender, String message) {
		ChatComponentText component = new ChatComponentText(message);
		component.getChatStyle().setColor(EnumChatFormatting.RED);
		sender.addChatMessage(component);
	}
}
