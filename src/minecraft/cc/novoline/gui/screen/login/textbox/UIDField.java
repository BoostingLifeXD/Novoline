package cc.novoline.gui.screen.login.textbox;

import cc.novoline.utils.RenderUtils;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.MathHelper;

public class UIDField extends GuiTextField {

    private final String label;

    public UIDField(int componentId, FontRenderer fontRenderer, int x, int y, int width, int height, String label) {
        super(componentId, fontRenderer, x, y, width, height);
        this.label = label;
        enabledColor = 0xFFFFFFFF;
    }

    @Override
    public void drawTextBox() {
        if (!getVisible()) {
            return;
        }

        RenderUtils.drawBorderedRect(xPosition, yPosition, xPosition + width, yPosition + height,
                0.1f, 0x32000000, 0x32000000);
        int color = isEnabled ? enabledColor : disabledColor;
        int textX = (int) xPosition + 4; // Match GuiTextField's mouse hit testing.
        int textY = (int) yPosition + height - fontRendererInstance.getHeight() - 4;
        fontRendererInstance.drawString(label, textX, (int) yPosition + 5, color);

        String visibleText = fontRendererInstance.trimStringToWidth(text.substring(lineScrollOffset), getWidth());
        fontRendererInstance.drawStringWithShadow(visibleText, textX, textY, color);

        int cursorX = textX + visibleWidthTo(visibleText, cursorPosition);
        int bottom = textY + fontRendererInstance.getHeight() + 1;
        if (isFocused && cursorCounter / 6 % 2 == 0 && cursorPosition >= lineScrollOffset
                && cursorPosition <= lineScrollOffset + visibleText.length()) {
            if (cursorPosition < text.length() || text.length() >= getMaxStringLength()
                    || cursorX + fontRendererInstance.getStringWidth("_") > xPosition + width) {
                drawRect(cursorX, textY - 1, cursorX + 1, bottom, 0xFFD0D0D0);
            } else {
                fontRendererInstance.drawStringWithShadow("_", cursorX, textY, color);
            }
        }

        if (selectionEnd != cursorPosition) {
            int selectionX = textX + visibleWidthTo(visibleText, selectionEnd);
            drawCursorVertical(cursorX, textY - 1, selectionX, bottom);
        }
    }

    private int visibleWidthTo(String visibleText, int position) {
        int index = MathHelper.clamp_int(position - lineScrollOffset, 0, visibleText.length());
        return fontRendererInstance.getStringWidth(visibleText.substring(0, index));
    }

    @Override
    public void setSelectionPos(int position) {
        super.setSelectionPos(position);
        // GuiTextField scrolls by character count, which can hide a wide suffix after a paste.
        String beforeSelection = text.substring(0, selectionEnd);
        int fitting = fontRendererInstance.trimStringToWidth(beforeSelection, getWidth(), true).length();
        lineScrollOffset = Math.max(lineScrollOffset, selectionEnd - fitting);
    }

    public void updateCoordinates(int x, int y) {
        xPosition = x;
        yPosition = y;
    }
}
