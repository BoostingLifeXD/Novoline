package cc.novoline.commands.impl;

import cc.novoline.Novoline;
import cc.novoline.commands.NovoCommand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.command.CommandException;
import org.checkerframework.checker.nullness.qual.NonNull;

public final class VClipCommand extends NovoCommand {

    /* constructors */
    public VClipCommand(@NonNull Novoline novoline) {
        super(novoline, "vc", "vclip");
    }

    /* methods */
    @Override
    public void process(String[] args) throws CommandException {
        if (args == null || args.length != 1 || args[0] == null || args[0].trim().isEmpty()) {
            notifyError("Use .vclip (height)");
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

        p.setPositionAndUpdate(p.posX, p.posY + height, p.posZ);
    }

}
