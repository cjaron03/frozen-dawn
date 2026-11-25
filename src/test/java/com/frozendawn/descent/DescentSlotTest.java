package com.frozendawn.descent;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DescentSlotTest {
    @Test void theSlotEmptiesOnlyForE11() {
        assertTrue(DescentSlot.shows(false), "the line shows while Maeve has not escaped");
        assertFalse(DescentSlot.shows(true), "an E11 world's slot is empty");
    }

    @Test void theSlotSaysOnlyTheLine() throws IOException {
        assertEquals("screen.frozendawn.payoff.death_line.2", DescentSlot.LINE);
        JsonObject lang = lang();
        assertEquals("1 enrollee remaining.", lang.get(DescentSlot.LINE).getAsString());
        // The compiled renderer holds one string, the line's key: no literal text, no other key.
        assertEquals(List.of(DescentSlot.LINE), strings("/com/frozendawn/client/DescentSlotRenderer.class"));
        // Nothing names the slot or the figure but their block names.
        List<String> keys = new ArrayList<>();
        for (String key : lang.keySet()) {
            if (key.contains("descent_slot") || key.contains("descent_seated_figure")) keys.add(key);
        }
        assertEquals(List.of("block.frozendawn.descent_seated_figure", "block.frozendawn.descent_slot"),
                keys.stream().sorted().toList());
        assertEquals("Frozen Figure", lang.get("block.frozendawn.descent_seated_figure").getAsString());
        assertEquals("Panel", lang.get("block.frozendawn.descent_slot").getAsString());
    }

    /** The string constants in a compiled class's constant pool, in pool order. */
    static List<String> strings(String classFile) throws IOException {
        try (InputStream in = DescentSlotTest.class.getResourceAsStream(classFile)) {
            assertNotNull(in, classFile);
            var data = new java.io.DataInputStream(in);
            data.readInt();
            data.readUnsignedShort();
            data.readUnsignedShort();
            int count = data.readUnsignedShort();
            String[] utf8 = new String[count];
            List<Integer> refs = new ArrayList<>();
            for (int i = 1; i < count; i++) {
                int tag = data.readUnsignedByte();
                switch (tag) {
                    case 1 -> utf8[i] = data.readUTF();
                    case 8 -> refs.add(data.readUnsignedShort());
                    case 7, 16, 19, 20 -> data.readUnsignedShort();
                    case 15 -> { data.readUnsignedByte(); data.readUnsignedShort(); }
                    case 3, 4, 9, 10, 11, 12, 17, 18 -> data.readInt();
                    case 5, 6 -> { data.readLong(); i++; }
                    default -> throw new IOException("constant tag " + tag);
                }
            }
            List<String> out = new ArrayList<>();
            for (int ref : refs) out.add(utf8[ref]);
            return out;
        }
    }

    private static JsonObject lang() throws IOException {
        try (InputStream in = DescentSlotTest.class.getResourceAsStream("/assets/frozendawn/lang/en_us.json")) {
            assertNotNull(in);
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
