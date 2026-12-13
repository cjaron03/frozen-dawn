package com.frozendawn.descent;

import com.frozendawn.FrozenDawn;
import com.frozendawn.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The crawl to chamber zero (CH-45) is one block high, and the game has no crawl key: a player on its floor, or
 * dropping the one block onto it, is held on their belly. Both sides run this, so the client's pose matches. Off the
 * floor the hold lets go and the game stands the player up wherever they fit.
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID)
public final class DescentCrawl {
    private DescentCrawl() {
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Pre event) {
        update(event.getEntity());
    }

    public static void update(Player player) {
        BlockPos feet = player.blockPosition();
        boolean crawling = !player.isSpectator()
                && (isFloor(player, feet.below()) || isFloor(player, feet.below(2)));
        if (crawling) {
            player.setForcedPose(Pose.SWIMMING);
        } else if (player.getForcedPose() == Pose.SWIMMING) {
            player.setForcedPose(null);
        }
    }

    private static boolean isFloor(Player player, BlockPos pos) {
        return player.level().getBlockState(pos).is(ModBlocks.DESCENT_CRAWL_FLOOR.get());
    }
}
