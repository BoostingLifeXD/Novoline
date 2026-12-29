package cc.novoline.utils.fonts.impl;

import cc.novoline.utils.fonts.api.FontFamily;
import cc.novoline.utils.fonts.api.FontRenderer;
import cc.novoline.utils.fonts.api.FontType;
import net.minecraft.client.resources.FolderResourcePack;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.util.ResourceLocation;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Run from the repository root with src/minecraft on the classpath. No GL context needed. */
public final class FontReloadTest {
    private static final File ROOT = new File("src/minecraft");
    private static final String ASCII = "textures/font/ascii.png";
    private static final String SF = "novoline/fonts/SF.ttf";
    private final SimpleReloadableResourceManager resources = new SimpleReloadableResourceManager(null);
    private final SimpleFontManager fonts = SimpleFontManager.create();

    public static void main(String[] args) {
        new FontReloadTest().run();
        System.out.println("PASS bitmap selection, TrueType overrides, cached sizes and font restoration");
    }

    private void run() {
        reload(true);
        FontFamily family = fonts.fontFamily(FontType.SF);
        FontRenderer label = family.ofSize(18);
        FontRenderer icon = fonts.font(FontType.ICONFONT, 24);
        String original = label.getName();
        String iconName = icon.getName();
        String tahoma = fonts.font(FontType.FIXEDSYS, 18).getName();
        check(!original.equals(tahoma) && !original.equals("Minecraft"), "Distinct bundled fonts");

        IResourcePack ascii = pack(ASCII, ASCII);
        reload(true, ascii);
        check(fonts.useAsciiFont() && label.getName().equals("Minecraft"), "Standard pack font");
        FontRenderer title = family.ofSize(20);
        check(title.getName().equals("Minecraft"), "Size first requested after a reload");
        check(iconName.equals(icon.getName()), "Bitmap packs must preserve icon glyphs");

        reload(true, ascii, pack("textures/font/crack.png", ASCII));
        check(!fonts.useAsciiFont() && label.getName().equals("Minecraft"), "Explicit client bitmap");
        reload(true, pack("textures/font/ascii.properties", ASCII));
        check(fonts.useAsciiFont(), "Custom width properties");
        reload(true, pack("mcpatcher/font/ascii.png", ASCII));
        check(fonts.useAsciiFont() && label.getName().equals("Minecraft"), "OptiFine font");
        reload(false, pack("mcpatcher/font/ascii.png", ASCII));
        check(label.getName().equals(original), "Disabled OptiFine font");

        IResourcePack custom = pack(SF, "novoline/fonts/tahoma.ttf");
        reload(true, ascii, custom);
        check(label.getName().equals(tahoma) && title.getName().equals(tahoma), "Per-family override");
        check(fonts.font(FontType.SFTHIN, 16).getName().equals("Minecraft"), "Thin text");
        check(fonts.font(FontType.SFBOLD, 26).getName().equals("Minecraft"), "Bold text");
        reload(true, custom, pack(SF, "novoline/fonts/oxide.ttf"));
        check(label.getName().equals(fonts.font(FontType.OXIDE, 16).getName()), "Higher-priority replacement");
        reload(true, ascii, pack(SF, ASCII));
        check(label.getName().equals("Minecraft"), "Invalid TrueType data must allow bitmap fallback");
        reload(true, custom);
        reload(true);
        check(family == fonts.fontFamily(FontType.SF) && label == family.ofSize(18), "Stable cached references");
        check(!fonts.useAsciiFont() && label.getName().equals(original) && title.getName().equals(original), "Removed pack");
    }

    private void reload(boolean hdFonts, IResourcePack... packs) {
        List<IResourcePack> active = new ArrayList<>();
        active.add(new FolderResourcePack(ROOT));
        active.addAll(Arrays.asList(packs));
        resources.reloadResources(active);
        fonts.reload(resources, packs, hdFonts);
    }

    @SuppressWarnings("unchecked") // AbstractResourcePack implements getPackMetadata with a raw return type.
    private static IResourcePack pack(String path, String source) {
        return new FolderResourcePack(ROOT) {
            @Override
            public boolean resourceExists(ResourceLocation location) {
                return path.equals(location.getResourcePath());
            }

            @Override
            public InputStream getInputStream(ResourceLocation location) throws IOException {
                return super.getInputStream(new ResourceLocation(source));
            }
        };
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
