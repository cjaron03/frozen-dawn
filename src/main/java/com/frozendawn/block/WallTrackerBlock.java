package com.frozendawn.block;

import com.frozendawn.init.ModBlockEntities;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The Wall Tracker: a 1 kW grid load that scans all round, 24 blocks, every ping, and gives a redstone signal that
 * rises as the nearest mover closes. No screen: its lens lights while powered and flashes on a ping that finds a blip.
 */
public final class WallTrackerBlock extends Block implements EntityBlock {
    /** Floor or wall; the owner's Task 0 ruling (2026-12-15) gives the tracker and the floodlight this pair. */
    public static final EnumProperty<AttachFace> FACE = EnumProperty.create("face", AttachFace.class, AttachFace.FLOOR, AttachFace.WALL);
    /** On a wall, out from the wall; on a floor, toward whoever placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** The last ping found at least one blip. */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    /** The lens flash for a few ticks after a ping that found a blip. */
    public static final BooleanProperty BLINK = BooleanProperty.create("blink");

    private static final VoxelShape FLOOR = Block.box(2, 0, 2, 14, 6, 14);
    private static final VoxelShape NORTH = Block.box(2, 2, 10, 14, 14, 16), SOUTH = Block.box(2, 2, 0, 14, 14, 6),
            WEST = Block.box(10, 2, 2, 16, 14, 14), EAST = Block.box(0, 2, 2, 6, 14, 14);

    public WallTrackerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACE, AttachFace.WALL).setValue(FACING, Direction.NORTH)
                .setValue(POWERED, false).setValue(ACTIVE, false).setValue(BLINK, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACE, FACING, POWERED, ACTIVE, BLINK);
    }

    /** The face of the block it hangs on or stands on. */
    public static Direction support(BlockState state) {
        return state.getValue(FACE) == AttachFace.FLOOR ? Direction.DOWN : state.getValue(FACING).getOpposite();
    }

    @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return placement(defaultBlockState(), FACE, FACING, context);
    }

    /** Floor when placed on top of a block, facing the placer; wall when placed on a side, facing out. Never a ceiling. */
    @Nullable static BlockState placement(BlockState base, EnumProperty<AttachFace> face, DirectionProperty facing,
            BlockPlaceContext context) {
        var clicked = context.getClickedFace();
        if (clicked == Direction.DOWN) return null;
        var state = clicked == Direction.UP
                ? base.setValue(face, AttachFace.FLOOR).setValue(facing, context.getHorizontalDirection().getOpposite())
                : base.setValue(face, AttachFace.WALL).setValue(facing, clicked);
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        var side = support(state);
        var support = pos.relative(side);
        return level.getBlockState(support).isFaceSturdy(level, support, side.getOpposite());
    }

    @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == support(state) && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState() : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(FACE) == AttachFace.FLOOR) return FLOOR;
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        // Before the block entity goes, and with it this tracker's place on the network.
        if (level instanceof ServerLevel server && !next.is(this)) FloodlightBlock.callerChanged(server, pos);
        super.onRemove(state, level, pos, next, moved);
    }

    @Override protected boolean isSignalSource(BlockState state) { return true; }

    @Override protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof WallTrackerBlockEntity tracker ? tracker.signal() : 0;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new WallTrackerBlockEntity(pos, state); }

    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide() && type == ModBlockEntities.WALL_TRACKER.get()
                ? (world, pos, s, be) -> ((WallTrackerBlockEntity) be).serverTick() : null;
    }

    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("block.frozendawn.wall_tracker.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
