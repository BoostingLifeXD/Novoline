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
        super(novoline, "vc", "vclip");
    }

    /* methods */
    @Override
    public void process(String[] args) throws CommandException {
        if (args.length != 1) {
            sendHelp();
            return;
        }

        final EntityPlayerSP p = Minecraft.getInstance().player;
        if (p == null) {
            notifyError("You must be in a world to use vclip!");
            return;
        }

        final double height = getDouble(args[0]);

        if (Double.isNaN(height) || Double.isInfinite(height)) {
            notifyError("Height must be a finite number!");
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
                "VClip help:", ".vclip",
                usage("(height)", "moves the player vertically")
        ); // @on
    }

}
