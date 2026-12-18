package com.frozendawn.block;

import com.frozendawn.defense.ArcFenceGrid;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Arc Fence Wire: three copper strands that connect like iron bars, to wire, posts and solid faces, and stack into a
 * taller fence. Whether it is live is decided per span ({@link ArcFenceGrid}) and kept in LIVE, so touching it only
 * reads a blockstate.
 */
public class ArcFenceWireBlock extends IronBarsBlock {
    public static final MapCodec<ArcFenceWireBlock> CODEC = simpleCodec(ArcFenceWireBlock::new);
    public static final BooleanProperty LIVE = BooleanProperty.create("live");
    public static final int MAX_ICE = 3;
    public static final IntegerProperty ICE = IntegerProperty.create("ice", 0, MAX_ICE);

    public ArcFenceWireBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIVE, false).setValue(ICE, 0));
    }

    @Override public MapCodec<? extends IronBarsBlock> codec() { return CODEC; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIVE, ICE);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : withPosts(state, context.getLevel(), context.getClickedPos());
    }

    @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        BlockState next = super.updateShape(state, direction, neighbor, level, pos, neighborPos);
        if (direction.getAxis().isHorizontal() && neighbor.getBlock() instanceof ArcFencePostBlock) {
            next = next.setValue(PROPERTY_BY_DIRECTION.get(direction), true);
        }
        return next;
    }

    /** Wire reaches out to a post beside it, as bars reach to a solid face. */
    private static BlockState withPosts(BlockState state, LevelAccessor level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(d)).getBlock() instanceof ArcFencePostBlock) {
                state = state.setValue(PROPERTY_BY_DIRECTION.get(d), true);
            }
        }
        return state;
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!level.isClientSide() && !old.is(this)) level.scheduleTick(pos, this, 1);
    }

    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, block, from, moved);
        if (!level.isClientSide()) level.scheduleTick(pos, this, 1);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        ArcFenceGrid.refreshSpan(level, pos);
    }

    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("block.frozendawn.arc_fence_wire.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
