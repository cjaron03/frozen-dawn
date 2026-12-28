package com.frozendawn.defense;

import com.frozendawn.FrozenDawn;
import com.frozendawn.entity.ArchitectEntity;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.world.CombustionAtmosphere;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

/**
 * What the beam does to the blocks it lands on, server only. Snow and plain ice flash to steam at once, leaving no
 * meltwater to flood a room; packed and blue ice melt, and stone scorches, only under a held beam ({@link BlockHeat}).
 * Where there is oxygen it sets wood and other fuel alight; in vacuum nothing burns. The Master Architect's Last Wall
 * stands, and every change must pass the protection a player's block break does. A refused block is not asked again
 * for a second, so a beam resting on protected ground does not post an event every tick.
 */
public final class LashWorldEffects {
    public static final TagKey<Block> SCORCHES = BlockTags.create(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "sever_lash_scorches"));
    private static final int INSTANT = 0, UNAFFECTED = -1, MAX_TRACKED = 4096, REFUSAL_TICKS = 20;
    private record Heat(int heat, long last) {}
    private static final Map<ServerLevel, Map<BlockPos, Heat>> HEAT = new WeakHashMap<>();
    /** Who was refused which block: what is closed to a turret's placer may be open to a player with a Lash. */
    private record Refusal(UUID actor, BlockPos pos) {}
    /** When each may ask again. */
    private static final Map<ServerLevel, Map<Refusal, Long>> REFUSED = new WeakHashMap<>();
    private LashWorldEffects() {}

    /** {@code hits}: each block a ray landed on this tick, with the face it struck. */
    static void land(ServerLevel level, ServerPlayer player, Map<BlockPos, Direction> hits, long now) {
        if (hits.isEmpty()) return;
        var heat = HEAT.computeIfAbsent(level, k -> new HashMap<>());
        List<ArchitectEntity> masters = null;
        for (var hit : hits.entrySet()) {
            var pos = hit.getKey(); var face = hit.getValue(); var state = level.getBlockState(pos);
            int dwell = dwell(state);
            var flame = pos.relative(face);
            boolean fuel = dwell == UNAFFECTED && CombustionAtmosphere.canBurnAt(level, flame) && catches(level, pos, state, face, flame, player.getDirection());
            if (dwell == UNAFFECTED && !fuel) continue;
            if (refused(level, player, pos, now)) continue;
            if (state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE)) {
                if (masters == null) masters = masters(level, player.getBoundingBox().inflate(SeverLash.REACH));
                if (lastWall(masters, pos)) continue;
            }
            if (dwell > INSTANT) {
                var was = heat.get(pos);
                int held = BlockHeat.land(was == null ? 0 : was.heat(), was == null ? now : was.last(), now);
                if (!BlockHeat.gives(held, dwell)) { heat.put(pos.immutable(), new Heat(held, now)); continue; }
                heat.remove(pos);
            }
            if (fuel) { if (!ignite(level, player, pos, state, flame, face)) refuse(level, player, pos, now); continue; }
            if (!mayBreak(level, player, pos, state, now)) continue;
            boolean air = CombustionAtmosphere.canBurnAt(level, flame);
            if (state.is(SCORCHES)) {
                level.setBlock(pos, ModBlocks.SCORCHED_GROUND.get().defaultBlockState(), Block.UPDATE_ALL);
                if (air) puff(level, flame, ParticleTypes.SMOKE);
            } else {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                if (air) puff(level, pos, ParticleTypes.CLOUD);
            }
        }
        if (heat.size() > MAX_TRACKED) heat.values().removeIf(h -> BlockHeat.cold(h.heat(), h.last(), now));
    }

    /** What one of a sweep turret's bolts does to a block it crosses: snow and plain ice flash to steam, and nothing
     * else changes, except that Beam II's bolts take {@code packed} ice too. {@code actor} stands for whoever placed the turret.
     * @return true when the block is gone. */
    static boolean melt(ServerLevel level, ServerPlayer actor, BlockPos pos, long now, boolean packed) {
        var state = level.getBlockState(pos);
        boolean thick = packed && state.is(Blocks.PACKED_ICE);
        if (!thick && dwell(state) != INSTANT || refused(level, actor, pos, now)) return false;
        if ((thick || state.is(Blocks.ICE)) && lastWall(masters(level, new AABB(pos)), pos)) return false;
        if (!mayBreak(level, actor, pos, state, now)) return false;
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        if (CombustionAtmosphere.canBurnAt(level, pos)) puff(level, pos, ParticleTypes.CLOUD);
        return true;
    }

    private static List<ArchitectEntity> masters(ServerLevel level, AABB around) {
        return level.getEntitiesOfClass(ArchitectEntity.class, around.inflate(32), ArchitectEntity::isHearthMasterArchitect);
    }

    private static boolean lastWall(List<ArchitectEntity> masters, BlockPos pos) { return masters.stream().anyMatch(m -> m.holdsLastWall(pos)); }

    private static boolean refused(ServerLevel level, ServerPlayer actor, BlockPos pos, long now) {
        var until = REFUSED.getOrDefault(level, Map.of()).get(new Refusal(actor.getUUID(), pos));
        return until != null && now < until && until - now <= REFUSAL_TICKS;
    }

    private static void refuse(ServerLevel level, ServerPlayer actor, BlockPos pos, long now) {
        var refused = REFUSED.computeIfAbsent(level, k -> new HashMap<>());
        refused.put(new Refusal(actor.getUUID(), pos.immutable()), now + REFUSAL_TICKS);
        if (refused.size() > MAX_TRACKED) refused.values().removeIf(until -> now >= until || until - now > REFUSAL_TICKS);
    }

    /** Asks as a player's block break would, and remembers a no. */
    private static boolean mayBreak(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockState state, long now) {
        if (level.mayInteract(actor, pos) && !CommonHooks.fireBlockBreak(level, actor.gameMode.getGameModeForPlayer(), actor, pos, state).isCanceled()) return true;
        refuse(level, actor, pos, now);
        return false;
    }

    /** Ticks of held beam before the block gives way, {@code INSTANT}, or {@code UNAFFECTED}. */
    private static int dwell(BlockState state) {
        if (state.is(BlockTags.SNOW) || state.is(Blocks.SNOW) || state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE)) return INSTANT;
        if (state.is(Blocks.PACKED_ICE)) return BlockHeat.PACKED_ICE_TICKS;
        if (state.is(Blocks.BLUE_ICE)) return BlockHeat.BLUE_ICE_TICKS;
        if (state.is(SCORCHES)) return BlockHeat.STONE_TICKS;
        return UNAFFECTED;
    }

    private static boolean catches(ServerLevel level, BlockPos pos, BlockState state, Direction face, BlockPos flame, Direction facing) {
        if (CampfireBlock.canLight(state) || CandleBlock.canLight(state) || CandleCakeBlock.canLight(state)) return true;
        return state.isFlammable(level, pos, face) && BaseFireBlock.canBePlacedAt(level, flame, facing);
    }

    /** Lights a campfire or candle in place, or sets fire in the cell the beam crossed. Like flint and steel, the
     * player must be allowed at the struck block, and it counts as placing a block where the change goes: the write is
     * captured as NeoForge does for item placement, so a refused place event reverts it before any neighbour hears. */
    /** @return false when protection refused it. */
    private static boolean ignite(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, BlockPos flame, Direction face) {
        boolean lights = state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT);
        var at = lights ? pos : flame;
        var mode = player.gameMode.getGameModeForPlayer();
        if (!level.mayInteract(player, pos) || !level.mayInteract(player, at) || player.blockActionRestricted(level, at, mode)) return false;
        var placed = lights ? state.setValue(BlockStateProperties.LIT, true) : BaseFireBlock.getState(level, flame);
        level.captureBlockSnapshots = true;
        level.setBlock(at, placed, Block.UPDATE_ALL_IMMEDIATE);
        level.captureBlockSnapshots = false;
        var captured = List.copyOf(level.capturedBlockSnapshots);
        level.capturedBlockSnapshots.clear();
        if (captured.isEmpty()) return true;
        var before = captured.get(0);
        if (EventHooks.onBlockPlace(player, before, face)) {
            level.restoringBlockSnapshots = true;
            before.restore(before.getFlags() | Block.UPDATE_CLIENTS);
            level.restoringBlockSnapshots = false;
            return false;
        }
        var now = level.getBlockState(at);
        now.onPlace(level, at, before.getState(), false);
        level.markAndNotifyBlock(at, level.getChunkAt(at), before.getState(), now, before.getFlags(), 512);
        return true;
    }

    private static void puff(ServerLevel level, BlockPos at, net.minecraft.core.particles.SimpleParticleType type) {
        level.sendParticles(type, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 2, .2, .2, .2, .01);
    }
}
