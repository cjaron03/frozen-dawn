package com.frozendawn.block;

import com.frozendawn.defense.ArcFenceGrid;
import com.mojang.serialization.MapCodec;
import com.frozendawn.entity.ArchitectEntity;
import com.frozendawn.init.ModDamageTypes;
import com.frozendawn.init.ModSounds;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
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

    public static final float DAMAGE = 4.0F;
    public static final double KNOCKBACK = 0.6, REACH = 0.05;
    public static final int SLOW_TICKS = 60, SHOCK_GAP = 10, STUN_TICKS = 40;
    /** When each entity was last shocked, so a pinned body takes one shock every 10 ticks. Server thread only. */
    private static final Map<Entity, Long> LAST_SHOCK = new WeakHashMap<>();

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

    @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIVE)) com.frozendawn.client.ArcFenceHum.liveWire(level, pos, random);
    }

    @Override protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level instanceof ServerLevel server && state.getValue(LIVE) && entity instanceof LivingEntity living
                && touches(state, level, pos, living)) shock(server, pos, living);
    }

    /** The body's box, grown by 0.05, meets the wire's collision shape. */
    public static boolean touches(BlockState state, Level level, BlockPos pos, Entity entity) {
        AABB box = entity.getBoundingBox().inflate(REACH);
        return state.getCollisionShape(level, pos).toAabbs().stream().anyMatch(b -> b.move(pos).intersects(box));
    }

    /**
     * Shocks a living body against the live wire at pos: 4 damage with no attacker, a knockback of 0.6 away from the
     * wire, Slowness II for 60 ticks, and a 2-second stun on an Architect. Its paying post draws 1 kW more for the next
     * grid allocation. At most once every 10 ticks a body. Returns whether it shocked.
     */
    public static boolean shock(ServerLevel level, BlockPos pos, LivingEntity entity) {
        if (!entity.isAlive() || entity.isSpectator() || entity instanceof Player player && player.isCreative()) return false;
        long now = level.getGameTime();
        Long last = LAST_SHOCK.get(entity);
        if (last != null && now - last < SHOCK_GAP && now >= last) return false;
        if (!entity.hurt(level.damageSources().source(ModDamageTypes.ARC_FENCE), DAMAGE)) return false;
        LAST_SHOCK.put(entity, now);
        var centre = pos.getCenter();
        double dx = centre.x - entity.getX(), dz = centre.z - entity.getZ();
        if (dx * dx + dz * dz < 1.0E-6) dz = -1;  // straight on top: push it any way at all
        entity.knockback(KNOCKBACK, dx, dz);
        entity.hurtMarked = true;
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, 1));
        if (entity instanceof ArchitectEntity architect) architect.stunFor(STUN_TICKS);
        ArcFenceGrid.payer(level, pos).ifPresent(ArcFencePostBlockEntity::shocked);
        var at = entity.getBoundingBox().getCenter();
        level.playSound(null, at.x, at.y, at.z, ModSounds.ARC_FENCE_ZAP.get(), SoundSource.BLOCKS, 1.0F,
                0.9F + level.getRandom().nextFloat() * 0.2F);
        double sx = (centre.x + at.x) / 2, sz = (centre.z + at.z) / 2;
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, sx, at.y, sz, 24, 0.25, 0.4, 0.25, 0.4);
        return true;
    }

    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("block.frozendawn.arc_fence_wire.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
