package cc.novoline.gui.button;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;

import java.awt.*;

public class HydraButton extends GuiButton {

    private int color;

    public HydraButton(int buttonId, int x, int y, int widthIn, int heightIn, String buttonText) {
        super(buttonId, x, y, widthIn, heightIn, buttonText);
    }


    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        if (this.visible) {
            this.hovered = hovered(mouseX, mouseY);
            Gui.drawRect(xPosition, yPosition, xPosition + width, yPosition + height, color);
            String text = mc.fontRendererObj.trimStringToWidth(displayString, Math.max(0, this.width - 6));
            mc.fontRendererObj.drawString(text,
                    (int) ((float) xPosition + width / 2F - mc.fontRendererObj.getStringWidth(text) / 2F),
                    (int) ((float) yPosition + height / 2F - mc.fontRendererObj.getHeight() / 2F),
                    Color.WHITE.getRGB());
        }
    }

    public void updateCoordinates(float x, float y) {
        xPosition = Math.round(x);
        yPosition = Math.round(y);
    }

    public void setColor(int color) {
        this.color = color;
    }

    public boolean hovered(int mouseX, int mouseY) {
        return this.width > 0 && this.height > 0 && mouseX >= this.xPosition && mouseY >= this.yPosition &&
                (long) mouseX < (long) this.xPosition + this.width && (long) mouseY < (long) this.yPosition + this.height;
    }
}
