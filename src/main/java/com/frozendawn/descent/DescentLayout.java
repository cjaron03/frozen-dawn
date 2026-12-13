package com.frozendawn.descent;

import com.frozendawn.FrozenDawn;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The descent's pieces, top to bottom (CH-44, CH-45): the site, the 1816 house, one chamber per era, the crawl and
 * chamber zero. Each piece's entry (the top of its stair) lies directly under the exit of the piece above (the hole
 * in that piece's floor), so the stack is one walkable route down. The table matches the templates written by
 * {@code tools/generate_descent_templates.py}; its {@code --layout} prints these lines.
 */
public final class DescentLayout {
    /**
     * One template. {@code entry} and {@code exit} are local to the template's minimum corner; chamber zero's exit is
     * the end of the route.
     */
    public record Piece(String id, ResourceLocation template, Vec3i size, BlockPos entry, BlockPos exit,
                        Optional<DescentEra> era) {
    }

    private static final List<Piece> PIECES = List.of(
            piece("site", new Vec3i(11, 10, 9), new BlockPos(2, 5, 4), new BlockPos(7, 0, 1)),
            piece("house_1816", new Vec3i(11, 6, 7), new BlockPos(2, 5, 1), new BlockPos(6, 0, 5)),
            piece("maunder", new Vec3i(12, 7, 7), new BlockPos(9, 6, 5), new BlockPos(4, 0, 1)),
            piece("famine", new Vec3i(11, 7, 7), new BlockPos(2, 6, 1), new BlockPos(6, 0, 5)),
            piece("late_antique", new Vec3i(12, 7, 8), new BlockPos(9, 6, 6), new BlockPos(4, 0, 1)),
            piece("bronze_age", new Vec3i(11, 6, 8), new BlockPos(2, 5, 1), new BlockPos(6, 0, 6)),
            piece("four_kiloyear", new Vec3i(11, 7, 7), new BlockPos(8, 6, 5), new BlockPos(4, 0, 1)),
            piece("eight_kiloyear", new Vec3i(11, 6, 9), new BlockPos(2, 5, 1), new BlockPos(6, 0, 7)),
            piece("younger_dryas", new Vec3i(14, 10, 7), new BlockPos(11, 9, 5), new BlockPos(4, 0, 1)),
            piece("glacial_maximum", new Vec3i(12, 7, 10), new BlockPos(2, 6, 1), new BlockPos(7, 0, 8)),
            piece("crawl", new Vec3i(26, 12, 3), new BlockPos(23, 11, 1), new BlockPos(2, 0, 1)),
            piece("chamber_zero", new Vec3i(13, 11, 9), new BlockPos(10, 10, 7), new BlockPos(6, 5, 4)));

    /**
     * The hole in the site's ceiling, local to the site's minimum corner: a ladder runs from the room's floor up through
     * it, and {@link DescentShaft} carries the ladder on to the surface.
     */
    public static final BlockPos SHAFT = new BlockPos(1, 9, 7);

    private DescentLayout() {
    }

    /** The whole stack's box, the site's minimum corner at {@code top}. */
    public static BoundingBox box(BlockPos top) {
        List<BlockPos> origins = origins(top);
        BoundingBox box = null;
        for (int i = 0; i < PIECES.size(); i++) {
            BlockPos min = origins.get(i);
            BoundingBox piece = BoundingBox.fromCorners(min, min.offset(PIECES.get(i).size()).offset(-1, -1, -1));
            box = box == null ? piece : box.encapsulate(piece);
        }
        return box;
    }

    private static Piece piece(String id, Vec3i size, BlockPos entry, BlockPos exit) {
        Optional<DescentEra> era = Arrays.stream(DescentEra.values()).filter(e -> e.id().equals(id)).findFirst();
        return new Piece(id, ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "descent/" + id), size, entry,
                exit, era);
    }

    /** The pieces, top to bottom. */
    public static List<Piece> pieces() {
        return PIECES;
    }

    /** The piece with this id, if any. */
    public static Optional<Piece> piece(String id) {
        return PIECES.stream().filter(p -> p.id().equals(id)).findFirst();
    }

    /** Each piece's minimum corner, the site's at {@code top}, each one sitting directly under the one above. */
    public static List<BlockPos> origins(BlockPos top) {
        List<BlockPos> out = new ArrayList<>();
        out.add(top);
        for (int i = 1; i < PIECES.size(); i++) {
            Piece upper = PIECES.get(i - 1);
            Piece lower = PIECES.get(i);
            BlockPos exit = out.get(i - 1).offset(upper.exit());
            out.add(exit.below().subtract(lower.entry()));
        }
        return out;
    }
}
