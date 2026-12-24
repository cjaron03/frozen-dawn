package com.frozendawn.defense;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.SweepTurretBlockEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Which sweep turrets are hurting whom: at most two at a time, and the last of them gets the kill. */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID)
public final class TurretHits {
    private static final int AT_ONCE = 2, HOLDS_TICKS = 20, KILL_TICKS = 100;

    private static final class Record {
        private final Map<BlockPos, Long> turrets = new HashMap<>();
        private BlockPos last;
        private long at;
    }

    private static final Map<LivingEntity, Record> BODIES = new WeakHashMap<>();

    private TurretHits() {}

    /** Whether this turret's bolt may hurt this body now. One that may holds its place for a second. */
    public static boolean allow(LivingEntity body, BlockPos turret, long now) {
        var record = BODIES.computeIfAbsent(body, b -> new Record());
        record.turrets.values().removeIf(hit -> now - hit > HOLDS_TICKS);
        if (!record.turrets.containsKey(turret) && record.turrets.size() >= AT_ONCE) return false;
        record.turrets.put(turret, now);
        record.last = turret;
        record.at = now;
        return true;
    }

    /** The turret that hurt this body last, for five seconds after. */
    public static Optional<BlockPos> lastTurret(LivingEntity body, long now) {
        var record = BODIES.get(body);
        return record == null || now - record.at > KILL_TICKS ? Optional.empty() : Optional.of(record.last);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        lastTurret(event.getEntity(), level.getGameTime()).ifPresent(pos -> {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof SweepTurretBlockEntity turret) turret.countKill();
        });
    }
}
