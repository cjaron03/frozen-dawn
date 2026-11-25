package com.frozendawn.descent;

import com.frozendawn.event.WorldTickHandler;
import com.frozendawn.init.ModBlockEntities;
import com.frozendawn.init.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Chamber zero's drip (CH-45, CH-46). Once a second it looks for a player who is not spectating: within
 * {@link #LISTEN_RADIUS} it plays the icicle clip unless one is already running, and within {@link #ENTER_RADIUS}
 * it grants {@code To You, 200,000 Years Ago}. With no one near it plays nothing.
 */
public final class DescentDripBlockEntity extends BlockEntity {
    /** The icicle clip's length in ticks, rounded up; no clip starts while one runs. */
    public static final int CLIP_TICKS = 507;
    public static final int LISTEN_RADIUS = 8;
    public static final int ENTER_RADIUS = 6;
    public static final String ADVANCEMENT = "to_you_200000_years_ago";
    private static final int CHECK_TICKS = 20;
    private long quietUntil;

    public DescentDripBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DESCENT_DRIP.get(), pos, state);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, DescentDripBlockEntity drip) {
        if (level instanceof ServerLevel server && server.getGameTime() % CHECK_TICKS == 0) drip.check(server);
    }

    /** One check: grants the advancement to whoever is within reach, and starts the clip if someone listens. */
    public boolean check(ServerLevel level) {
        Vec3 at = worldPosition.getCenter();
        boolean listener = false;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            double distance = player.position().distanceTo(at);
            if (distance <= LISTEN_RADIUS) listener = true;
            if (distance <= ENTER_RADIUS) WorldTickHandler.grantAdvancement(player, ADVANCEMENT);
        }
        long now = level.getGameTime();
        if (!listener || now < quietUntil) return false;
        quietUntil = now + CLIP_TICKS;
        setChanged();
        level.playSound(null, worldPosition, ModSounds.DESCENT_ICICLE.value(), SoundSource.AMBIENT, 1.0F, 1.0F);
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("quiet_until", quietUntil);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        quietUntil = tag.getLong("quiet_until");
    }
}
