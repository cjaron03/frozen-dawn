package com.frozendawn.entity;

import com.frozendawn.homo.HeartEchoPolicy;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Client-only shadow figure entity used for sanity hallucinations.
 * No physics, no collision, no save — purely visual.
 */
public class ShadowFigureEntity extends Entity {

    private static final EntityDataAccessor<Boolean> DATA_IS_WATCHER =
            SynchedEntityData.defineId(ShadowFigureEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_IS_ECHO =
            SynchedEntityData.defineId(ShadowFigureEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_IS_FOUNDER =
            SynchedEntityData.defineId(ShadowFigureEntity.class, EntityDataSerializers.BOOLEAN);

    private int ticksAlive = 0;
    private boolean fading = false;
    private int fadeOutTicks = 0;
    private int maxFadeOutTicks = 20;

    public ShadowFigureEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_IS_WATCHER, false);
        builder.define(DATA_IS_ECHO, false);
        builder.define(DATA_IS_FOUNDER, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void tick() {
        super.tick(); // needed for bounding box + entity lifecycle
        ticksAlive++;

        if (fading) {
            fadeOutTicks++;
            if (fadeOutTicks >= maxFadeOutTicks) {
                discard();
            }
        }
    }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public boolean isPickable() { return false; }

    @Override
    public boolean isPushable() { return false; }

    // -- Watcher flag --

    public boolean isWatcher() {
        return entityData.get(DATA_IS_WATCHER);
    }

    public void setWatcher(boolean watcher) {
        entityData.set(DATA_IS_WATCHER, watcher);
        if (watcher) {
            entityData.set(DATA_IS_FOUNDER, false);
        }
    }

    public boolean isEcho() {
        return entityData.get(DATA_IS_ECHO);
    }

    public void setEcho(boolean echo) {
        entityData.set(DATA_IS_ECHO, echo);
        if (echo) {
            entityData.set(DATA_IS_WATCHER, false);
        } else {
            entityData.set(DATA_IS_FOUNDER, false);
        }
    }

    /** The Heart's last Echo, drawn in her outline. Only an Echo is ever hers. */
    public boolean isFounder() {
        return entityData.get(DATA_IS_FOUNDER);
    }

    public void setFounder(boolean founder) {
        entityData.set(DATA_IS_FOUNDER, founder);
        if (founder) {
            setEcho(true);
        }
    }

    // -- Fade logic --

    public void startFading() {
        if (!fading) {
            fading = true;
            fadeOutTicks = 0;
        }
    }

    public void startFading(int duration) {
        maxFadeOutTicks = duration;
        startFading();
    }

    public boolean isFading() { return fading; }

    public int getTicksAlive() { return ticksAlive; }

    public int getFadeOutTicks() { return fadeOutTicks; }

    public int getMaxFadeOutTicks() { return maxFadeOutTicks; }

    /**
     * Compute alpha for rendering: fade in over 20 ticks (40 for hers), fade out when fading, max 70%.
     */
    public float computeAlpha(float partialTick) {
        float age = ticksAlive + partialTick;
        float fadeIn = HeartEchoPolicy.fadeIn(age, isFounder());
        float fadeOut = fading ? Math.max(0.0f, 1.0f - (fadeOutTicks + partialTick) / maxFadeOutTicks) : 1.0f;
        return fadeIn * fadeOut * (isEcho() ? 0.9f : 0.7f);
    }
}
