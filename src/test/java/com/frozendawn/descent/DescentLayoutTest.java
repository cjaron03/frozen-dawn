package com.frozendawn.descent;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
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
}
