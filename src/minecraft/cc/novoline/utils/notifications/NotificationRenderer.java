package cc.novoline.utils.notifications;

import cc.novoline.Novoline;
import cc.novoline.utils.fonts.impl.Fonts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GLContext;

import java.awt.*;

public final class NotificationRenderer {

    private static final int RED = new Color(255, 80, 80).getRGB();
    private static final int GREEN = new Color(135, 227, 49).getRGB();
    private static final int ORANGE = new Color(255, 215, 100).getRGB();
    private static final int WHITE = new Color(255, 255, 255).getRGB();

    private static final Minecraft mc = Minecraft.getInstance();

    public static void draw(ScaledResolution resolution) {
        NotificationManager manager = Novoline.getInstance().getNotificationManager();
        if (manager == null || manager.getNotifications().isEmpty()) return;
        manager.update();
        if (manager.getNotifications().isEmpty()) return;

        // The phone app is mirroring the notifications: keep updating (so the
        // data can be pushed) but don't draw them locally.
        if (cc.novoline.modules.misc.PhoneSync.isPhoneActive()) return;

        // Restore cached states through GlStateManager so its cache stays in sync with OpenGL.
        int texture = GlStateManager.getBoundTexture();
        boolean textured = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        int src = GL11.glGetInteger(GL11.GL_BLEND_SRC);
        int dst = GL11.glGetInteger(GL11.GL_BLEND_DST);
        boolean separate = GLContext.getCapabilities().OpenGL14 || OpenGlHelper.extBlendFuncSeparate;
        int srcAlpha = separate ? GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA) : src;
        int dstAlpha = separate ? GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA) : dst;
        GL11.glPushAttrib(GL11.GL_CURRENT_BIT | GL11.GL_HINT_BIT);
        try {
            drawNotifications(manager, resolution.getScaledWidthStatic(mc), resolution.getScaledHeightStatic(mc));
        } finally {
            GL11.glPopAttrib();
            GlStateManager.resetColor();
            GlStateManager.bindTexture(texture);
            GlStateManager.tryBlendFuncSeparate(src, dst, srcAlpha, dstAlpha);
            if (blend) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
            if (textured) GlStateManager.enableTexture2D(); else GlStateManager.disableTexture2D();
            if (alpha) GlStateManager.enableAlpha(); else GlStateManager.disableAlpha();
        }
    }

    private static void drawNotifications(NotificationManager manager, int screenWidth, int screenHeight) {
        for (Notification notification : manager.getNotifications()) {
            double x = notification.getX();
            double y = screenHeight - notification.getY();
            double left = screenWidth - x - (notification.getType() == NotificationType.ERROR ? 0 : 2);
            double elapsed = notification.getCount();
            int delay = notification.getDelay();

            // region notification-rendering
            String message = notification.getDisplayMessage(delay - (int) elapsed);
            Gui.drawRect(left, y, screenWidth, y + 24, new Color(0, 0, 0, 110).getRGB());
            mc.fontRendererObj.drawString(notification.getCallReason(), screenWidth - (float) x + 25, (float) y + 2, WHITE, true);
            mc.fontRendererObj.drawString(message, screenWidth - (float) x + 25, (float) y + 12.5F, new Color(200, 200, 200).getRGB(), true);
            //endregion

            //region icon-rendering
            switch (notification.getType()) {
                case ERROR:
                    Fonts.ICONFONT.ICONFONT_50.ICONFONT_50.drawString("I", (float) (screenWidth - x + 1.5), (float) y + 2, RED);
                    break;
                case WARNING:
                    Fonts.ICONFONT.ICONFONT_50.ICONFONT_50.drawString("J", (float) (screenWidth - x - 0.5f), (float) y + 2, ORANGE);
                    break;
                case SUCCESS:
                    Fonts.ICONFONT.ICONFONT_50.ICONFONT_50.drawString("H", (float) (screenWidth - x - 1), (float) y + 2, GREEN);
                    break;
                case INFO:
                    Fonts.ICONFONT.ICONFONT_50.ICONFONT_50.drawString("K", (int) (screenWidth - x), (float) y + 2, WHITE);
                    break;
                default:
                    throw new IllegalStateException("Unexpected value: " + notification.getType());
            }
            //endregion

            //region timebar-rendering
            double progress = delay == 0 ? 1.0 : elapsed / delay;
            Gui.drawRect(left, y + 23, left + (screenWidth - left) * progress, y + 24, getColorForType(notification.getType()));
            //endregion
        }

    }


    private static int getColorForType(NotificationType type) {
        switch (type) { // @off
            case SUCCESS:
                return GREEN;
            case ERROR:
                return RED;
            case WARNING:
                return ORANGE;
            case INFO:
                return WHITE;
        } // @on

        return 0;
    }
}

