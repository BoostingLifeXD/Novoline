package cc.novoline.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.OpenGLException;

import java.awt.*;

import static org.lwjgl.opengl.GL11.*;

public final class OpenGLUtil {

    private static ShaderGroup blurShader;
    private static Framebuffer blurShaderFramebuffer;

    private static final Object MUTEX = new Object();

    private static int lastDisplayWidth, lastDisplayHeight;

    public static void blurScissor(int right, int top, int left, int down, boolean overlay) {
        Minecraft mc = Minecraft.getInstance();
        if (!canRenderBlur(mc) || right >= left || top >= down) {
            return;
        }
        glEnable(GL_SCISSOR_TEST);
        scaledScissor(right, top, left, down);

        glPushMatrix();
        blurShaderFramebuffer.framebufferRenderExt(mc.displayWidth, mc.displayHeight, true);
        glPopMatrix();

        if (overlay) {
            mc.entityRenderer.setupOverlayRendering();
        }

        GlStateManager.enableDepth();

        glDisable(GL_SCISSOR_TEST);
    }

    public static void blurFully(boolean overlay) {
        Minecraft mc = Minecraft.getInstance();
        if (!canRenderBlur(mc)) {
            return;
        }
        mc.getFramebuffer().unbindFramebuffer();
        blurShaderFramebuffer.bindFramebuffer(true);
        mc.getFramebuffer().framebufferRenderExt(mc.displayWidth, mc.displayHeight, true);

        if (OpenGlHelper.shadersSupported && blurShader != null) {
            final int previousMatrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
            GlStateManager.matrixMode(GL_TEXTURE);
            GlStateManager.pushMatrix();
            try {
                GlStateManager.loadIdentity();
                blurShader.loadShaderGroup(mc.timer.renderPartialTicks);
            } finally {
                GlStateManager.popMatrix();
                GlStateManager.matrixMode(previousMatrixMode);
            }
        }

        blurShaderFramebuffer.unbindFramebuffer();
        mc.getFramebuffer().bindFramebuffer(true);

        if (overlay) {
            mc.entityRenderer.setupOverlayRendering();
        }
    }

    public static void bindShader() {
        Minecraft mc = Minecraft.getInstance();
        if (!usesBlurScale(mc) || mc.displayWidth <= 0 || mc.displayHeight <= 0) {
            return;
        }

        synchronized (MUTEX) {
            if (!OpenGlHelper.isFramebufferEnabled()) {
                throw new OpenGLException("Framebuffer is not supported");
            }
            if (canRenderBlur(mc)) return;

            int width = mc.displayWidth;
            int height = mc.displayHeight;
            Framebuffer framebuffer = null;
            ShaderGroup shader = null;
            try {
                framebuffer = new Framebuffer(width, height, false);
                framebuffer.setFramebufferColor(0.0f, 0.0f, 0.0f, 0.0f);
                shader = new ShaderGroup(mc.getTextureManager(), mc.getResourceManager(), framebuffer, new ResourceLocation("shaders/post/blur.json"));
                shader.createBindFramebuffers(width, height);
            } catch (Exception ex) {
                if (shader != null) shader.deleteShaderGroup();
                if (framebuffer != null) framebuffer.deleteFramebuffer();
                throw new OpenGLException("Failed to create a shader object", ex);
            }

            if (blurShader != null) blurShader.deleteShaderGroup();
            if (blurShaderFramebuffer != null) blurShaderFramebuffer.deleteFramebuffer();
            blurShader = shader;
            blurShaderFramebuffer = framebuffer;
            lastDisplayWidth = width;
            lastDisplayHeight = height;
        }
    }

    private static boolean usesBlurScale(Minecraft mc) {
        return mc != null && mc.gameSettings != null && mc.gameSettings.guiScale == 2;
    }

    private static boolean canRenderBlur(Minecraft mc) {
        return usesBlurScale(mc) && blurShader != null && blurShaderFramebuffer != null
                && mc.displayWidth == lastDisplayWidth && mc.displayHeight == lastDisplayHeight
                && OpenGlHelper.isFramebufferEnabled();
    }

    public static void scaledScissor(int right, int top, int left, int down) {
        Minecraft mc = Minecraft.getInstance();
        if (!usesBlurScale(mc)) {
            return;
        }
        int scale = new ScaledResolution(mc).getScaleFactor();
        int x0 = clipToDisplay(right, scale, mc.displayWidth);
        int x1 = clipToDisplay(left, scale, mc.displayWidth);
        int y0 = clipToDisplay(top, scale, mc.displayHeight);
        int y1 = clipToDisplay(down, scale, mc.displayHeight);
        GL11.glScissor(x0, mc.displayHeight - y1, Math.max(0, x1 - x0), Math.max(0, y1 - y0));
    }

    private static int clipToDisplay(int coordinate, int scale, int limit) {
        return (int) Math.max(0, Math.min(limit, (long) coordinate * scale));
    }

    public static int interpolateColor(Color color1, Color color2, float fraction) {
        if (Float.isNaN(fraction) || fraction <= 0.0f) return color1.getRGB();
        if (fraction >= 1.0f) return color2.getRGB();
        int red = (int) (color1.getRed() + (color2.getRed() - color1.getRed()) * fraction);
        int green = (int) (color1.getGreen() + (color2.getGreen() - color1.getGreen()) * fraction);
        int blue = (int) (color1.getBlue() + (color2.getBlue() - color1.getBlue()) * fraction);
        int alpha = (int) (color1.getAlpha() + (color2.getAlpha() - color1.getAlpha()) * fraction);
        return ColorUtils.getColor(red, green, blue, alpha);
    }

    private OpenGLUtil() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
