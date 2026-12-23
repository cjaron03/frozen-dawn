package com.frozendawn.block;

import com.frozendawn.init.ModBlockEntities;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Arc Fence Post: a 500 W grid load, bound with the Binder, that powers the spans of wire it touches. Its glass
 * insulators light while a span it bounds is live. Posts never shock.
 */
public final class ArcFencePostBlock extends Block implements EntityBlock {
    /** A span this post bounds is live. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Wire beside it on that side, where a copper lead runs out from the insulators. */
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH, EAST = BlockStateProperties.EAST,
            SOUTH = BlockStateProperties.SOUTH, WEST = BlockStateProperties.WEST;
    /** Another post stacked above or below, which hides the cap or the foot plate. */
    public static final BooleanProperty UP = BlockStateProperties.UP, DOWN = BlockStateProperties.DOWN;
    private static final Map<Direction, BooleanProperty> SIDES = Map.of(Direction.NORTH, NORTH, Direction.EAST, EAST,
            Direction.SOUTH, SOUTH, Direction.WEST, WEST, Direction.UP, UP, Direction.DOWN, DOWN);
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 16, 11);

    public ArcFencePostBlock(Properties properties) {
        super(properties);
        var state = stateDefinition.any().setValue(LIT, false);
        for (var side : SIDES.values()) state = state.setValue(side, false);
        registerDefaultState(state);
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = defaultBlockState();
        for (var d : Direction.values()) state = connect(state, d, context.getLevel().getBlockState(context.getClickedPos().relative(d)));
        return state;
    }

    @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return connect(state, direction, neighbor);
    }

    private static BlockState connect(BlockState state, Direction d, BlockState neighbor) {
        boolean joined = d.getAxis().isVertical() ? neighbor.getBlock() instanceof ArcFencePostBlock
                : neighbor.getBlock() instanceof ArcFenceWireBlock || ArcFenceGateBlock.joins(neighbor, d);
        return state.setValue(SIDES.get(d), joined);
    }

    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, block, from, moved);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ArcFencePostBlockEntity post) post.lookAgain();
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ArcFencePostBlockEntity(pos, state); }

    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide() && type == ModBlockEntities.ARC_FENCE_POST.get()
                ? (world, pos, s, be) -> ((ArcFencePostBlockEntity) be).serverTick() : null;
    }

    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("block.frozendawn.arc_fence_post.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
