package com.frozendawn.event;

import com.frozendawn.FrozenDawn;
import com.frozendawn.init.ModDamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/** The Lash is a cutter: armor never stops it (bypasses_armor), and shields stop half of what they would. */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID)
public final class SeverLashDamageHandler {
    private SeverLashDamageHandler() {
    }

    @SubscribeEvent
    public static void onShieldBlock(LivingShieldBlockEvent event) {
        var source = event.getDamageSource();
        if (source.is(ModDamageTypes.SEVER_LASH)) event.setBlockedDamage(event.getOriginalBlockedDamage() / 2);
        // Whatever bypasses armor bypasses shields too, so ask whether this one would stop an ordinary hit from there.
        if (source.is(ModDamageTypes.SWEEP_TURRET) && event.getEntity().isDamageSourceBlocked(
                new DamageSource(event.getEntity().damageSources().cactus().typeHolder(), source.getSourcePosition()))) {
            event.setBlocked(true);
            event.setBlockedDamage(event.getOriginalBlockedDamage() / 2);
        }
    }
}
