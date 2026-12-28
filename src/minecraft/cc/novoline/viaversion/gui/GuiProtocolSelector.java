package cc.novoline.viaversion.gui;

import cc.novoline.viaversion.utils.ProtocolSorter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import viaversion.viafabric.ViaFabric;
import viaversion.viaversion.api.protocol.ProtocolVersion;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GuiProtocolSelector extends GuiScreen {

    private final GuiScreen parent;
    private SlotList list;

    public GuiProtocolSelector(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.add(new GuiButton(1, width / 2 - 100, height - 27, 200, 20, "Back"));
        list = new SlotList(mc, width, height, 32, height - 32, 10);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button != null && button.enabled && button.id == 1) {
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE && parent != null) {
            mc.displayGuiScreen(parent);
        } else {
            super.keyTyped(typedChar, keyCode);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        if (list == null) {
            return;
        }
        if (list.canShowList()) {
            list.handleMouseInput();
        }
        super.handleMouseInput();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (list == null) {
            return;
        }
        if (list.canShowList()) {
            list.drawScreen(mouseX, mouseY, partialTicks);
        } else {
            drawDefaultBackground();
        }

        GlStateManager.pushMatrix();
        try {
            GlStateManager.scale(2.0F, 2.0F, 2.0F);
            drawCenteredString(fontRendererObj, EnumChatFormatting.BOLD + "ViaMCP", width / 4, 6, 0xFFFFFF);
        } finally {
            GlStateManager.popMatrix();
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private final class SlotList extends GuiSlot {
        private final List<ProtocolVersion> protocols = new ArrayList<>(ProtocolSorter.getProtocolVersions());

        private SlotList(Minecraft mc, int width, int height, int top, int bottom, int slotHeight) {
            super(mc, width, height, top, bottom, slotHeight);
            setShowSelectionBox(false);
        }

        @Override
        public void handleMouseInput() {
            // GuiSlot normally uses coordinates cached by its last draw call.
            mouseX = Mouse.getEventX() * width / mc.displayWidth;
            mouseY = height - Mouse.getEventY() * height / mc.displayHeight - 1;
            super.handleMouseInput();
            bindAmountScrolled();
        }

        @Override
        protected int getSize() {
            return protocols.size();
        }

        @Override
        protected void elementClicked(int index, boolean doubleClick, int mouseX, int mouseY) {
            ProtocolVersion protocol = getProtocol(index);
            if (protocol != null) {
                ViaFabric.clientSideVersion = protocol.getVersion();
            }
        }

        @Override
        protected boolean isSelected(int index) {
            ProtocolVersion protocol = getProtocol(index);
            return protocol != null && protocol.getVersion() == ViaFabric.clientSideVersion;
        }

        @Override
        protected void drawBackground() {
            drawDefaultBackground();
        }

        @Override
        protected void drawSlot(int index, int x, int y, int height, int mouseX, int mouseY) {
            ProtocolVersion protocol = getProtocol(index);
            if (protocol != null) {
                EnumChatFormatting color = isSelected(index) ? EnumChatFormatting.GREEN : EnumChatFormatting.WHITE;
                drawCenteredString(fontRendererObj, color + protocol.getName(), width / 2, y + 2, 0xFFFFFF);
            }
        }

        private boolean canShowList() {
            // GuiSlot's scrollbar needs room for its 32-pixel thumb and 8-pixel margin.
            return getSize() > 0 && bottom - top >= 40;
        }

        private ProtocolVersion getProtocol(int index) {
            return index >= 0 && index < protocols.size() ? protocols.get(index) : null;
        }
    }
}
