package com.frozendawn.block;

import com.frozendawn.init.ModItems;
import com.frozendawn.power.GridLight;
import com.frozendawn.power.PowerNetworks;
import com.frozendawn.world.HeadlampBeam;
import com.frozendawn.world.ReadyChunks;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The ORSA Floodlight: a 400 W grid light that throws a 24-block beam along its facing. In Sentinel mode it waits dark
 * and unpaid until something on its own network calls it from within 16 blocks: a wall tracker that sees a mover, or an
 * arc fence post sounding its alarm.
 */
public final class FloodlightBlock extends Block implements GridLight {
    public static final int WATTS = 400, RANGE = 24, SENTINEL_RANGE = 16;
    public static final EnumProperty<AttachFace> FACE = WallTrackerBlock.FACE;
    /** The beam's direction: out from the wall, or toward whoever stood it on the floor. */
    public static final DirectionProperty FACING = WallTrackerBlock.FACING;
    public static final BooleanProperty ENABLED = BlockStateProperties.ENABLED;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty SENTINEL = BooleanProperty.create("sentinel");
    /** A Sentinel light that has been called: it asks the grid for its 400 W, and lights once they are granted. */
    public static final BooleanProperty ALERT = BooleanProperty.create("alert");

    private static final VoxelShape FLOOR = Block.box(2, 0, 3, 14, 16, 14);
    private static final VoxelShape NORTH = Block.box(3, 3, 4, 13, 14, 16), SOUTH = Block.box(3, 3, 0, 13, 14, 12),
            WEST = Block.box(4, 3, 3, 16, 14, 13), EAST = Block.box(0, 3, 3, 12, 14, 13);
    /** Lit floodlights per level, whose beams the held-light pass lays each tick. */
    private static final Map<ServerLevel, Set<BlockPos>> LIT_LIGHTS = new WeakHashMap<>();

    public FloodlightBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACE, AttachFace.WALL).setValue(FACING, Direction.NORTH)
                .setValue(ENABLED, true).setValue(LIT, false).setValue(SENTINEL, false).setValue(ALERT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACE, FACING, ENABLED, LIT, SENTINEL, ALERT);
    }

    @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return WallTrackerBlock.placement(defaultBlockState(), FACE, FACING, context);
    }

    private static Direction support(BlockState state) {
        return state.getValue(FACE) == AttachFace.FLOOR ? Direction.DOWN : state.getValue(FACING).getOpposite();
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

    /** Where the beam leaves the lens: the housing's front face, at its centre height. */
    public static Vec3 eye(BlockPos pos, BlockState state) {
        var facing = state.getValue(FACING);
        double y = state.getValue(FACE) == AttachFace.FLOOR ? 10 / 16.0 : 8 / 16.0;
        return new Vec3(pos.getX() + 0.5 + facing.getStepX() * 0.5, pos.getY() + y, pos.getZ() + 0.5 + facing.getStepZ() * 0.5);
    }

    // ---------------------------------------------------------------- power and Sentinel

    @Override public int demandWatts(BlockState state) {
        return state.getValue(ENABLED) && (!state.getValue(SENTINEL) || state.getValue(ALERT)) ? WATTS : 0;
    }

    /**
     * Called at each grid allocation, and on its own 20-tick check for a light on no network. A Sentinel light first
     * raises ALERT, which asks for power at the next allocation, so it lights one allocation after its caller goes
     * active; it drops ALERT and goes dark at the first allocation after the caller goes quiet.
     */
    @Override public void setGridPowered(ServerLevel level, BlockPos pos, boolean powered) {
        if (!level.isLoaded(pos)) return;
        var state = level.getBlockState(pos);
        if (state.getBlock() != this) return;
        boolean wanted = state.getValue(ENABLED) && (!state.getValue(SENTINEL) || called(level, pos));
        boolean lit = powered && wanted;
        var next = state.setValue(LIT, lit).setValue(ALERT, state.getValue(SENTINEL) && wanted);
        if (next != state) level.setBlock(pos, next, 3);
        track(level, pos, lit);
    }

    /** An active wall tracker, or an arc fence post sounding its alarm, on this light's own network, within 16 blocks. */
    static boolean called(ServerLevel level, BlockPos pos) {
        for (var node : PowerNetworks.component(level, pos)) {
            if (node.equals(pos) || node.distSqr(pos) > SENTINEL_RANGE * SENTINEL_RANGE || !level.isLoaded(node)) continue;
            var state = level.getBlockState(node);
            if (state.getBlock() instanceof WallTrackerBlock && state.getValue(WallTrackerBlock.ACTIVE)) return true;
            if (level.getBlockEntity(node) instanceof ArcFencePostBlockEntity post && post.alarmed()) return true;
        }
        return false;
    }

    /**
     * A wall tracker or an arc fence post went active, quiet or away: its Sentinel lights within 16 blocks on its network decide at once, so a
     * called light asks for power at the very next allocation and a released one goes dark on this ping.
     */
    public static void callerChanged(ServerLevel level, BlockPos caller) {
        for (var node : PowerNetworks.component(level, caller)) {
            if (node.distSqr(caller) > SENTINEL_RANGE * SENTINEL_RANGE || !level.isLoaded(node)) continue;
            var state = level.getBlockState(node);
            if (state.getBlock() instanceof FloodlightBlock light && state.getValue(SENTINEL))
                light.setGridPowered(level, node, PowerNetworks.powered(level, node));
        }
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        super.onPlace(state, level, pos, previous, moved);
        if (level instanceof ServerLevel server) {
            if (!previous.is(this)) level.scheduleTick(pos, this, 20);
            track(server, pos, state.getValue(LIT));
        }
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        setGridPowered(level, pos, PowerNetworks.powered(level, pos));
        level.scheduleTick(pos, this, 20);
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (level instanceof ServerLevel server && !next.is(this)) track(server, pos, false);
        super.onRemove(state, level, pos, next, moved);
    }

    private static void track(ServerLevel level, BlockPos pos, boolean lit) {
        if (lit) LIT_LIGHTS.computeIfAbsent(level, unused -> new HashSet<>()).add(pos.immutable());
        else {
            var lights = LIT_LIGHTS.get(level);
            if (lights != null) lights.remove(pos);
        }
    }

    /** Adds every lit floodlight's beam to this tick's held-light footprint, so a changed block re-shapes it at once. */
    public static void collect(ServerLevel level, Map<BlockPos, Integer> desired) {
        var lights = LIT_LIGHTS.get(level);
        if (lights == null || lights.isEmpty()) return;
        lights.removeIf(pos -> !ReadyChunks.ready(level, pos) || !level.getBlockState(pos).hasProperty(LIT)
                || !(level.getBlockState(pos).getBlock() instanceof FloodlightBlock) || !level.getBlockState(pos).getValue(LIT));
        for (var pos : lights) {
            var state = level.getBlockState(pos);
            var facing = state.getValue(FACING);
            HeadlampBeam.project(level, eye(pos, state), new Vec3(facing.getStepX(), 0, facing.getStepZ()), RANGE)
                    .forEach((light, brightness) -> desired.merge(light, brightness, Math::max));
        }
    }

    // ---------------------------------------------------------------- switching

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.getMainHandItem().is(ModItems.CONDUIT_BINDER) || player.getOffhandItem().is(ModItems.CONDUIT_BINDER)
                || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (level instanceof ServerLevel server && !player.isSpectator()) {
            var property = player.isShiftKeyDown() ? SENTINEL : ENABLED;
            boolean on = toggle(server, pos, state, property);
            player.displayClientMessage(Component.translatable("message.frozendawn.floodlight."
                    + (property == SENTINEL ? "sentinel_" : "") + (on ? "on" : "off")), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Flips Enabled or Sentinel. The light goes dark at once and relights from the next grid allocation. */
    public static boolean toggle(ServerLevel level, BlockPos pos, BlockState state, BooleanProperty property) {
        boolean on = !state.getValue(property);
        level.setBlock(pos, state.setValue(property, on).setValue(LIT, false).setValue(ALERT, false), 3);
        track(level, pos, false);
        return on;
    }

    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("block.frozendawn.floodlight.power").withStyle(ChatFormatting.AQUA));
        text.add(Component.translatable("block.frozendawn.floodlight.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
