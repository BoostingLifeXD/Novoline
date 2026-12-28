package cc.novoline.commands.impl;

import cc.novoline.Novoline;
import cc.novoline.commands.NovoCommand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.command.CommandException;
import org.checkerframework.checker.nullness.qual.NonNull;

import static cc.novoline.utils.messages.MessageFactory.usage;

public final class VClipCommand extends NovoCommand {

    /* constructors */
    public VClipCommand(@NonNull Novoline novoline) {
        super(novoline, "vclip", "(height)", "vc");
    }

    /* methods */
    @Override
    public void process(String[] args) throws CommandException {
        if (args == null || args.length != 1) {
            sendHelp();
            return;
        }

        if (args[0] == null || args[0].trim().isEmpty()) {
            notifyError("Height may not be blank!");
            return;
        }

        final EntityPlayerSP p = Minecraft.getInstance().player;

        if (p == null) {
            notifyError("You must be in a world to use vclip");
            return;
        }

        final double height;

        try {
            height = Double.parseDouble(args[0]);
        } catch (NumberFormatException e) {
            notifyError("Height must be a valid number");
            return;
        }

        if (Double.isNaN(height) || Double.isInfinite(height)) {
            notifyError("Height must be a finite number");
            return;
        }

        final double targetY = p.posY + height;
        if (Double.isNaN(targetY) || Double.isInfinite(targetY)) {
            notifyError("Target position must be a finite number!");
            return;
        }

        p.setPositionAndUpdate(p.posX, targetY, p.posZ);
    }

    private void sendHelp() {
        sendHelp( // @off
                "VClip help:",
                usage(syntax, "moves the player vertically")
        ); // @on
    }

}
