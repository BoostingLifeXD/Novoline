package cc.novoline.utils.fonts.impl;

import cc.novoline.utils.fonts.api.FontFamily;
import cc.novoline.utils.fonts.api.FontManager;
import cc.novoline.utils.fonts.api.FontType;
import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.util.ResourceLocation;
import net.optifine.Config;
import org.apache.logging.log4j.LogManager;

/**
 * @author Artyom Popov
 * @since June 30, 2020
 */
public final class SimpleFontManager implements FontManager {

	//region instantiating
	private SimpleFontManager() {}

	public static SimpleFontManager create() {
		return new SimpleFontManager();
	}
	//endregion

	private static final String FONT_DIRECTORY = "novoline/fonts/";
	private final EnumMap<FontType, SimpleFontFamily> fonts = new EnumMap<>(FontType.class);
	private final EnumSet<FontType> overrides = EnumSet.noneOf(FontType.class);
	private IResourceManager resources;
	private boolean useAsciiFont;
	private boolean bitmapFont;

	@Override
	public synchronized FontFamily fontFamily(FontType fontType) {
		Objects.requireNonNull(fontType, "fontType");
		if (resources == null) resources = Minecraft.getInstance().getResourceManager();
		return fonts.computeIfAbsent(fontType, type -> {
			Font font = readFont(type);
			return new SimpleFontFamily(type, font, useBitmap(type));
		});
	}

	public boolean useAsciiFont() {
		return useAsciiFont;
	}

	public void onResourceManagerReload(IResourceManager resources) {
		reload(resources, Config.getResourcePacks(), Config.isCustomFonts());
	}

	synchronized void reload(IResourceManager resources, IResourcePack[] packs, boolean hdFonts) {
		this.resources = resources;
		EnumSet<FontType> previous = overrides.clone();
		overrides.clear();
		boolean crackFont = false;
		boolean asciiFont = false;

		for (IResourcePack pack : packs) {
			crackFont |= hasBitmap(pack, "crack", hdFonts);
			asciiFont |= hasBitmap(pack, "ascii", hdFonts)
					|| pack.resourceExists(new ResourceLocation("font/glyph_sizes.bin"));
			for (FontType type : FontType.values()) {
				if (pack.resourceExists(new ResourceLocation(FONT_DIRECTORY + type.fileName()))) overrides.add(type);
			}
		}
		useAsciiFont = asciiFont && !crackFont;
		bitmapFont = asciiFont || crackFont;

		// Fonts.* holds static final references. Refresh the existing families and sizes.
		fonts.forEach((type, family) -> {
			Font replacement = previous.contains(type) || overrides.contains(type) ? readFont(type) : null;
			family.reload(replacement, useBitmap(type));
		});
	}

	private static boolean hasBitmap(IResourcePack pack, String name, boolean hdFonts) {
		return pack.resourceExists(new ResourceLocation("textures/font/" + name + ".png"))
				|| pack.resourceExists(new ResourceLocation("textures/font/" + name + ".properties"))
				|| hdFonts && pack.resourceExists(new ResourceLocation("mcpatcher/font/" + name + ".png"));
	}

	private boolean useBitmap(FontType type) {
		// A pack can replace individual text families. Icon glyphs need their own font.
		return bitmapFont && !overrides.contains(type)
				&& (type == FontType.SF || type == FontType.SFTHIN || type == FontType.SFBOLD);
	}

	private Font readFont(FontType type) {
		ResourceLocation location = new ResourceLocation(FONT_DIRECTORY + type.fileName());
		try (InputStream input = resources.getResource(location).getInputStream()) {
			return Font.createFont(Font.TRUETYPE_FONT, input);
		} catch (IOException | FontFormatException e) {
			// An unreadable TrueType override must not mask a valid bitmap font.
			overrides.remove(type);
			LogManager.getLogger().warn("Cannot load " + location + ", using fallback font", e);
			try (InputStream input = SimpleFontManager.class.getResourceAsStream("/assets/minecraft/" + location.getResourcePath())) {
				if (input != null) return Font.createFont(Font.TRUETYPE_FONT, input);
			} catch (IOException | FontFormatException fallback) {
				e.addSuppressed(fallback);
			}
			throw new IllegalStateException("Cannot load bundled font " + location, e);
		}
	}
}
