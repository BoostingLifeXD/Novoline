package viaversion.viaversion.api.minecraft.nbt;

import com.github.steveice10.opennbt.tag.builtin.CompoundTag;
import java.io.IOException;

public final class TagStringTest {
    public static void main(String[] args) throws IOException {
        String compact = "{rows:[{v:1},{v:2}],empty:{},names:[\";a\",\"a\\\"b\",\"c\\\\d\"],\"\":\"\"}";
        CompoundTag tag = BinaryTagIO.readString(compact);
        equal(compact, BinaryTagIO.writeString(tag));
        String pretty = BinaryTagIO.writeString(tag, true);
        equal("{\n  rows: [\n    {\n      v: 1\n    },\n    {\n      v: 2\n    }\n  ],\n"
                + "  empty: {},\n  names: [\n    \";a\",\n    'a\"b',\n    \"c\\\\d\"\n  ],\n  \"\": \"\"\n}", pretty);
        equal(compact, BinaryTagIO.writeString(BinaryTagIO.readString(pretty)));

        String arrays = "{b:[B;-128B,127B],i:[I;-1,0],l:[L;-9223372036854775808L,9223372036854775807L]}";
        CompoundTag typed = BinaryTagIO.readString(arrays);
        equal(arrays, BinaryTagIO.writeString(typed));
        equal(arrays, BinaryTagIO.writeString(BinaryTagIO.readString(BinaryTagIO.writeString(typed, true))));
        equal("{b:[B;],i:[I;],l:[L;],a:[],c:{}}", BinaryTagIO.writeString(
                BinaryTagIO.readString("{b:[B; ],i:[I; ],l:[L; ],a:[ ],c:{ }}")));
        equal("{a:[1,2]}", BinaryTagIO.writeString(BinaryTagIO.readString("{a:[0:1,1:2]}")));

        malformed("{a:[1,\"x\"]}", "Expected IntTag");
        malformed("{\r\n  a:}", "line 2, column 5");
        malformed("{}\n!", "line 2, column 1");
        for (String input : new String[]{"", "{", "{a", "{a:", "{a:[", "{a:[0", "{a:[1,,2]}",
                "{a:[B;128b]}", "{a:[I;1L]}", "{a:[L;noL]}", "{a:[X;]}", "{a:'oops}", "{a:\\"}) {
            malformed(input, "at position ");
        }
        System.out.println("PASS compact and pretty SNBT, typed arrays, lists and error locations");
    }

    private static void malformed(String input, String detail) {
        try {
            BinaryTagIO.readString(input);
            throw new AssertionError("Accepted " + input);
        } catch (IOException failure) {
            if (!failure.getMessage().contains(detail)) throw new AssertionError(input, failure);
        }
    }

    private static void equal(String expected, String actual) {
        if (!expected.equals(actual)) throw new AssertionError("Expected " + expected + " but got " + actual);
    }
}
