package com.frozendawn.block;

import com.frozendawn.defense.BarrelWear;
import com.frozendawn.init.ModBlockEntities;
import com.frozendawn.init.ModDataComponents;
import com.frozendawn.init.ModItems;
import com.frozendawn.item.TurretModuleItem;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** The ORSA ST-9 Sweep Turret: a grid load that fires bolts at what the wall trackers on its network see. */
public final class SweepTurretBlock extends Block implements EntityBlock {
    public enum Status implements StringRepresentable {
        OFF, NO_POWER, WATCHING, FIRING, OVERHEATED, WRECKED;

        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<AttachFace> FACE = WallTrackerBlock.FACE;
    /** On a wall, out from the wall; on a floor, away from whoever placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Status> STATUS = EnumProperty.create("status", Status.class);

    private static final VoxelShape FLOOR = Block.box(1, 0, 1, 15, 9, 15);
    private static final VoxelShape NORTH = Block.box(1, 1, 7, 15, 15, 16), SOUTH = Block.box(1, 1, 0, 15, 15, 9),
            WEST = Block.box(7, 1, 1, 16, 15, 15), EAST = Block.box(0, 1, 1, 9, 15, 15);

    public SweepTurretBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACE, AttachFace.FLOOR).setValue(FACING, Direction.NORTH)
                .setValue(STATUS, Status.OFF));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACE, FACING, STATUS);
    }

    @Nullable @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = WallTrackerBlock.placement(defaultBlockState(), FACE, FACING, context);
        return state == null || state.getValue(FACE) == AttachFace.WALL ? state : state.setValue(FACING, context.getHorizontalDirection());
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer instanceof Player player && level.getBlockEntity(pos) instanceof SweepTurretBlockEntity turret)
            turret.placedBy(player.getGameProfile());
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        var side = support(state);
        var support = pos.relative(side);
        return level.getBlockState(support).isFaceSturdy(level, support, side.getOpposite());
    }

    private static Direction support(BlockState state) {
        return state.getValue(FACE) == AttachFace.FLOOR ? Direction.DOWN : state.getValue(FACING).getOpposite();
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

    /** Its modules drop however it goes, a wreck's too. */
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof SweepTurretBlockEntity turret)
            Containers.dropContents(level, pos, turret.moduleSlots());
        super.onRemove(state, level, pos, next, moving);
    }

    /** Coil scrap mends a worn barrel. */
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.SUPERCONDUCTING_COIL_SCRAP.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide() && !player.isSpectator() && level.getBlockEntity(pos) instanceof SweepTurretBlockEntity turret) {
            if (turret.repair()) {
                stack.consume(1, player);
                player.displayClientMessage(Component.translatable("message.frozendawn.sweep_turret.repaired",
                        BarrelWear.percent(turret.wear())), true);
            } else player.displayClientMessage(Component.translatable("message.frozendawn.sweep_turret."
                    + (turret.wrecked() ? "wrecked" : "whole")), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        var held = player.getMainHandItem();
        if (player.getOffhandItem().is(ModItems.CONDUIT_BINDER) || !held.isEmpty() && !(held.getItem() instanceof TurretModuleItem) && !held.is(ModItems.ARCHITECT_SOUL))
            return InteractionResult.PASS;
        if (!level.isClientSide() && !player.isSpectator() && level.getBlockEntity(pos) instanceof SweepTurretBlockEntity turret) {
            if (turret.wrecked()) player.displayClientMessage(Component.translatable("message.frozendawn.sweep_turret.wrecked"), true);
            else if (player.isShiftKeyDown()) {
                turret.setArmed(!turret.armed());
                player.displayClientMessage(Component.translatable("message.frozendawn.sweep_turret."
                        + (turret.armed() ? "armed" : "disarmed")), true);
            } else player.openMenu(turret, buffer -> SweepTurretMenu.open(buffer, turret));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SweepTurretBlockEntity(pos, state); }

    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide() && type == ModBlockEntities.SWEEP_TURRET.get()
                ? (world, pos, s, be) -> ((SweepTurretBlockEntity) be).serverTick() : null;
    }

    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("block.frozendawn.sweep_turret.power").withStyle(ChatFormatting.GRAY));
        text.add(Component.translatable("block.frozendawn.sweep_turret.hint").withStyle(ChatFormatting.DARK_GRAY));
        int wear = stack.getOrDefault(ModDataComponents.BARREL_WEAR.get(), 0);
        if (wear > 0) text.add(Component.translatable("block.frozendawn.sweep_turret.barrel", BarrelWear.percent(wear)).withStyle(ChatFormatting.RED));
    }
}
