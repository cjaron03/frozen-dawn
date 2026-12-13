package com.frozendawn.descent;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;

class DescentLayoutTest {
    @Test void thePiecesRunTopToBottom() {
        List<String> expected = new ArrayList<>(List.of("site"));
        for (DescentEra era : DescentEra.values()) expected.add(era.id());
        expected.add("crawl");
        expected.add("chamber_zero");
        List<DescentLayout.Piece> pieces = DescentLayout.pieces();
        assertEquals(expected, pieces.stream().map(DescentLayout.Piece::id).toList());
        for (DescentLayout.Piece piece : pieces) {
            Optional<DescentEra> era = List.of(DescentEra.values()).stream()
                    .filter(e -> e.id().equals(piece.id())).findFirst();
            assertEquals(era, piece.era(), piece.id());
            assertEquals("frozendawn:descent/" + piece.id(), piece.template().toString());
        }
    }

    @Test void eachEntryMeetsTheExitAbove() {
        BlockPos top = new BlockPos(100, 64, -40);
        List<DescentLayout.Piece> pieces = DescentLayout.pieces();
        List<BlockPos> origins = DescentLayout.origins(top);
        assertEquals(top, origins.getFirst(), "the site's corner is the top");
        for (int i = 0; i + 1 < pieces.size(); i++) {
            BlockPos exit = origins.get(i).offset(pieces.get(i).exit());
            BlockPos entry = origins.get(i + 1).offset(pieces.get(i + 1).entry());
            assertEquals(entry.above(), exit, pieces.get(i).id() + " meets " + pieces.get(i + 1).id());
            assertEquals(origins.get(i).getY(), origins.get(i + 1).getY() + pieces.get(i + 1).size().getY(),
                    pieces.get(i + 1).id() + " sits directly under " + pieces.get(i).id());
        }
    }

    @Test void entriesAndExitsLieInsideTheirPieces() {
        for (DescentLayout.Piece piece : DescentLayout.pieces()) {
            for (BlockPos p : List.of(piece.entry(), piece.exit())) {
                assertTrue(p.getX() >= 0 && p.getY() >= 0 && p.getZ() >= 0 && p.getX() < piece.size().getX()
                        && p.getY() < piece.size().getY() && p.getZ() < piece.size().getZ(), piece.id() + " " + p);
            }
        }
    }

    /** The site's ceiling hole: a ladder from the room's floor up through the ceiling, clear of the stair and the desk. */
    @Test void theShaftHoleOpensIntoTheSiteRoom() throws IOException {
        DescentLayout.Piece site = DescentLayout.pieces().getFirst();
        BlockPos shaft = DescentLayout.SHAFT;
        assertEquals(site.size().getY() - 1, shaft.getY(), "the hole is in the ceiling layer");
        Map<BlockPos, String> blocks = siteBlocks();
        int y = shaft.getY();
        while ("minecraft:ladder".equals(blocks.get(new BlockPos(shaft.getX(), y, shaft.getZ())))) y--;
        assertTrue(shaft.getY() - y >= 4, "a ladder runs from the floor up through the hole: " + (shaft.getY() - y));
        assertEquals("minecraft:light_gray_concrete", blocks.get(new BlockPos(shaft.getX(), y, shaft.getZ())),
                "the ladder stands on the room's floor");
        assertNotEquals(site.exit().getZ(), shaft.getZ(), "not over the stair line");
        for (var e : blocks.entrySet()) {
            if (!e.getValue().startsWith("frozendawn:") && !e.getValue().contains("slab")) continue;
            int d = Math.abs(e.getKey().getX() - shaft.getX()) + Math.abs(e.getKey().getZ() - shaft.getZ());
            assertTrue(d > 2, "the hole is clear of the desk: " + e.getValue() + " at " + e.getKey());
        }
    }

    /** The owner's pass (2026-12-12): the site room has aged, and nothing that falls hangs over open air. */
    @Test void theSiteRoomHasAged() throws IOException {
        Map<BlockPos, String> blocks = siteBlocks();
        for (String aged : List.of("minecraft:light_gray_concrete_powder", "minecraft:tuff", "minecraft:cobweb",
                "minecraft:pointed_dripstone", "minecraft:gravel"))
            assertTrue(blocks.containsValue(aged), "the room shows " + aged);
        for (var e : blocks.entrySet()) {
            if (!e.getValue().equals("minecraft:light_gray_concrete_powder") && !e.getValue().equals("minecraft:gravel")) continue;
            BlockPos below = e.getKey().below();
            String under = blocks.get(below);
            assertTrue(e.getKey().getY() > 0 && under != null && !under.equals("minecraft:air") && !under.contains("stairs")
                    && !under.contains("slab") && !under.contains("ladder") && !under.contains("cobweb"),
                    e.getValue() + " at " + e.getKey() + " stands on a full block, not " + under);
        }
    }

    @Test void theBoxHoldsTheWholeStack() {
        BlockPos top = new BlockPos(100, 28, -40);
        BoundingBox box = DescentLayout.box(top);
        List<DescentLayout.Piece> pieces = DescentLayout.pieces();
        List<BlockPos> origins = DescentLayout.origins(top);
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (int i = 0; i < pieces.size(); i++) {
            BlockPos min = origins.get(i);
            BlockPos max = min.offset(pieces.get(i).size()).offset(-1, -1, -1);
            minX = Math.min(minX, min.getX());
            minZ = Math.min(minZ, min.getZ());
            maxX = Math.max(maxX, max.getX());
            maxZ = Math.max(maxZ, max.getZ());
        }
        assertEquals(new BoundingBox(minX, origins.getLast().getY(), minZ, maxX,
                top.getY() + pieces.getFirst().size().getY() - 1, maxZ), box);
    }

    private static Map<BlockPos, String> siteBlocks() throws IOException {
        try (InputStream in = DescentLayoutTest.class.getResourceAsStream("/data/frozendawn/structure/descent/site.nbt")) {
            assertNotNull(in, "site.nbt on the classpath");
            CompoundTag root = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
            ListTag palette = root.getList("palette", Tag.TAG_COMPOUND);
            Map<BlockPos, String> out = new HashMap<>();
            for (Tag t : root.getList("blocks", Tag.TAG_COMPOUND)) {
                CompoundTag b = (CompoundTag) t;
                ListTag pos = b.getList("pos", Tag.TAG_INT);
                out.put(new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2)),
                        palette.getCompound(b.getInt("state")).getString("Name"));
            }
            return out;
        }
    }
}
