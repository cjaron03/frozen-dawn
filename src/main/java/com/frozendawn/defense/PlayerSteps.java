package com.frozendawn.defense;

import com.frozendawn.FrozenDawn;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Where each player stood at the end of the last server tick. A player's move packets are handled between ticks, and
 * the server resets the player's old position before anything in the tick looks, so {@code xo} never shows a step;
 * the trackers compare against this instead.
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID)
public final class PlayerSteps {
    private static Map<ServerPlayer, Vec3> last = new IdentityHashMap<>();

    private PlayerSteps() {}

    /** Where the player stood a tick ago, or where it stands now if it was not here then. */
    public static Vec3 last(ServerPlayer player) {
        return last.getOrDefault(player, player.position());
    }

    @SubscribeEvent public static void record(ServerTickEvent.Post event) {
        var next = new IdentityHashMap<ServerPlayer, Vec3>();
        for (var level : event.getServer().getAllLevels())
            for (var player : level.players()) next.put(player, player.position());
        last = next;
    }
}
