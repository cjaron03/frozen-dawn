package com.frozendawn.defense;

import com.frozendawn.block.SweepTurretBlockEntity;
import com.frozendawn.init.ModDamageTypes;
import com.frozendawn.radiation.ReactorAdvancements;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** One sweep turret's bolts in flight. They are not entities, and a save forgets them. */
public final class TurretBolts {
    /** Eight a second, at one bolt every three ticks. */
    public static final float DAMAGE = 1.2F;
    public static final int EVERY = 3;

    private static final class Bolt {
        private final Vec3 direction;
        private final float damage;
        private final Set<Integer> struck = new HashSet<>();
        private Vec3 at;
        private double left;

        private Bolt(Vec3 at, Vec3 direction, double left, float damage) {
            this.at = at;
            this.direction = direction;
            this.left = left;
            this.damage = damage;
        }
    }

    private final List<Bolt> flying = new ArrayList<>();

    public void shoot(Vec3 from, Vec3 direction, double range, float damage) { flying.add(new Bolt(from, direction.normalize(), range, damage)); }

    public void tick(ServerLevel level, SweepTurretBlockEntity turret) {
        flying.removeIf(bolt -> {
            var to = bolt.at.add(bolt.direction.scale(Math.min(SweepAim.BOLT_SPEED, bolt.left)));
            var end = TurretSight.end(level, turret.getBlockPos(), bolt.at, to);
            melt(level, turret, bolt.at, end);
            strike(level, turret, bolt, end);
            bolt.at = to;
            bolt.left -= SweepAim.BOLT_SPEED;
            return end != to || bolt.left <= 0;
        });
    }

    /** Snow and ice in the way go, in the name of whoever placed the turret. Where that is refused they stay, and the bolt still passes. */
    private static void melt(ServerLevel level, SweepTurretBlockEntity turret, Vec3 from, Vec3 to) {
        BlockGetter.traverseBlocks(from, to, level, (world, pos) -> {
            if (!world.isLoaded(pos)) return null;
            var state = world.getBlockState(pos);
            if (TurretSight.passes(state) && state.getShape(world, pos).clip(from, to, pos) != null)
                LashWorldEffects.melt(world, turret.placer().map(placer -> FakePlayerFactory.get(world, placer)).orElseGet(() -> FakePlayerFactory.getMinecraft(world)),
                        pos.immutable(), world.getGameTime());
            return null;
        }, world -> null);
    }

    /** Everyone on this stretch, once each: a bolt goes on through. */
    private static void strike(ServerLevel level, SweepTurretBlockEntity turret, Bolt bolt, Vec3 end) {
        for (var body : level.getEntitiesOfClass(LivingEntity.class, new AABB(bolt.at, end).inflate(1),
                e -> e.isAlive() && !e.isSpectator() && e.isPickable())) {
            var box = body.getBoundingBox().inflate(body.getPickRadius());
            if (!box.contains(bolt.at) && box.clip(bolt.at, end).isEmpty() || !bolt.struck.add(body.getId())) continue;
            if (!TurretHits.allow(body, turret.getBlockPos(), level.getGameTime()) || !body.hurt(source(level, turret), bolt.damage)) continue;
            SeverLash.sear(body, 1, Sear.SEARED_II_AT - 1);
            if (body instanceof ServerPlayer player && turret.placer().filter(placer -> placer.getId().equals(player.getUUID())).isPresent())
                ReactorAdvancements.grant(player, "friendly_fire_isnt");
        }
    }

    /** Nobody's attack, but it comes from somewhere, so a shield can face it. */
    private static DamageSource source(ServerLevel level, SweepTurretBlockEntity turret) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ModDamageTypes.SWEEP_TURRET), turret.muzzle());
    }
}
