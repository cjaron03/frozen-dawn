package com.frozendawn.defense;

import com.frozendawn.block.HighTemperatureRadiatorBlock;
import com.frozendawn.block.ReactorRadiatorBlock;
import com.frozendawn.block.SweepTurretBlock;
import com.frozendawn.power.PowerNetworks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** What cools a sweep turret: the radiators linked to a Coolant Port that touches it. */
public final class TurretCoolant {
    private TurretCoolant() {}

    /** The CFU-7 radiators that work: loaded, with a face open to the outdoors. */
    public static List<BlockPos> radiators(ServerLevel level, BlockPos turret) {
        var working = new ArrayList<BlockPos>();
        for (var side : Direction.values()) {
            var port = turret.relative(side);
            var radiators = PowerNetworks.coolantRadiators(level, port);
            if (radiators.isEmpty() || !turret.equals(cooled(level, port))) continue;
            for (var pos : radiators) if (!(level.getBlockState(pos).getBlock() instanceof HighTemperatureRadiatorBlock)
                    && ReactorRadiatorBlock.sink(level, pos).isPresent()) working.add(pos);
        }
        return List.copyOf(working);
    }

    /** A port cools one turret, the first in position order. */
    private static BlockPos cooled(ServerLevel level, BlockPos port) {
        return Arrays.stream(Direction.values()).map(port::relative).filter(level::isLoaded)
                .filter(pos -> level.getBlockState(pos).getBlock() instanceof SweepTurretBlock).min(BlockPos::compareTo).orElse(null);
    }
}
