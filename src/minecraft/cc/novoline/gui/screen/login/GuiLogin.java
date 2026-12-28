package cc.novoline.gui.screen.login;

import cc.novoline.Initializer;
import cc.novoline.Novoline;
import cc.novoline.gui.button.HydraButton;
import cc.novoline.gui.screen.login.textbox.UIDField;
import cc.novoline.utils.RenderUtils;
import cc.novoline.yuxiangll.BackGround.BackGround;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.awt.*;
import java.io.*;
import java.util.Objects;

import static cc.novoline.Novoline.getLocalUsername;


public class GuiLogin extends GuiScreen {

    private String status;


    private long ticks;
    private boolean launched = true;
    private boolean authenticated = false;
    private boolean darkTheme = false;
    private boolean falseError;
    /** True while the HTTP verify request for the current attempt is in flight. */
    private boolean loggingIn;
    /** Set once {@link Initializer#onProtection(String)} has been invoked for this login. */
    private boolean protectionStarted;
    /** Minimum gap between two login attempts (ms), so failures cannot spam the server. */
    private static final long LOGIN_COOLDOWN_MS = 1500L;
    private long lastAttemptAt;
    private String token = null;
    private float fraction;
    public int alpha = 0;

    private BackGround backgroundShader;
    private long initTime = System.currentTimeMillis(); // Initialize as a failsafe

    private final Color blackish = new Color(20, 23, 26);
    private final Color black = new Color(40, 46, 51);
    private final Color blueish = new Color(0, 150, 135);
    private final Color blue = new Color(0xFF2B71B1);
    private final String path = Novoline.getInstance().getPathString() + "theme.txt";

    public GuiLogin() {
        status = "Idle";
    }

    @Override
    public void initGui() {
        Display.setTitle("Novoline - GuiLogin");
        initTime = System.currentTimeMillis();
        try {
            backgroundShader = new BackGround("/assets/minecraft/background/mainmenu.fsh");
        } catch (IOException var9) {
            throw new IllegalStateException("Failed to load backgound shader", var9);
        }

        buttonList.add(button);
        nameField = new UIDField(2, mc.fontRendererObj, (int) hWidth - 70, (int) hHeight - 70, 140, 30, "Username");
        field = new UIDField(1, mc.fontRendererObj, (int) hWidth - 70, (int) hHeight - 35, 140, 30, "User-ID");
        alpha = 100;
        darkTheme = true;
        super.initGui();
    }

    private float hHeight = 540;
    private float hWidth = 960;
    private float errorBoxHeight = 0;

    HydraButton button = new HydraButton(0, (int) hWidth - 70, (int) (hHeight + 5), 140, 30, "Log In");
    UIDField field;
    UIDField nameField;

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {

        ScaledResolution sr1 = new ScaledResolution(this.mc);
        GlStateManager.disableCull();
        this.backgroundShader.useShader((int) (sr1.getScaledWidth() * 2.0f), (int) (sr1.getScaledHeight() * 2.0f), (float) mouseX, (float) mouseY, (float) (System.currentTimeMillis() - initTime) / 1000.0F);
        GL11.glBegin(7);
        GL11.glVertex2f(-1.0F, -1F);
        GL11.glVertex2f(-1.0F, 1.0F);
        GL11.glVertex2f(1.0F, 1.0F);
        GL11.glVertex2f(1.0F, -1.0F);
        GL11.glEnd();
        GL20.glUseProgram(0);

        ScaledResolution scaledResolution = new ScaledResolution(mc);
        int scaledWidthScaled = scaledResolution.getScaledWidth();
        int scaledHeightScaled = scaledResolution.getScaledHeight();

        if (launched && darkTheme && fraction != 1.0049993F) {
            fraction = 1.0049993F;
        }

        if (darkTheme && fraction < 1) {
            fraction += 0.015;
        } else if (!darkTheme && fraction > 0) {
            fraction -= 0.015;
        }

        if (mouseX <= 20 && mouseY <= 20 && alpha < 255) {
            alpha++;
        } else if (alpha > 100) {
            alpha--;
        }

        Color whiteish = new Color(0xFFF4F5F8);
        Color white = Color.WHITE;
        Color shitGray = new Color(150, 150, 150);

        button.setColor(interpolateColor(
                button.hovered(mouseX, mouseY) ? blue.brighter() : blue,
                button.hovered(mouseX, mouseY) ? blueish.brighter() : blueish,
                fraction));
        field.setColor(interpolateColor(white, black, fraction));
        field.setTextColor(interpolateColor(shitGray, white, fraction));
        nameField.setColor(interpolateColor(white, black, fraction));
        nameField.setTextColor(interpolateColor(shitGray, white, fraction));

        button.updateCoordinates(hWidth - 70, hHeight + 5);
        field.updateCoordinates(hWidth - 70, hHeight - 35);
        nameField.updateCoordinates(hWidth - 70, hHeight - 70);


        hHeight = hHeight + (scaledHeightScaled / 2 - hHeight) * 0.02f;
        hWidth = scaledWidthScaled / 2;
        Gui.drawRect(0, 0, scaledWidthScaled, scaledHeightScaled, new Color(0,0,0,150).getRGB());

        RenderUtils.drawBorderedRect(hWidth - 90, hHeight - 90, hWidth + 90, hHeight + 55, 0.3f, new Color(0,0,0,80).getRGB(),
                new Color(0,0,0,50).getRGB());

        // LOGO
        drawCenteredStringTop("NOVOLINE", hWidth, hHeight - 90, interpolateColor(blue, blueish, fraction));
        //fontRendererObj.drawString("L", (int) (hWidth - 72), (int) (hHeight - 90), interpolateColor(blue, blueish, fraction));


        // LOG IN BUTTON
        button.drawButton(mc, mouseX, mouseY);

        //STATUS
        if (status.startsWith("Idle") || status.startsWith("Initializing") || status.startsWith("Logging")) {
            drawCenteredStringTop(status, hWidth, hHeight + 45, interpolateColor(new Color(150, 150, 150), white, fraction));
            errorBoxHeight = 0;
        } else {
            int statusWidth = fontRendererObj.getStringWidth(status);
            if (status.equals("Success")) {
                errorBoxHeight = errorBoxHeight + (10 - errorBoxHeight) * 0.01f;
                RenderUtils.drawBorderedRect(hWidth - statusWidth / 2 - 10, errorBoxHeight, hWidth + statusWidth / 2 + 10, errorBoxHeight + 12, 1f, new Color(170, 253, 126).getRGB(), interpolateColor(new Color(232, 255, 213), new Color(232, 255, 213).darker().darker(), fraction));
                drawCenteredStringTop(status, hWidth, errorBoxHeight + 7 - fontRendererObj.getHeight() / 2, new Color(201, 255, 167).darker().getRGB());
            } else {
                errorBoxHeight = errorBoxHeight + (10 - errorBoxHeight) * 0.01f;
                RenderUtils.drawBorderedRect(hWidth - statusWidth / 2 - 10, errorBoxHeight, hWidth + statusWidth / 2 + 10, errorBoxHeight + 12, 1f, 0xFFF5DAE1, interpolateColor(new Color(0xFFF8E5E8), new Color(0xFFF8E5E8).darker().darker(), fraction));
                drawCenteredStringTop(status, hWidth, errorBoxHeight + 7 - fontRendererObj.getHeight() / 2, 0XFFEB6E85);
            }
        }

        // USERNAME TEXTBOX
        nameField.drawTextBox();

        // UID TEXTBOX
        field.drawTextBox();

        // CREDITS
        String credits = "made by BoostingLife";
        drawCenteredStringTop(credits, hWidth, scaledHeightScaled - fontRendererObj.getHeight() - 4, new Color(150, 150, 150).getRGB());

        if (authenticated) {
            this.status = "Success";
            if (!protectionStarted && System.currentTimeMillis() - ticks > 250) {
                protectionStarted = true;
                try {
                    Initializer.getInstance().onProtection(token);
                    mc.displayGuiScreen(new GuiMainMenu());
                } catch (Throwable t) {
                    // Do not retry every frame (that spams login attempts); show the error
                    // and let the user press Log In again after the cooldown.
                    t.printStackTrace();
                    authenticated = false;
                    protectionStarted = false;
                    falseError = true;
                    loggingIn = false;
                    button.enabled = true;
                    lastAttemptAt = System.currentTimeMillis();
                    status = "Login failed. Please try again later.";
                }
            }
        }

        if (falseError) {
            // Previously this called mouseClicked() at the screen centre to restore
            // focus, but that point lands on the Log In button, which re-triggered
            // actionPerformed every frame after a failed login (login spam).
            // Restore focus directly instead and never synthesise a button click.
            nameField.setFocused(true);
            field.setFocused(false);

            falseError = false;
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    /** Draws vanilla text horizontally centered on {@code centerX}. */
    private void drawCenteredStringTop(String text, float centerX, float y, int color) {
        fontRendererObj.drawString(text, (int) (centerX - fontRendererObj.getStringWidth(text) / 2.0f), (int) y, color);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (nameField.isFocused() && isNameKey(typedChar, keyCode)) {
            String previous = nameField.getText();
            nameField.textboxKeyTyped(typedChar, keyCode);
            if (!previous.equals(nameField.getText())) {
                resetLoginMessage();
            }
        }

        if (field.isFocused() && isUidKey(typedChar, keyCode)) {
            String previous = field.getText();
            field.textboxKeyTyped(typedChar, keyCode);
            if (!previous.equals(field.getText())) {
                resetLoginMessage();
            }
        }

        if (keyCode == 64) {
            mc.displayGuiScreen(this);
        }
    }

    /** Keys the Username field accepts: letters/digits/underscore, editing keys and Ctrl combos. */
    private boolean isNameKey(char typedChar, int keyCode) {
        return Character.isLetterOrDigit(typedChar) || typedChar == '_' || isEditKey(keyCode);
    }

    /**
     * Keys the UID field accepts: digits (top row or numpad), editing keys and
     * Ctrl combos. The digit check uses the typed character so the numpad
     * (keyCode 71..82) works just like the top-row keys.
     */
    private boolean isUidKey(char typedChar, int keyCode) {
        return Character.isDigit(typedChar) || isEditKey(keyCode);
    }

    /** Editing keys that every text box should get (backspace, delete, arrows, home/end, Ctrl combos). */
    private boolean isEditKey(int keyCode) {
        if (keyCode == 14 || keyCode == 211 || keyCode == 203 || keyCode == 205
                || keyCode == 199 || keyCode == 207 || keyCode == 201 || keyCode == 209) {
            return true; // backspace, delete, left, right, home, end, up, down
        }

        // Ctrl+A / C / V / X
        return isCtrlKeyDown();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        nameField.mouseClicked(mouseX, mouseY, mouseButton);
        field.mouseClicked(mouseX, mouseY, mouseButton);

        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 0) {
            // 防刷屏：验证中 / 成功后 / 失败冷却中都不再发起新的登录
            if (loggingIn || authenticated) {
                button.enabled = false;
                return;
            }

            if (System.currentTimeMillis() - lastAttemptAt < LOGIN_COOLDOWN_MS) {
                button.enabled = true;
                return;
            }

            button.enabled = false;
            resetLoginMessage();

            final String username = nameField.getText().trim();
            final String uid = field.getText().trim();

            if (username.isEmpty()) {
                falseError = true;
                status = "Please enter your username.";
                button.enabled = true;
            } else if (uid.isEmpty()) {
                falseError = true;
                status = "Please enter your UID.";
                button.enabled = true;
            } else {
                status = "Logging in";
                loggingIn = true;
                lastAttemptAt = System.currentTimeMillis();

                // 验证走 HTTP（内网验证服务），放到后台线程避免卡住界面
                final Thread thread = new Thread(() -> {
                    boolean valid = false;

                    try {
                        valid = Novoline.isValidUser(username, uid);
                    } catch (Exception ignored) {
                        // Treat an unexpected verification failure like a rejected login.
                    }

                    final boolean loginValid = valid;
                    Minecraft.getInstance().addScheduledTask(() -> {
                        loggingIn = false;
                        button.enabled = true;

                        if (loginValid) {
                            Novoline.setLoggedInUser(username, uid);
                            cc.novoline.auth.UserRoster.refreshNow();
                            authenticated = true;
                            protectionStarted = false;
                            ticks = System.currentTimeMillis();
                            status = "Logging in";
                        } else {
                            falseError = true;
                            status = "An error occurred while logging in. Contact the admins.";
                        }
                    });
                }, "novoline-auth");

                thread.setDaemon(true);
                thread.start();
            }

            mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("random.orb"), -1F));
            return;
        }

        super.actionPerformed(button);
    }

    private void resetLoginMessage() {
        falseError = false;

        if (!loggingIn && !authenticated) {
            status = "Idle";
        }
    }

    private int interpolateColor(Color color1, Color color2, float fraction) {
        int red = (int) (color1.getRed() + (color2.getRed() - color1.getRed()) * fraction);
        int green = (int) (color1.getGreen() + (color2.getGreen() - color1.getGreen()) * fraction);
        int blue = (int) (color1.getBlue() + (color2.getBlue() - color1.getBlue()) * fraction);
        int alpha = (int) (color1.getAlpha() + (color2.getAlpha() - color1.getAlpha()) * fraction);
        try {
            return new Color(red, green, blue, alpha).getRGB();
        } catch (Exception ex) {
            return new Color(255,255,255).getRGB();
        }
    }
}
