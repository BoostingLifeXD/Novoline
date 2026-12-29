package cc.novoline.utils.fonts.impl;

import cc.novoline.utils.fonts.api.FontFamily;
import cc.novoline.utils.fonts.api.FontRenderer;
import cc.novoline.utils.fonts.api.FontType;
import it.unimi.dsi.fastutil.ints.Int2ObjectAVLTreeMap;
import java.util.Objects;

/**
 * @author Artyom Popov
 * @since July 04, 2020
 */
final class SimpleFontFamily extends Int2ObjectAVLTreeMap<SimpleFontRenderer> implements FontFamily {

	private final FontType fontType;
	private java.awt.Font awtFont;
	private boolean bitmap;

	SimpleFontFamily(FontType fontType, java.awt.Font awtFont, boolean bitmap) {
		this.fontType = Objects.requireNonNull(fontType, "fontType");
		this.awtFont = Objects.requireNonNull(awtFont, "awtFont");
		this.bitmap = bitmap;
	}

	synchronized void reload(java.awt.Font replacement, boolean bitmap) {
		if (replacement != null) awtFont = replacement;
		this.bitmap = bitmap;
		for (SimpleFontRenderer renderer : values()) renderer.reload(replacement, bitmap);
	}

	@Override
	public synchronized FontRenderer ofSize(int size) {
		if (size <= 0) {
			throw new IllegalArgumentException("Font size must be positive: " + size);
		}

		return computeIfAbsent(size, ignored -> new SimpleFontRenderer(awtFont.deriveFont(java.awt.Font.PLAIN, size), bitmap));
	}

	@Override
	public FontType font() { return fontType; }
}
