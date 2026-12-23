package com.frozendawn.block;

import com.frozendawn.defense.ArcFenceGrid;
import com.frozendawn.defense.ArcFenceBolt;
import com.frozendawn.defense.ArcFenceIcing;
import com.frozendawn.network.ArcFenceZapPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import com.mojang.serialization.MapCodec;
import com.frozendawn.entity.ArchitectEntity;
import com.frozendawn.init.ModDamageTypes;
import com.frozendawn.init.ModSounds;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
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

    /** A paid Resistive Heater this many blocks or nearer keeps the wire clear of ice. */
    public static final int HEATER_REACH = 4;

    public static final float DAMAGE = 4.0F;
    public static final double KNOCKBACK = 0.6, REACH = 0.05;
    /** Live wire arcs to an Architect this close, so one cannot scaffold up beside the fence (owner, 2026-12-17). */
    public static final double ARC_REACH = 1.0;
    /** It arcs to a hostile mob this close: one that stops against a post never touches the wire (owner, 2026-12-22). */
    public static final double MOB_ARC_REACH = 0.5;
    /**
     * After any shock, the next arc to an Architect that isn't touching waits this long, a fresh roll each time. Tuned on
     * a lone Architect against a two-high fence: always 35 or less and none got over, always 45 or more and all did;
     * rolled, about one in three does.
     */
    public static final int ARC_REST_MIN = 20, ARC_REST_MAX = 50;
    public static final int SLOW_TICKS = 60, SHOCK_GAP = 10, STUN_TICKS = 40, STUN_REST = 100;
    /** When each entity was last shocked, so a pinned body takes one shock every 10 ticks. Server thread only. */
    private static final Map<Entity, Long> LAST_SHOCK = new WeakHashMap<>();
    /** When each Architect's last fence stun began. */
    private static final Map<Entity, Long> LAST_STUN = new WeakHashMap<>();
    /** When live wire may next arc to each Architect. */
    private static final Map<Entity, Long> NEXT_ARC = new WeakHashMap<>();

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
        if (direction.getAxis().isHorizontal() && reachesTo(neighbor, direction)) {
            next = next.setValue(PROPERTY_BY_DIRECTION.get(direction), true);
        }
        return next;
    }

    /** Wire reaches out to a post beside it, or a gate's end, as bars reach to a solid face. */
    private static boolean reachesTo(BlockState neighbor, Direction d) {
        return neighbor.getBlock() instanceof ArcFencePostBlock || ArcFenceGateBlock.joins(neighbor, d);
    }

    private static BlockState withPosts(BlockState state, LevelAccessor level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (reachesTo(level.getBlockState(pos.relative(d)), d)) {
                state = state.setValue(PROPERTY_BY_DIRECTION.get(d), true);
            }
        }
        return state;
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        // New wire, or ice reaching or leaving a full sheet, changes the span: look at it again.
        if (!level.isClientSide() && (!old.is(this) || sheeted(old) != sheeted(state))) level.scheduleTick(pos, this, 1);
    }

    private static boolean sheeted(BlockState state) {
        return state.getValue(ICE) == MAX_ICE;
    }

    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        ArcFenceIcing.randomTick(level, pos, state);
    }

    /** A pickaxe or shovel knocks the ice off, and on live wire the user takes the shock. */
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(ICE) == 0 || !(stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS))) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server) {
            server.setBlock(pos, state.setValue(ICE, 0), UPDATE_CLIENTS);
            server.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F);
            var centre = pos.getCenter();
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                    centre.x, centre.y, centre.z, 12 * state.getValue(ICE), 0.3, 0.4, 0.3, 0.05);
            if (shocks(state)) shock(server, pos, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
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

    @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIVE)) com.frozendawn.client.ArcFenceHum.liveWire(level, pos, random);
    }

    @Override protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        contact(state, level, pos, entity);
    }

    /** Whether touching this state shocks: live wire, or a live gate that is shut. */
    public static boolean shocks(BlockState state) {
        return state.getBlock() instanceof ArcFenceWireBlock ? state.getValue(LIVE)
                : state.getBlock() instanceof ArcFenceGateBlock && state.getValue(LIVE) && !state.getValue(ArcFenceGateBlock.OPEN);
    }

    /** An entity in this wire's or gate's block: shocks it if it touches. */
    static void contact(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level instanceof ServerLevel server && shocks(state) && entity instanceof LivingEntity living
                && touches(state, level, pos, living)) shock(server, pos, living);
    }

    /** The body's box, grown by 0.05, meets the wire's collision shape. */
    public static boolean touches(BlockState state, Level level, BlockPos pos, Entity entity) {
        return touches(state, level, pos, entity, REACH);
    }

    /** The body's box, grown by reach, meets the wire's collision shape. */
    public static boolean touches(BlockState state, Level level, BlockPos pos, Entity entity, double reach) {
        AABB box = entity.getBoundingBox().inflate(reach);
        return state.getCollisionShape(level, pos).toAabbs().stream().anyMatch(b -> b.move(pos).intersects(box));
    }

    /** Whether an arc may reach this Architect yet; touching the wire shocks it either way. */
    public static boolean mayArc(ArchitectEntity architect) {
        Long next = NEXT_ARC.get(architect);
        long now = architect.level().getGameTime();
        return next == null || now >= next || next - now > ARC_REST_MAX;
    }

    /** Stuns, but not within {@link #STUN_REST} of the last stun's start: held on the wire, it still gets to act. */
    private static void stun(ArchitectEntity architect, long now) {
        Long last = LAST_STUN.get(architect);
        if (last != null && now - last < STUN_REST && now >= last) return;
        architect.stunFor(STUN_TICKS);
        LAST_STUN.put(architect, now);
    }

    /**
     * Shocks a living body against the live wire at pos: 4 damage with no attacker, a knockback of 0.6 away from the
     * wire, Slowness II for 60 ticks, and a 2-second stun on an Architect, at most one in 5 seconds. Its paying post
     * draws 1 kW more for the next grid allocation. At most once every 10 ticks a body. Returns whether it shocked.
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
        if (entity instanceof ArchitectEntity architect) {
            stun(architect, now);
            NEXT_ARC.put(architect, now + level.getRandom().nextIntBetweenInclusive(ARC_REST_MIN, ARC_REST_MAX));
        }
        ArcFenceGrid.payer(level, pos).ifPresent(ArcFencePostBlockEntity::shocked);
        var at = entity.getBoundingBox().getCenter();
        level.playSound(null, at.x, at.y, at.z, ModSounds.ARC_FENCE_ZAP.get(), SoundSource.BLOCKS, 1.0F,
                0.9F + level.getRandom().nextFloat() * 0.2F);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new ArcFenceZapPayload(zapOrigin(level, pos, at).toVector3f(), entity.getId()));
        return true;
    }

    /** Where the zap's bolt leaves this wire for a body centred at body. */
    public static Vec3 zapOrigin(Level level, BlockPos pos, Vec3 body) {
        var boxes = level.getBlockState(pos).getCollisionShape(level, pos).toAabbs().stream().map(b -> b.move(pos)).toList();
        return ArcFenceBolt.origin(boxes, body);
    }

    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("block.frozendawn.arc_fence_wire.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
