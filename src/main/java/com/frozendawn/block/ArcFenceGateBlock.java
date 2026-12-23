package com.frozendawn.block;

import com.frozendawn.defense.ArcFenceGrid;
import com.frozendawn.init.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Arc Fence Gate: one block wide and two high, two leaves of strands that carry the span like two wires. Paid by the
 * grid, it opens for an ORSA ID Badge ({@link ArcFenceGateBlockEntity}, in the lower half); unpaid, it stays as it was
 * left and an empty hand works it. Open, its own two blocks do not shock.
 */
public final class ArcFenceGateBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<ArcFenceGateBlock> CODEC = simpleCodec(ArcFenceGateBlock::new);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /** The grid pays for it: its badge reader is lit. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** The span it stands in is live, as {@link ArcFenceGrid} writes it for wire. */
    public static final BooleanProperty LIVE = ArcFenceWireBlock.LIVE;
    private static final VoxelShape SHUT_X = Block.box(0, 0, 7, 16, 16, 9), SHUT_Z = Block.box(7, 0, 0, 9, 16, 16);

    public ArcFenceGateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(OPEN, false).setValue(POWERED, false).setValue(LIVE, false));
    }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, OPEN, POWERED, LIVE);
    }

    /** Whether this state is a gate whose ends point along d, so wire and posts there reach out to it. */
    public static boolean joins(BlockState state, Direction d) {
        return state.getBlock() instanceof ArcFenceGateBlock && d.getAxis().isHorizontal()
                && state.getValue(FACING).getAxis() != d.getAxis();
    }

    /** The lower half's position, given either half's. */
    public static BlockPos lower(BlockState state, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
    }

    /** Changes both halves of the gate whose lower half is at pos, without waking the neighbors. */
    static void setBoth(Level level, BlockPos lower, UnaryOperator<BlockState> change) {
        for (BlockPos pos : List.of(lower, lower.above())) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof ArcFenceGateBlock) ArcFenceGrid.setQuietly(level, pos, change.apply(state));
        }
    }

    /** Opens or shuts the gate whose lower half is at pos. It never shuts on a body; returns whether it moved. */
    static boolean swing(Level level, BlockPos lower, boolean open) {
        if (level.getBlockState(lower).getValue(OPEN) == open || !open && blocked(level, lower)) return false;
        setBoth(level, lower, state -> state.setValue(OPEN, open));
        level.playSound(null, lower, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 1.2F);
        return true;
    }

    /** The gate's two blocks, given its lower half. */
    static AABB doorway(BlockPos lower) {
        return new AABB(lower).expandTowards(0, 1, 0);
    }

    private static boolean blocked(Level level, BlockPos lower) {
        return !level.getEntitiesOfClass(LivingEntity.class, doorway(lower), body -> body.isAlive() && !body.isSpectator()).isEmpty();
    }

    // ---------------------------------------------------------------- placing and breaking

    @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(context)) return null;
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), UPDATE_ALL);
    }

    /** Either half goes with the other. */
    @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        boolean partner = direction == (half == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN);
        return partner && !(neighbor.is(this) && neighbor.getValue(HALF) != half) ? Blocks.AIR.defaultBlockState() : state;
    }

    /** The lower half drops the gate: a hand that earns no drop takes it away first, as with a door. */
    @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && state.getValue(HALF) == DoubleBlockHalf.UPPER
                && (player.isCreative() || !player.hasCorrectToolForDrops(state, level, pos))) {
            BlockPos below = pos.below();
            BlockState lower = level.getBlockState(below);
            if (lower.is(this) && lower.getValue(HALF) == DoubleBlockHalf.LOWER) {
                level.setBlock(below, Blocks.AIR.defaultBlockState(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, below, Block.getId(lower));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    // ---------------------------------------------------------------- the span

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!level.isClientSide() && !old.is(this)) level.scheduleTick(pos, this, 1);
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!level.isClientSide() && !next.is(this)) ArcFenceGrid.broken(level, pos);
        super.onRemove(state, level, pos, next, moved);
    }

    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, block, from, moved);
        if (!level.isClientSide()) level.scheduleTick(pos, this, 1);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        ArcFenceGrid.refreshSpan(level, pos);
    }

    @Override protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        ArcFenceWireBlock.contact(state, level, pos, entity);
    }

    @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (ArcFenceWireBlock.shocks(state)) com.frozendawn.client.ArcFenceHum.liveWire(level, pos, random);
    }

    // ---------------------------------------------------------------- the gate

    /** Unpaid, an empty hand swings it. Paid, only the badge reader does. */
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(POWERED) || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide()) swing(level, lower(state, pos), !state.getValue(OPEN));
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        if (!state.getValue(OPEN)) return facing.getAxis() == Direction.Axis.Z ? SHUT_X : SHUT_Z;
        // The leaves stand folded back from the front, one against each side, and keep a body off the live wire there.
        return switch (facing) {
            case SOUTH -> Shapes.or(Block.box(0, 0, 0, 2, 16, 9), Block.box(14, 0, 0, 16, 16, 9));
            case EAST -> Shapes.or(Block.box(0, 0, 0, 9, 16, 2), Block.box(0, 0, 14, 9, 16, 16));
            case WEST -> Shapes.or(Block.box(7, 0, 0, 16, 16, 2), Block.box(7, 0, 14, 16, 16, 16));
            default -> Shapes.or(Block.box(0, 0, 7, 2, 16, 16), Block.box(14, 0, 7, 16, 16, 16));
        };
    }

    @Override protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type != PathComputationType.WATER && state.getValue(OPEN);
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new ArcFenceGateBlockEntity(pos, state) : null;
    }

    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide() && type == ModBlockEntities.ARC_FENCE_GATE.get()
                ? (world, pos, s, be) -> ((ArcFenceGateBlockEntity) be).serverTick() : null;
    }

    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("block.frozendawn.arc_fence_gate.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
