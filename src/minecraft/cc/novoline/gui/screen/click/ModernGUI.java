package cc.novoline.gui.screen.click;

import cc.novoline.Novoline;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.gui.screen.setting.SettingType;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.visual.ClickGUI;
import cc.novoline.utils.RenderUtils;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static cc.novoline.utils.RenderUtils.drawRoundedRect;

/**
 * Modern ClickGUI: a single centred window with a category sidebar on the left,
 * the module list in the middle and the selected module's settings on the right.
 * <p>
 * Settings are rendered by {@link Setting#drawScreen} itself, so the GUI only has
 * to give each setting an x/y/widthm (via the new setters) before drawing it.
 */
public class ModernGUI extends GuiScreen {

    private static final int SIDEBAR_W = 110;
    private static final int MODULE_W = 160;
    private static final int SETTINGS_W = 240;
    private static final int HEADER_H = 26;
    private static final int ROW_H = 18;

    private static final Color BG = new Color(22, 23, 26, 235);
    private static final Color SIDEBAR_BG = new Color(29, 30, 34);
    private static final Color PANEL_BG = new Color(32, 34, 37);
    private static final Color ROW_HOVER = new Color(45, 48, 53);
    private static final Color TEXT = new Color(230, 230, 230);
    private static final Color TEXT_DIM = new Color(140, 140, 140);
    private static final Color ACCENT = new Color(88, 101, 242);

    private final Novoline novoline;
    private EnumModuleType selectedCategory = EnumModuleType.COMBAT;
    private AbstractModule selectedModule;
    private int scroll;
    private int settingsScroll;
    private int windowX, windowY, windowW, windowH;
    private boolean dragging;
    private int dragX, dragY;

    public ModernGUI(Novoline novoline) {
        this.novoline = novoline;
    }

    @Override
    public void initGui() {
        final ScaledResolution sr = new ScaledResolution(mc);
        windowW = SIDEBAR_W + MODULE_W + SETTINGS_W;
        windowH = Math.min(260, sr.getScaledHeight() - 40);
        windowX = (sr.getScaledWidth() - windowW) / 2;
        windowY = (sr.getScaledHeight() - windowH) / 2;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (dragging && selectedModule == null) {
            windowX = dragX + mouseX;
            windowY = dragY + mouseY;
        }

        final ScaledResolution sr = new ScaledResolution(mc);
        // Coordinates follow the ScaledResolution space, exactly like DiscordGUI does
        // (no ScaleUtils.scale here — that would double-scale the layout).
        GL11.glPushMatrix();

        // Backdrop dimming.
        drawRoundedRect(0, 0, sr.getScaledWidth(), sr.getScaledHeight(), 0, 0x66000000);

        // The window grows to the right when a module's settings are open.
        final int panelW = selectedModule != null ? SETTINGS_W : 0;
        final int totalW = SIDEBAR_W + MODULE_W + panelW;

        // Window.
        drawRoundedRect(windowX, windowY, totalW, windowH, 8, BG.getRGB());
        // Header.
        drawRoundedRect(windowX, windowY, totalW, HEADER_H, 8, new Color(26, 27, 31).getRGB());
        mc.fontRendererObj.drawStringWithShadow("NOVOLINE", windowX + 12, windowY + 9, 0xFFFFFFFF);
        mc.fontRendererObj.drawStringWithShadow("ClickGUI",
                windowX + totalW - 12 - mc.fontRendererObj.getStringWidth("ClickGUI"), windowY + 9, ACCENT.getRGB());

        // Sidebar.
        drawRoundedRect(windowX, windowY + HEADER_H, SIDEBAR_W, windowH - HEADER_H, 8, SIDEBAR_BG.getRGB());
        drawCategoryList(mouseX, mouseY);

        // Module list.
        final int moduleX = windowX + SIDEBAR_W;
        final int moduleTop = windowY + HEADER_H;
        drawModuleList(moduleX, moduleTop, mouseX, mouseY, MODULE_W, windowH - HEADER_H);

        // Settings panel.
        if (selectedModule != null) {
            drawSettingsPanel(moduleX + MODULE_W, moduleTop, mouseX, mouseY, windowH - HEADER_H);
        }

        GL11.glPopMatrix();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private int moduleW() {
        return MODULE_W;
    }

    private int moduleY() {
        return windowY + HEADER_H;
    }

    private void drawCategoryList(int mouseX, int mouseY) {
        int y = windowY + HEADER_H + 8;
        for (EnumModuleType type : EnumModuleType.values()) {
            final boolean hovered = isHovered(mouseX, mouseY, windowX + 4, y, SIDEBAR_W - 8, ROW_H);
            final boolean active = type == selectedCategory;
            if (active) drawRoundedRect(windowX + 4, y, SIDEBAR_W - 8, ROW_H, 4, ACCENT.getRGB());
            else if (hovered) drawRoundedRect(windowX + 4, y, SIDEBAR_W - 8, ROW_H, 4, ROW_HOVER.getRGB());
            mc.fontRendererObj.drawStringWithShadow(formatCategory(type),
                    windowX + 12, y + 5, active ? 0xFFFFFFFF : TEXT.getRGB());
            y += ROW_H + 2;
        }
    }

    private void drawModuleList(int x, int top, int mouseX, int mouseY, int width, int height) {
        final List<AbstractModule> modules =
                novoline.getModuleManager().getModuleListByCategory(selectedCategory);
        int y = top + 8 - scroll;
        for (AbstractModule module : modules) {
            if (y + ROW_H < top || y > top + height) {
                y += ROW_H + 2;
                continue;
            }
            final boolean hovered = isHovered(mouseX, mouseY, x + 4, y, width - 8, ROW_H);
            final boolean selected = module == selectedModule;
            if (selected) drawRoundedRect(x + 4, y, width - 8, ROW_H, 4, ROW_HOVER.getRGB());
            else if (hovered) drawRoundedRect(x + 4, y, width - 8, ROW_H, 4, new Color(36, 38, 42).getRGB());
            mc.fontRendererObj.drawStringWithShadow(module.getDisplayName(),
                    x + 12, y + 5, module.isEnabled() ? TEXT.getRGB() : TEXT_DIM.getRGB());
            // Enabled indicator dot.
            RenderUtils.drawFilledCircle(x + width - 14, y + 9, 2, module.isEnabled() ? ACCENT.getRGB() : TEXT_DIM.getRGB());
            y += ROW_H + 2;
        }
    }

    private void drawSettingsPanel(int x, int top, int mouseX, int mouseY, int height) {
        drawRoundedRect(x, top, SETTINGS_W, height, 8, PANEL_BG.getRGB());
        mc.fontRendererObj.drawStringWithShadow(selectedModule.getDisplayName(),
                x + 12, top + 10, 0xFFFFFFFF);
        if (selectedModule.getDescription() != null && !selectedModule.getDescription().isEmpty()) {
            mc.fontRendererObj.drawString(selectedModule.getDescription(),
                    x + 12, top + 22, TEXT_DIM.getRGB());
        }

        final List<Setting> settings = new ArrayList<>();
        for (Setting setting : Manager.getSettingsByMod(selectedModule)) {
            if (setting.getSupplier() == null || setting.getSupplier().get()) {
                settings.add(setting);
            }
        }

        final int listTop = top + 40;
        final int listHeight = height - 40;
        final int contentHeight = settings.size() * 25;

        // Clamp the settings scroll so the last row can always be reached.
        final int maxScroll = Math.max(0, contentHeight - listHeight);
        settingsScroll = Math.max(0, Math.min(settingsScroll, maxScroll));

        // Clip the list to the panel body: there are more settings than fit on screen.
        beginScissor(x, listTop, SETTINGS_W, listHeight);
        int y = listTop - settingsScroll;
        for (Setting setting : settings) {
            setting.setX(x + 14);
            setting.setY(y);
            setting.setWidthm(x + SETTINGS_W - 14);
            setting.drawScreen(mouseX, mouseY);
            y += 25;
        }
        endScissor();

        // Scrollbar.
        if (maxScroll > 0) {
            final float trackH = listHeight - 4;
            final float thumbH = Math.max(12.0F, trackH * listHeight / (float) contentHeight);
            final float thumbY = listTop + 2 + (trackH - thumbH) * (settingsScroll / (float) maxScroll);
            drawRoundedRect(x + SETTINGS_W - 6, listTop + 2, 3, trackH, 1.5F, 0x33FFFFFF);
            drawRoundedRect(x + SETTINGS_W - 6, thumbY, 3, thumbH, 1.5F, ACCENT.getRGB());
        }
    }

    /**
     * Enables a GL scissor rectangle given in scaled GUI coordinates.
     * GL works in physical pixels with the origin at the bottom-left, so the
     * y axis has to be flipped.
     */
    private void beginScissor(float x, float y, float w, float h) {
        final ScaledResolution sr = new ScaledResolution(mc);
        final int scale = sr.getScaleFactor();
        final int sx = (int) (x * scale);
        final int sy = (int) (y * scale);
        final int sw = (int) (w * scale);
        final int sh = (int) (h * scale);

        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(sx, mc.displayHeight - sy - sh, Math.max(0, sw), Math.max(0, sh));
    }

    private void endScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    /** Current window width; the settings column only counts while a module is selected. */
    private int effectiveWidth() {
        return SIDEBAR_W + MODULE_W + (selectedModule != null ? SETTINGS_W : 0);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        // Header drag.
        if (isHovered(mouseX, mouseY, windowX, windowY, effectiveWidth(), HEADER_H)) {
            dragX = windowX - mouseX;
            dragY = windowY - mouseY;
            dragging = true;
        }

        // Categories.
        int y = windowY + HEADER_H + 8;
        for (EnumModuleType type : EnumModuleType.values()) {
            if (isHovered(mouseX, mouseY, windowX + 4, y, SIDEBAR_W - 8, ROW_H)) {
                selectedCategory = type;
                selectedModule = null;
                scroll = 0;
                settingsScroll = 0;
            }
            y += ROW_H + 2;
        }

        // Modules.
        final int moduleX = windowX + SIDEBAR_W;
        final List<AbstractModule> modules =
                novoline.getModuleManager().getModuleListByCategory(selectedCategory);
        int my = moduleY() + 8 - scroll;
        for (AbstractModule module : modules) {
            if (isHovered(mouseX, mouseY, moduleX + 4, my, MODULE_W - 8, ROW_H)) {
                if (mouseButton == 0) {
                    module.toggle();
                } else if (mouseButton == 1) {
                    selectedModule = module;
                    settingsScroll = 0;
                }
            }
            my += ROW_H + 2;
        }

        // Settings interactions.
        if (selectedModule != null) {
            for (Setting setting : Manager.getSettingsByMod(selectedModule)) {
                if (setting.getSupplier() != null && !setting.getSupplier().get()) continue;
                setting.mouseClicked(mouseX, mouseY, mouseButton);
            }
        }

        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        dragging = false;
        if (selectedModule != null) {
            for (Setting setting : Manager.getSettingsByMod(selectedModule)) {
                setting.mouseReleased(mouseX, mouseY, state);
            }
        }
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (selectedModule != null) {
            for (Setting setting : Manager.getSettingsByMod(selectedModule)) {
                setting.keyTyped(typedChar, keyCode);
            }
        }
        if (keyCode == Keyboard.KEY_ESCAPE || keyCode == Keyboard.KEY_RSHIFT) {
            mc.displayGuiScreen(null);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        final int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }

        // Scroll the settings list when the cursor is over it, else the module list.
        final int mx = Mouse.getEventX() * this.width / mc.displayWidth;
        final int my = this.height - Mouse.getEventY() * this.height / mc.displayHeight - 1;

        if (selectedModule != null
                && isHovered(mx, my, windowX + SIDEBAR_W + MODULE_W, windowY + HEADER_H, SETTINGS_W, windowH - HEADER_H)) {
            settingsScroll -= Integer.signum(wheel) * 15;
            settingsScroll = Math.max(0, settingsScroll);
        } else {
            scroll -= Integer.signum(wheel) * 15;
            scroll = Math.max(0, scroll);
        }
    }

    private static boolean isHovered(int mouseX, int mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    private static String formatCategory(EnumModuleType type) {
        final String s = type.name().toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

}
