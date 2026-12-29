package cc.novoline.gui.screen.login;

import cc.novoline.Initializer;
import cc.novoline.Novoline;
import cc.novoline.auth.UserRoster;
import cc.novoline.gui.button.HydraButton;
import cc.novoline.gui.screen.login.textbox.UIDField;
import cc.novoline.utils.RenderUtils;
import cc.novoline.yuxiangll.BackGround.BackGround;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.awt.Color;
import java.io.IOException;

public class GuiLogin extends GuiScreen {

    private static final int CONTROL_WIDTH = 140;
    private static final int CONTROL_HEIGHT = 30;
    private static final int GAP = 5;
    private static final int PADDING = 20;
    private static final int ACCENT = 0xFF009687;
    private static final int HOVER_ACCENT = new Color(ACCENT).brighter().getRGB();
    private static final long LOGIN_COOLDOWN_MS = 1500L;
    private static final long SUCCESS_DELAY_MS = 250L;

    private BackGround backgroundShader;
    private long initTime;
    private UIDField nameField;
    private UIDField uidField;
    private HydraButton loginButton;
    private String errorMessage;
    private float bannerY;
    private final LoginAttemptGate attemptGate = new LoginAttemptGate(LOGIN_COOLDOWN_MS);
    private long authenticatedAt;
    private Thread loginThread;

    @Override
    public void initGui() {
        Display.setTitle("Novoline - GuiLogin");
        if (backgroundShader == null) {
            initTime = System.currentTimeMillis();
            try {
                backgroundShader = new BackGround("/assets/minecraft/background/mainmenu.fsh");
            } catch (IOException e) {
                throw new IllegalStateException("Failed to load background shader", e);
            }
        }

        int left = width / 2 - CONTROL_WIDTH / 2;
        int uidY = height / 2 - CONTROL_HEIGHT - GAP;
        int nameY = uidY - CONTROL_HEIGHT - GAP;
        if (nameField == null) {
            nameField = new UIDField(2, fontRendererObj, left, nameY, CONTROL_WIDTH, CONTROL_HEIGHT, "Username");
            uidField = new UIDField(1, fontRendererObj, left, uidY, CONTROL_WIDTH, CONTROL_HEIGHT, "User-ID");
            // Validate the entire value so typing and pasting follow the same rules.
            nameField.func_175205_a(value -> value.chars().allMatch(c -> Character.isLetterOrDigit(c) || c == '_'));
            uidField.func_175205_a(value -> value.chars().allMatch(Character::isDigit));
            focus(nameField);
        } else {
            nameField.updateCoordinates(left, nameY);
            uidField.updateCoordinates(left, uidY);
        }

        loginButton = new HydraButton(0, left, height / 2 + GAP, CONTROL_WIDTH, CONTROL_HEIGHT, "Log In");
        loginButton.enabled = loginThread == null && authenticatedAt == 0;
        buttonList.add(loginButton);
        Keyboard.enableRepeatEvents(true);
    }

    @Override
    public void onGuiClosed() {
        if (backgroundShader != null) {
            backgroundShader.delete();
            backgroundShader = null;
        }
        Keyboard.enableRepeatEvents(false);
        loginThread = null;
        attemptGate.close();
        authenticatedAt = 0;
        super.onGuiClosed();
    }

    @Override
    public void updateScreen() {
        nameField.updateCursorCounter();
        uidField.updateCursorCounter();

        if (authenticatedAt != 0 && System.currentTimeMillis() - authenticatedAt >= SUCCESS_DELAY_MS) {
            authenticatedAt = 0;
            try {
                // The initializer opens the main menu on success.
                Initializer.getInstance().onProtection(null);
            } catch (RuntimeException e) {
                showError("Login failed. Please try again later.", nameField);
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        GlStateManager.disableCull();
        backgroundShader.useShader(mc.displayWidth, mc.displayHeight, mouseX, mouseY,
                (System.currentTimeMillis() - initTime) / 1000.0F);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(-1.0F, -1.0F);
        GL11.glVertex2f(-1.0F, 1.0F);
        GL11.glVertex2f(1.0F, 1.0F);
        GL11.glVertex2f(1.0F, -1.0F);
        GL11.glEnd();
        GL20.glUseProgram(0);

        int centerX = width / 2;
        int halfWidth = CONTROL_WIDTH / 2 + PADDING;
        int top = (int) nameField.yPosition - PADDING;
        int bottom = (int) loginButton.yPosition + CONTROL_HEIGHT + PADDING;
        Gui.drawRect(0, 0, width, height, 0x96000000);
        RenderUtils.drawBorderedRect(centerX - halfWidth, top, centerX + halfWidth, bottom,
                0.3f, 0x50000000, 0x32000000);
        drawCenteredStringTop("NOVOLINE", top, ACCENT);

        // GuiScreen skips the Log In button in its draw loop.
        loginButton.setColor(loginButton.hovered(mouseX, mouseY) ? HOVER_ACCENT : ACCENT);
        loginButton.drawButton(mc, mouseX, mouseY);
        drawStatus(bottom - PADDING / 2);
        nameField.drawTextBox();
        uidField.drawTextBox();
        drawCenteredStringTop("made by BoostingLife", height - fontRendererObj.getHeight() - 4, 0xFF969696);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawStatus(int y) {
        boolean success = authenticatedAt != 0;
        if (!success && errorMessage == null) {
            drawCenteredStringTop(loginThread == null ? "Idle" : "Logging in", y, 0xFFFFFFFF);
            bannerY = 0;
            return;
        }

        String message = success ? "Success" : errorMessage;
        int halfWidth = fontRendererObj.getStringWidth(message) / 2 + 10;
        bannerY += (10 - bannerY) * 0.01f;
        RenderUtils.drawBorderedRect(width / 2 - halfWidth, bannerY, width / 2 + halfWidth, bannerY + 12,
                1f, success ? 0xFFAAFD7E : 0xFFF5DAE1, success ? 0xFF717C68 : 0xFF797071);
        drawCenteredStringTop(message, (int) bannerY + 7 - fontRendererObj.getHeight() / 2,
                success ? 0xFF8CB274 : 0xFFEB6E85);
    }

    private void drawCenteredStringTop(String text, int y, int color) {
        fontRendererObj.drawString(text, (int) (width / 2 - fontRendererObj.getStringWidth(text) / 2.0f), y, color);
    }

    private void focus(UIDField field) {
        nameField.setFocused(field == nameField);
        uidField.setFocused(field == uidField);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (!loginButton.enabled) {
            return;
        }

        if (keyCode == Keyboard.KEY_TAB) {
            if (!Keyboard.isRepeatEvent()) {
                focus(nameField.isFocused() ? uidField : nameField);
            }
        } else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            if (!Keyboard.isRepeatEvent()) {
                actionPerformed(loginButton);
            }
        } else {
            UIDField field = nameField.isFocused() ? nameField : uidField;
            String previous = field.getText();
            field.textboxKeyTyped(typedChar, keyCode);
            if (!previous.equals(field.getText())) {
                errorMessage = null;
            }
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        nameField.mouseClicked(mouseX, mouseY, mouseButton);
        uidField.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button != loginButton) {
            super.actionPerformed(button);
            return;
        }
        if (!loginButton.enabled || !attemptGate.canStart(System.currentTimeMillis())) {
            return;
        }

        String username = nameField.getText();
        String uid = uidField.getText();
        if (username.isEmpty()) {
            showError("Please enter your username.", nameField);
        } else if (uid.isEmpty()) {
            showError("Please enter your UID.", uidField);
        } else {
            errorMessage = null;
            loginButton.enabled = false;
            Minecraft client = mc;
            Thread attempt = new Thread(() -> verifyLogin(client, username, uid), "novoline-auth");
            if (!attemptGate.begin(attempt, System.currentTimeMillis())) {
                loginButton.enabled = true;
                return;
            }
            loginThread = attempt;
            loginThread.setDaemon(true);
            loginThread.start();
        }

        mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("random.orb"), -1F));
    }

    private void verifyLogin(Minecraft client, String username, String uid) {
        Thread attempt = Thread.currentThread();
        boolean valid = false;
        try {
            valid = Novoline.isValidUser(username, uid);
        } catch (Exception ignored) {
            // Treat a verification failure like a rejected login.
        }

        boolean loginValid = valid;
        client.addScheduledTask(() -> {
            // A resize keeps the attempt alive, but closing or reopening the screen invalidates it.
            if (client.currentScreen != this || loginThread != attempt
                    || !attemptGate.complete(attempt, true)) {
                return;
            }
            loginThread = null;
            if (loginValid) {
                Novoline.setLoggedInUser(username, uid);
                UserRoster.refreshNow();
                authenticatedAt = System.currentTimeMillis();
            } else {
                showError("An error occurred while logging in. Contact the admins.", nameField);
            }
        });
    }

    private void showError(String message, UIDField field) {
        errorMessage = message;
        loginButton.enabled = true;
        focus(field);
    }
}
