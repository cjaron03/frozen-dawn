package com.frozendawn.descent;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Places the descent's templates as {@link DescentLayout} stacks them, unturned, keeping their paintings. Each
 * template fills its whole box, so placing it clears what it replaces; entities other than players in the box go
 * first, so a second placement does not double the paintings.
 */
public final class DescentPlacer {
    /** The last stack placed this session, for {@code /fd descent goto}. */
    private static @Nullable Placed last;

    public record Placed(ResourceKey<Level> dimension, List<BlockPos> origins) {
    }

    private DescentPlacer() {
    }

    /** Places every piece with the site's minimum corner at {@code top}; returns the piece origins as placed. */
    public static List<BlockPos> place(ServerLevel level, BlockPos top) {
        List<DescentLayout.Piece> pieces = DescentLayout.pieces();
        List<BlockPos> origins = DescentLayout.origins(top);
        // Liquids are not kept: a template placed into an aquifer would otherwise waterlog its stairs and ladders.
        StructurePlaceSettings settings = new StructurePlaceSettings().setIgnoreEntities(false)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING).addProcessor(AttachToPlacedBlock.INSTANCE);
        for (int i = 0; i < pieces.size(); i++) {
            DescentLayout.Piece piece = pieces.get(i);
            BlockPos min = origins.get(i);
            StructureTemplate template = level.getStructureManager().get(piece.template())
                    .orElseThrow(() -> new IllegalStateException("missing template " + piece.template()));
            BlockPos max = min.offset(piece.size()).offset(-1, -1, -1);
            level.getEntities((Entity) null, AABB.encapsulatingFullBlocks(min, max), e -> !(e instanceof Player))
                    .forEach(Entity::discard);
            template.placeInWorld(level, min, min, settings, level.getRandom(), Block.UPDATE_CLIENTS);
        }
        last = new Placed(level.dimension(), List.copyOf(origins));
        return origins;
    }

    /** The last stack placed this session, if any. */
    public static @Nullable Placed last() {
        return last;
    }

    /**
     * Points a painting's saved attachment block at where it is placed, so loading it does not report the template's
     * local position as out of range. Never serialized.
     */
    private static final class AttachToPlacedBlock extends StructureProcessor {
        static final AttachToPlacedBlock INSTANCE = new AttachToPlacedBlock();

        @Override
        public StructureTemplate.StructureEntityInfo processEntity(LevelReader world, BlockPos seedPos,
                StructureTemplate.StructureEntityInfo raw, StructureTemplate.StructureEntityInfo info,
                StructurePlaceSettings settings, StructureTemplate template) {
            if (!info.nbt.contains("TileX")) return info;
            var nbt = info.nbt.copy();
            nbt.putInt("TileX", info.blockPos.getX());
            nbt.putInt("TileY", info.blockPos.getY());
            nbt.putInt("TileZ", info.blockPos.getZ());
            return new StructureTemplate.StructureEntityInfo(info.pos, info.blockPos, nbt);
        }

        @Override
        protected StructureProcessorType<?> getType() {
            return StructureProcessorType.NOP;
        }
    }
}
