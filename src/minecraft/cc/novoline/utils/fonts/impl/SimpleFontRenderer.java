package cc.novoline.utils.fonts.impl;

import cc.novoline.Novoline;
import cc.novoline.modules.misc.Streamer;
import cc.novoline.utils.fonts.api.FontRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;

/**z
 * @author gast
 * @since 2017/07/14
 */
@SuppressWarnings("MagicNumber")
final class SimpleFontRenderer implements FontRenderer {

    private static final int[] COLOR_CODES = setupMinecraftColorCodes();
    private static final String COLORS = "0123456789abcdefklmnor";
    private static final char COLOR_PREFIX = '\u00a7';

    private static final short CHARS = 256;
    private static final float IMG_SIZE = 512;
    private static final float CHAR_OFFSET = 0f;
    // SF_20 is drawn at the normal Minecraft GUI text size.
    private static final double BITMAP_BASE_SIZE = 20.0;

    private final CharData[] charData = new CharData[CHARS];
    private final CharData[] boldChars = new CharData[CHARS];
    private final CharData[] italicChars = new CharData[CHARS];
    private final CharData[] boldItalicChars = new CharData[CHARS];

    private Font awtFont;
    private boolean bitmap;
    private final double bitmapScale;
    private final boolean antiAlias = true;
    private final boolean fractionalMetrics = true;

    private DynamicTexture texturePlain;
    private DynamicTexture textureBold;
    private DynamicTexture textureItalic;
    private DynamicTexture textureItalicBold;
    private int fontHeight = -1;

    //region instantiating
    SimpleFontRenderer(Font awtFont, boolean bitmap) {
        this.awtFont = awtFont;
        this.bitmap = bitmap;
        this.bitmapScale = awtFont.getSize2D() / BITMAP_BASE_SIZE;
    }

    void reload(Font replacement, boolean bitmap) {
        this.bitmap = bitmap;
        if (replacement == null) return;
        awtFont = replacement.deriveFont(Font.PLAIN, awtFont.getSize2D());
        fontHeight = -1;
        if (texturePlain != null) {
            texturePlain.deleteGlTexture();
            textureBold.deleteGlTexture();
            textureItalic.deleteGlTexture();
            textureItalicBold.deleteGlTexture();
            texturePlain = textureBold = textureItalic = textureItalicBold = null;
        }
    }

    private DynamicTexture setupTexture(Font font, boolean antiAlias, boolean fractionalMetrics, CharData[] chars) {
        return new DynamicTexture(generateFontImage(font, antiAlias, fractionalMetrics, chars));
    }

    private BufferedImage generateFontImage(Font font, boolean antiAlias, boolean fractionalMetrics, CharData[] chars) {
        final int imgSize = (int) IMG_SIZE;
        BufferedImage bufferedImage = new BufferedImage(imgSize, imgSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = (Graphics2D) bufferedImage.getGraphics();

        graphics.setFont(font);
        graphics.setColor(new Color(255, 255, 255, 0));
        graphics.fillRect(0, 0, imgSize, imgSize);
        graphics.setColor(Color.WHITE);

        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        if (this.fractionalMetrics) {
            graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        } else {
            graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
        }

        FontMetrics fontMetrics = graphics.getFontMetrics();
        int charHeight = 0, positionX = 0, positionY = 1;

        for (int i = 0; i < chars.length; i++) {
            char ch = (char) i;
            CharData charData = new CharData();
            Rectangle2D dimensions = fontMetrics.getStringBounds(String.valueOf(ch), graphics);

            charData.width = dimensions.getBounds().width + 8;
            charData.height = dimensions.getBounds().height;

            if (positionX + charData.width >= imgSize) {
                positionX = 0;
                positionY += charHeight;
                charHeight = 0;
            }

            if (charData.height > charHeight) {
                charHeight = charData.height;
            }

            charData.storedX = positionX;
            charData.storedY = positionY;

            if (charData.height > fontHeight) {
                this.fontHeight = charData.height;
            }

            chars[i] = charData;

            graphics.drawString(String.valueOf(ch), positionX + 2, positionY + fontMetrics.getAscent());
            positionX += charData.width;
        }

        graphics.dispose();
        return bufferedImage;
    }

    private void ensureTextures() {
        if (texturePlain != null) return;
        this.texturePlain = setupTexture(awtFont, antiAlias, fractionalMetrics, charData);
        this.textureBold = setupTexture(awtFont.deriveFont(Font.BOLD), antiAlias, fractionalMetrics, boldChars);
        this.textureItalic = setupTexture(awtFont.deriveFont(Font.ITALIC), antiAlias, fractionalMetrics, italicChars);
        this.textureItalicBold = setupTexture(awtFont.deriveFont(Font.BOLD | Font.ITALIC), antiAlias, fractionalMetrics, boldItalicChars);
    }
    //endregion

    // A trailing section sign or one before an unknown code is a literal glyph.
    private static int formattingCodeAfter(CharSequence text, int prefixIndex) {
        if (prefixIndex + 1 >= text.length()) return -1;

        char code = text.charAt(prefixIndex + 1);
        if (code >= 'A' && code <= 'Z') code = Character.toLowerCase(code);
        return COLORS.indexOf(code);
    }

    @Override
    public float drawString(CharSequence text, double x, double y, int color, boolean dropShadow) {
        if (text == null) return 0;
        if (bitmap) {
            net.minecraft.client.gui.FontRenderer font = Minecraft.getInstance().fontRendererCrack;
            GlStateManager.pushMatrix();
            try {
                GlStateManager.scale(bitmapScale, bitmapScale, 1);
                int end = font.drawString(text.toString(), (float) (x / bitmapScale),
                        (float) (y / bitmapScale), color, dropShadow);
                return (float) (bitmapScale * end);
            } finally {
                GlStateManager.popMatrix();
            }
        }
        ensureTextures();
        if (dropShadow) {
            float shadowWidth = drawStringInternal(text, x + 0.5, y + 0.5, color, true);
            return Math.max(shadowWidth, drawStringInternal(text, x, y, color, false));
        } else {
            return drawStringInternal(text, x, y, color, false);
        }
    }

    @SuppressWarnings("OverlyComplexMethod")
    private float drawStringInternal(CharSequence text, double x, double y, int color, boolean shadow) {
        x -= 1;

        Minecraft mc = Minecraft.getInstance();
        Novoline novoline = Novoline.getInstance();

        if (mc.world != null) {
            if (novoline.getModuleManager().getModule(Streamer.class).isEnabled()) {
                Streamer streamer = novoline.getModuleManager().getModule(Streamer.class);

                for (String name : streamer.name_data) {
                    if (!name.isEmpty()) {
                        if (text.toString().contains(name)) {
                            if (name.equalsIgnoreCase(mc.player.getName())) {
                                if (streamer.isChangeYourName().get()) {
                                    text = text.toString().replace(name, streamer.getYourName().get().replace("&", "\u00A7"));
                                }

                            } else if (streamer.isHideOthers().get()) {
                                text = text.toString().replace(name, "Player");
                            }
                        }
                    }
                }
            }
        }

        if (color == 0x20FFFFFF) color = 0xFFFFFF;
        if ((color & 0xFC000000) == 0) color |= 0xFF000000;
        //endregion

        if (shadow) {
            color = (color & 0xFCFCFC) >> 2 | color & 0xFF000000;
        }

        CharData[] charData = this.charData;
        float alpha = (color >> 24 & 0xFF) / 255.0F;
        final boolean randomCase = false;

        x *= 2.0D;
        y = (y - 3.0D) * 2.0D;

        //region rendering
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_HINT_BIT);
        GL11.glPushMatrix();
        GlStateManager.scale(0.5D, 0.5D, 0.5D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, alpha);
        GlStateManager.color((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, alpha);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GlStateManager.bindTexture(texturePlain.getGlTextureId());

        GL11.glBindTexture(GL_TEXTURE_2D, texturePlain.getGlTextureId());
        GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);

        boolean underline = false;
        boolean strikethrough = false;
        boolean italic = false;
        boolean bold = false;

        for (int i = 0, size = text.length(); i < size; i++) {
            char character = text.charAt(i);
            int colorIndex = character == COLOR_PREFIX ? formattingCodeAfter(text, i) : -1;

            if (colorIndex >= 0) {
                if (colorIndex < 16) {
                    bold = false;
                    italic = false;
                    underline = false;
                    strikethrough = false;
                    GlStateManager.bindTexture(texturePlain.getGlTextureId());
                    charData = this.charData;

                    if (shadow) colorIndex += 16;

                    int colorCode = COLOR_CODES[colorIndex];
                    GlStateManager.color(
                            (colorCode >> 16 & 0xFF) / 255.0F,
                            (colorCode >> 8 & 0xFF) / 255.0F,
                            (colorCode & 0xFF) / 255.0F,
                            255);
                } else if (colorIndex == 17) {
                    bold = true;

                    if (italic) {
                        GlStateManager.bindTexture(textureItalicBold.getGlTextureId());
                        charData = boldItalicChars;
                    } else {
                        GlStateManager.bindTexture(textureBold.getGlTextureId());
                        charData = boldChars;
                    }
                } else if (colorIndex == 18) {
                    strikethrough = true;
                } else if (colorIndex == 19) {
                    underline = true;
                } else if (colorIndex == 20) {
                    italic = true;

                    if (bold) {
                        GlStateManager.bindTexture(textureItalicBold.getGlTextureId());
                        charData = boldItalicChars;
                    } else {
                        GlStateManager.bindTexture(textureItalic.getGlTextureId());
                        charData = italicChars;
                    }
                } else if (colorIndex == 21) {
                    bold = false;
                    italic = false;
                    underline = false;
                    strikethrough = false;

                    GlStateManager.color(
                            (color >> 16 & 0xFF) / 255.0F,
                            (color >> 8 & 0xFF) / 255.0F,
                            (color & 0xFF) / 255.0F,
                            255);
                    GlStateManager.bindTexture(texturePlain.getGlTextureId());

                    charData = this.charData;
                }

                //noinspection AssignmentToForLoopParameter
                i++;
            } else if (character < charData.length) {
                GL11.glBegin(GL11.GL_TRIANGLES);
                drawChar(charData, character, (float) x, (float) y);
                GL11.glEnd();

                if (strikethrough) {
                    drawLine(x,
                            y + charData[character].height / 2.0F,
                            x + charData[character].width - 8.0D,
                            y + charData[character].height / 2.0F,
                            1.0F);
                }

                if (underline) {
                    drawLine(x,
                            y + charData[character].height - 2.0D,
                            x + charData[character].width - 8.0D,
                            y + charData[character].height - 2.0D,
                            1.0F);
                }

                x += charData[character].width - (character == ' ' ? 8 : 9);
            }
        }

        GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glHint(GL11.GL_POLYGON_SMOOTH_HINT, GL11.GL_DONT_CARE);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
        //endregion

        return (float) x / 2.0F;
    }



    @Override
    public String trimStringToWidth(CharSequence text, int width, boolean reverse) {
        if (bitmap) {
            int unscaledWidth = (int) (width * BITMAP_BASE_SIZE / awtFont.getSize2D());
            return Minecraft.getInstance().fontRendererCrack.trimStringToWidth(text.toString(), unscaledWidth, reverse);
        }
        StringBuilder builder = new StringBuilder();

        float f = 0.0F;
        int i = reverse ? text.length() - 1 : 0;
        int j = reverse ? -1 : 1;
        boolean flag = false;
        boolean flag1 = false;

        for (int k = i; k >= 0 && k < text.length() && f < width; k += j) {
            char c0 = text.charAt(k);
            float f1 = stringWidth(String.valueOf(c0));

            if (flag) {
                flag = false;

                if (c0 != 'l' && c0 != 'L') {
                    if (c0 == 'r' || c0 == 'R') {
                        flag1 = false;
                    }
                } else {
                    flag1 = true;
                }
            } else if (f1 < 0.0F) {
                flag = true;
            } else {
                f += f1;
                if (flag1) ++f;
            }

            if (f > width) break;

            if (reverse) {
                builder.insert(0, c0);
            } else {
                builder.append(c0);
            }
        }

        return builder.toString();
    }

    @Override
    public int stringWidth(CharSequence text) {
        if (text == null) return 0;
        if (bitmap) {
            int width = Minecraft.getInstance().fontRendererCrack.getStringWidth(text.toString());
            return (int) Math.ceil(width * awtFont.getSize2D() / BITMAP_BASE_SIZE);
        }
        ensureTextures();

        Minecraft mc = Minecraft.getInstance();
        Novoline novoline = Novoline.getInstance();

        if (mc.world != null) {
            if (novoline.getModuleManager().getModule(Streamer.class).isEnabled()) {
                Streamer streamer = novoline.getModuleManager().getModule(Streamer.class);

                for (String name : streamer.name_data) {
                    if (!name.isEmpty()) {
                        if (text.toString().contains(name)) {
                            if (name.equalsIgnoreCase(mc.player.getName())) {
                                if (streamer.isChangeYourName().get()) {
                                    text = text.toString().replace(name, streamer.getYourName().get().replace("&", "\u00A7"));
                                }

                            } else if (streamer.isHideOthers().get()) {
                                text = text.toString().replace(name, "Player");
                            }
                        }
                    }
                }
            }
        }

        int width = 0;
        CharData[] currentData = charData;
        boolean bold = false;
        boolean italic = false;

        for (int i = 0, size = text.length(); i < size; i++) {
            char character = text.charAt(i);
            int colorIndex = character == COLOR_PREFIX ? formattingCodeAfter(text, i) : -1;

            if (colorIndex >= 0) {
                if (colorIndex < 16 || colorIndex == 21) { // color or reset
                    bold = false;
                    italic = false;
                    currentData = charData;
                } else if (colorIndex == 17) { // bold
                    bold = true;
                    if (italic) currentData = boldItalicChars;
                    else currentData = boldChars;
                } else if (colorIndex == 20) { // italic
                    italic = true;
                    if (bold) currentData = boldItalicChars;
                    else currentData = italicChars;
                }

                //noinspection AssignmentToForLoopParameter
                i++;
            } else if (character < currentData.length) {
                width += currentData[character].width - (character == ' ' ? 8 : 9);
            }
        }

        return width / 2;
    }

    @Override
    public float charWidth(char s) {
        if (bitmap) return (float) (bitmapScale * Minecraft.getInstance().fontRendererCrack.getCharWidth(s));
        if (s >= CHARS) return 0;
        ensureTextures();
        return (charData[s].width - 8) / 2;
    }

    public CharData[] getCharData() {
        ensureTextures();
        return charData;
    }

    //region shit
    private static int[] setupMinecraftColorCodes() {
        int[] colorCodes = new int[32];

        for (int i = 0; i < 32; i++) {
            int noClue = (i >> 3 & 0x1) * 85;
            int red = (i >> 2 & 0x1) * 170 + noClue;
            int green = (i >> 1 & 0x1) * 170 + noClue;
            int blue = (i & 0x1) * 170 + noClue;

            if (i == 6) {
                red += 85;
            }

            if (i >= 16) {
                red >>= 2; // divide by 4
                green >>= 2;
                blue >>= 2;
            }

            colorCodes[i] = (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
        }

        return colorCodes;
    }

    private static class CharData {

        private int width;
        private int height;
        private int storedX;
        private int storedY;

        private CharData() {
        }
    }

    //endregion
    //region rendering
    private static void drawChar(CharData[] chars, char c, float x, float y) {
        drawQuad(x, y, chars[c].width, chars[c].height, chars[c].storedX, chars[c].storedY, chars[c].width, chars[c].height);
    }

    private static void drawQuad(float x, float y, float width, float height, float srcX, float srcY, float srcWidth, float srcHeight) {
        float renderSRCX = srcX / IMG_SIZE;
        float renderSRCY = srcY / IMG_SIZE;
        float renderSRCWidth = srcWidth / IMG_SIZE;
        float renderSRCHeight = srcHeight / IMG_SIZE;


        GL11.glTexCoord2f(renderSRCX + renderSRCWidth, renderSRCY);
        GL11.glVertex2d(x + width, y);
        GL11.glTexCoord2f(renderSRCX, renderSRCY);
        GL11.glVertex2d(x, y);
        GL11.glTexCoord2f(renderSRCX, renderSRCY + renderSRCHeight);
        GL11.glVertex2d(x, y + height);
        GL11.glTexCoord2f(renderSRCX, renderSRCY + renderSRCHeight);
        GL11.glVertex2d(x, y + height);
        GL11.glTexCoord2f(renderSRCX + renderSRCWidth, renderSRCY + renderSRCHeight);
        GL11.glVertex2d(x + width, y + height);
        GL11.glTexCoord2f(renderSRCX + renderSRCWidth, renderSRCY);
        GL11.glVertex2d(x + width, y);
    }

    private static void drawLine(double x, double y, double x1, double y1, float width) {
        GL11.glDisable(GL_TEXTURE_2D);
        GL11.glLineWidth(width);
        GL11.glBegin(1);
        GL11.glVertex2d(x, y);
        GL11.glVertex2d(x1, y1);
        GL11.glEnd();
        GL11.glEnable(GL_TEXTURE_2D);
    }

    //endregion
    //region lombok
    @Override
    public String getName() {
        return bitmap ? "Minecraft" : awtFont.getFamily();
    }

    @Override
    public int getHeight() {
        if (bitmap) return (int) Math.round(bitmapScale * Minecraft.getInstance().fontRendererCrack.getHeight());
        ensureTextures();
        return (fontHeight - 8) / 2;
    }

    @Override
    public boolean isAntiAlias() {
        return antiAlias;
    }

    @Override
    public boolean isFractionalMetrics() {
        return fractionalMetrics;
    }
    //endregion
}
