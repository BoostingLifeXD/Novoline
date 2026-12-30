/*
 * This file is part of adventure, licensed under the MIT License.
 *
 * Copyright (c) 2017-2020 KyoriPowered
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package viaversion.viaversion.api.minecraft.nbt;

import com.github.steveice10.opennbt.tag.builtin.ByteArrayTag;
import com.github.steveice10.opennbt.tag.builtin.ByteTag;
import com.github.steveice10.opennbt.tag.builtin.CompoundTag;
import com.github.steveice10.opennbt.tag.builtin.DoubleTag;
import com.github.steveice10.opennbt.tag.builtin.FloatTag;
import com.github.steveice10.opennbt.tag.builtin.IntArrayTag;
import com.github.steveice10.opennbt.tag.builtin.IntTag;
import com.github.steveice10.opennbt.tag.builtin.ListTag;
import com.github.steveice10.opennbt.tag.builtin.LongArrayTag;
import com.github.steveice10.opennbt.tag.builtin.LongTag;
import com.github.steveice10.opennbt.tag.builtin.ShortTag;
import com.github.steveice10.opennbt.tag.builtin.StringTag;
import com.github.steveice10.opennbt.tag.builtin.Tag;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

/**
 * See https://github.com/KyoriPowered/adventure.
 */
/* package */ final class TagStringReader {
    private static final Field NAME_FIELD = getNameField();
    private final CharBuffer buffer;

    private static Field getNameField() {
        try {
            return Tag.class.getDeclaredField("name");
        } catch (NoSuchFieldException e) {
            e.printStackTrace();
            throw new IllegalArgumentException(e);
        }
    }

    public TagStringReader(final CharBuffer buffer) {
        this.buffer = buffer;
    }

    public CompoundTag compound() throws StringTagParseException {
        this.buffer.expect(Tokens.COMPOUND_BEGIN);
        final CompoundTag compoundTag = new CompoundTag("");
        if (this.buffer.skipWhitespace().peek() == Tokens.COMPOUND_END) {
            this.buffer.take();
            return compoundTag;
        }

        while (this.buffer.hasMore()) {
            final String key = this.key();
            final Tag tag = this.tag();
            // Doesn't get around this with the steveice lib :/
            try {
                if (!NAME_FIELD.isAccessible()) {
                    NAME_FIELD.setAccessible(true);
                }
                NAME_FIELD.set(tag, key);
            } catch (IllegalAccessException e) {
                throw new IllegalArgumentException(e);
            }

            compoundTag.put(tag);
            if (this.separatorOrCompleteWith(Tokens.COMPOUND_END)) {
                return compoundTag;
            }
        }
        throw this.buffer.makeError("Unterminated compound tag!");
    }

    public ListTag list() throws StringTagParseException {
        final ListTag listTag = new ListTag("");
        this.buffer.expect(Tokens.ARRAY_BEGIN).skipWhitespace();
        final boolean prefixedIndex = this.buffer.peek() == '0' && this.buffer.peek(1) == ':';
        while (this.buffer.hasMore()) {
            if (this.buffer.skipWhitespace().peek() == Tokens.ARRAY_END) {
                this.buffer.advance();
                return listTag;
            }

            if (prefixedIndex) {
                this.buffer.takeUntil(':');
            }

            final Tag next = this.tag();
            if (listTag.getElementType() != null && listTag.getElementType() != next.getClass()) {
                throw this.buffer.makeError("Expected " + listTag.getElementType().getSimpleName()
                        + " in list, got " + next.getClass().getSimpleName());
            }
            listTag.add(next);
            if (this.separatorOrCompleteWith(Tokens.ARRAY_END)) {
                return listTag;
            }
        }
        throw this.buffer.makeError("Reached end of file without end of list tag!");
    }

    /**
     * Similar to a list tag in syntax, but returning a single array tag rather than a list of tags.
     *
     * @return array-typed tag
     */
    public Tag array(final char elementType) throws StringTagParseException {
        this.buffer.expect(Tokens.ARRAY_BEGIN)
                .expect(elementType)
                .expect(Tokens.ARRAY_SIGNATURE_SEPARATOR);

        if (elementType == Tokens.TYPE_BYTE) {
            return new ByteArrayTag("", this.byteArray());
        } else if (elementType == Tokens.TYPE_INT) {
            return new IntArrayTag("", this.intArray());
        } else if (elementType == Tokens.TYPE_LONG) {
            return new LongArrayTag("", this.longArray());
        } else {
            throw this.buffer.makeError("Type " + elementType + " is not a valid element type in an array!");
        }
    }

    private byte[] byteArray() throws StringTagParseException {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (emptyArray()) return new byte[0];
        while (this.buffer.hasMore()) {
            final CharSequence value = this.buffer.skipWhitespace().takeUntil(Tokens.TYPE_BYTE);
            try {
                bytes.write(Byte.parseByte(value.toString()));
            } catch (final NumberFormatException ex) {
                throw this.buffer.makeError("All elements of a byte array must be bytes!");
            }

            if (this.separatorOrCompleteWith(Tokens.ARRAY_END)) {
                return bytes.toByteArray();
            }
        }
        throw this.buffer.makeError("Reached end of document without array close");
    }

    private boolean emptyArray() {
        if (this.buffer.skipWhitespace().peek() != Tokens.ARRAY_END) return false;
        this.buffer.advance();
        return true;
    }

    private int[] intArray() throws StringTagParseException {
        if (emptyArray()) return new int[0];
        final IntStream.Builder builder = IntStream.builder();
        while (this.buffer.hasMore()) {
            final Tag value = this.tag();
            if (!(value instanceof IntTag)) {
                throw this.buffer.makeError("All elements of an int array must be ints!");
            }
            builder.add(((IntTag) value).getValue());
            if (this.separatorOrCompleteWith(Tokens.ARRAY_END)) {
                return builder.build().toArray();
            }
        }
        throw this.buffer.makeError("Reached end of document without array close");
    }

    private long[] longArray() throws StringTagParseException {
        if (emptyArray()) return new long[0];
        final LongStream.Builder longs = LongStream.builder();
        while (this.buffer.hasMore()) {
            final CharSequence value = this.buffer.skipWhitespace().takeUntil(Tokens.TYPE_LONG);
            try {
                longs.add(Long.parseLong(value.toString()));
            } catch (final NumberFormatException ex) {
                throw this.buffer.makeError("All elements of a long array must be longs!");
            }

            if (this.separatorOrCompleteWith(Tokens.ARRAY_END)) {
                return longs.build().toArray();
            }
        }
        throw this.buffer.makeError("Reached end of document without array close");
    }

    public String key() throws StringTagParseException {
        this.buffer.skipWhitespace();
        final char starChar = this.buffer.peek();
        final String key;
        if (starChar == Tokens.SINGLE_QUOTE || starChar == Tokens.DOUBLE_QUOTE) {
            key = unescape(this.buffer.takeUntil(this.buffer.take()).toString());
        } else {
            final StringBuilder builder = new StringBuilder();
            // Legacy NBT accepts arbitrary characters in unquoted keys.
            while (this.buffer.hasMore() && this.buffer.peek() != Tokens.COMPOUND_KEY_TERMINATOR) {
                builder.append(this.buffer.take());
            }
            key = builder.toString();
        }
        this.buffer.expect(Tokens.COMPOUND_KEY_TERMINATOR);
        return key;
    }

    public Tag tag() throws StringTagParseException {
        final char startToken = this.buffer.skipWhitespace().peek();
        switch (startToken) {
            case Tokens.COMPOUND_BEGIN:
                return this.compound();
            case Tokens.ARRAY_BEGIN:
                if (this.buffer.peek(2) == Tokens.ARRAY_SIGNATURE_SEPARATOR
                        && this.buffer.peek(1) != Tokens.SINGLE_QUOTE && this.buffer.peek(1) != Tokens.DOUBLE_QUOTE) {
                    return this.array(this.buffer.peek(1));
                } else {
                    return this.list();
                }
            case Tokens.SINGLE_QUOTE:
            case Tokens.DOUBLE_QUOTE:
                // definitely a string tag
                this.buffer.advance();
                return new StringTag("", unescape(this.buffer.takeUntil(startToken).toString()));
            default: // scalar
                return this.scalar();
        }
    }

    /**
     * A tag that is definitely some sort of scalar
     *
     * <p>Does not detect quoted strings, so </p>
     *
     * @return a parsed tag
     */
    private Tag scalar() throws StringTagParseException {
        final StringBuilder builder = new StringBuilder();
        boolean possiblyNumeric = true;
        while (this.buffer.hasMore()) {
            final char current = this.buffer.peek();
            if (possiblyNumeric && !Tokens.numeric(current)) {
                if (builder.length() != 0) {
                    Tag result = null;
                    try {
                        switch (Character.toUpperCase(current)) { // try to read and return as a number
                            // case Tokens.TYPE_INTEGER: // handled below, ints are ~special~
                            case Tokens.TYPE_BYTE:
                                result = new ByteTag("", Byte.parseByte(builder.toString()));
                                break;
                            case Tokens.TYPE_SHORT:
                                result = new ShortTag("", (Short.parseShort(builder.toString())));
                                break;
                            case Tokens.TYPE_LONG:
                                result = new LongTag("", (Long.parseLong(builder.toString())));
                                break;
                            case Tokens.TYPE_FLOAT:
                                result = new FloatTag("", (Float.parseFloat(builder.toString())));
                                break;
                            case Tokens.TYPE_DOUBLE:
                                result = new DoubleTag("", (Double.parseDouble(builder.toString())));
                                break;
                        }
                    } catch (final NumberFormatException ex) {
                        possiblyNumeric = false; // fallback to treating as a String
                    }
                    if (result != null) {
                        this.buffer.take();
                        return result;
                    }
                }
            }
            if (current == '\\') { // escape -- we are significantly more lenient than original format at the moment
                this.buffer.advance();
                builder.append(this.buffer.take());
            } else if (Tokens.id(current)) {
                builder.append(this.buffer.take());
            } else { // end of value
                break;
            }
        }
        // if we run out of content without an explicit value separator, then we're either an integer or string tag -- all others have a character at the end
        if (builder.length() == 0) throw this.buffer.makeError("Expected a value");
        final String built = builder.toString();
        if (possiblyNumeric) {
            try {
                return new IntTag("", Integer.parseInt(built));
            } catch (final NumberFormatException ex) {
                // ignore
            }
        }
        return new StringTag("", built);

    }

    private boolean separatorOrCompleteWith(final char endCharacter) throws StringTagParseException {
        if (this.buffer.skipWhitespace().peek() == endCharacter) {
            this.buffer.take();
            return true;
        }
        this.buffer.expect(Tokens.VALUE_SEPARATOR);
        return false;
    }


    /**
     * Remove simple escape sequences from a string
     *
     * @param withEscapes input string with escapes
     * @return string with escapes processed
     */
    private static String unescape(final String withEscapes) {
        int escapeIdx = withEscapes.indexOf(Tokens.ESCAPE_MARKER);
        if (escapeIdx == -1) { // nothing to unescape
            return withEscapes;
        }
        int lastEscape = 0;
        final StringBuilder output = new StringBuilder(withEscapes.length());
        do {
            output.append(withEscapes, lastEscape, escapeIdx);
            lastEscape = escapeIdx + 1;
        } while ((escapeIdx = withEscapes.indexOf(Tokens.ESCAPE_MARKER, lastEscape + 1)) != -1); // add one extra character to make sure we don't include escaped backslashes
        output.append(withEscapes.substring(lastEscape));
        return output.toString();
    }
}
