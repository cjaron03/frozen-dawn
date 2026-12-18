package com.frozendawn.item;

import com.frozendawn.defense.PlayerSteps;
import com.frozendawn.defense.TrackerGlitch;
import com.frozendawn.defense.TrackerScan;
import com.frozendawn.event.WorldTickHandler;
import com.frozendawn.init.ModDataComponents;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;

/**
 * The ORSA MT-2 Proximity Tracker. Use switches it on; while on and held in either hand it pays 0.5 kW from carried
 * Power Cells and scans a 120-degree arc ahead, 32 blocks, every ping. The client draws the screen and plays the beep
 * from its own copy of the same scan.
 */
public final class ProximityTrackerItem extends Item {
    public static final int WATTS = 500, JOULES_PER_TICK = WATTS / 20, RANGE = 32;
    public static final double ARC_DEGREES = 120;
    /** Signal's Moving: a blip this near whose mover the holder cannot see. Game Over, Man: more blips than this. */
    public static final int UNSEEN_RANGE = 5, CROWD = 8;

    public ProximityTrackerItem(Properties properties) { super(properties); }

    public static boolean on(ItemStack stack) { return stack.getOrDefault(ModDataComponents.TRACKER_ON.get(), false); }
    public static boolean powered(ItemStack stack) { return stack.getOrDefault(ModDataComponents.TRACKER_POWERED.get(), false); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            boolean on = !on(stack);
            stack.set(ModDataComponents.TRACKER_ON.get(), on);
            if (!on) stack.set(ModDataComponents.TRACKER_POWERED.get(), false);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        boolean held = player.getMainHandItem() == stack || player.getOffhandItem() == stack;
        boolean powered = held && on(stack) && PowerCellItem.pay(player, JOULES_PER_TICK);
        if (powered != powered(stack)) stack.set(ModDataComponents.TRACKER_POWERED.get(), powered);
        if (powered && TrackerScan.isPing(level.getGameTime()) && player instanceof ServerPlayer holder) award(holder, ping(level, holder));
    }

    /**
     * One ping as the holder sees it: the real blips the stillpoint glitch left, and the snow's noise, which the screen
     * cannot tell apart but nothing else counts.
     */
    public record Ping(List<TrackerScan.Blip> real, List<TrackerScan.Blip> noise, boolean glitch, List<Entity> entities) {
        public List<TrackerScan.Blip> shown() {
            if (noise.isEmpty()) return real;
            var all = new ArrayList<TrackerScan.Blip>(real);
            all.addAll(noise);
            all.sort(Comparator.comparingDouble(TrackerScan.Blip::distance));
            return all;
        }

        public Entity entity(TrackerScan.Blip blip) { return entities.get(blip.mover()); }
    }

    /** This tick's ping for a holder: the arc on their look, 32 blocks. Both sides draw the same blips. */
    public static Ping ping(Level level, Player holder) {
        var entities = nearby(level, holder, RANGE);
        var real = TrackerScan.blips(movers(entities), holder.position(), holder.getLookAngle(), ARC_DEGREES, RANGE);
        long index = Math.floorDiv(level.getGameTime(), TrackerScan.PING_TICKS);
        boolean glitch = TrackerGlitch.near(level, holder.position());
        if (glitch) real = real.stream().filter(b -> !TrackerScan.dropped(index, key(entities.get(b.mover())))).toList();
        List<TrackerScan.Blip> noise = List.of();
        if (snowing(level, holder.blockPosition())) {
            var random = RandomSource.create(index * 0x9E3779B97F4A7C15L ^ key(holder));
            noise = TrackerScan.noise(random, random.nextInt(3), ARC_DEGREES);
        }
        return new Ping(real, noise, glitch, entities);
    }

    /** The blips on the holder's screen this tick. */
    public static List<TrackerScan.Blip> scan(Level level, Player holder) {
        return ping(level, holder).shown();
    }

    /** Snow falls at the holder: it is raining, and the biome there snows. */
    public static boolean snowing(Level level, BlockPos pos) {
        return level.isRaining() && level.getBiome(pos).value().getPrecipitationAt(pos) == Biome.Precipitation.SNOW;
    }

    /** The same key for an entity on both sides. */
    public static long key(Entity entity) {
        var id = entity.getUUID();
        return id.getMostSignificantBits() ^ id.getLeastSignificantBits();
    }

    /** Signal's Moving and Game Over, Man, from real blips only: noise is never proof of anything. */
    static void award(ServerPlayer holder, Ping ping) {
        if (ping.real().size() > CROWD) WorldTickHandler.grantAdvancement(holder, "game_over_man");
        for (var blip : ping.real())
            if (blip.distance() <= UNSEEN_RANGE && !holder.hasLineOfSight(ping.entity(blip))) {
                WorldTickHandler.grantAdvancement(holder, "signals_moving");
                break;
            }
    }

    /** Everything the scan considers round an entity, in the order {@link #movers} lists them. */
    public static List<Entity> nearby(Level level, Entity holder, double range) {
        return level.getEntities(holder, holder.getBoundingBox().inflate(range),
                e -> !e.isSpectator() && !holder.isPassengerOfSameVehicle(e) && !e.hasPassenger(holder));
    }

    public static List<TrackerScan.Mover> movers(Level level, Entity holder, double range) {
        return movers(nearby(level, holder, range));
    }

    public static List<TrackerScan.Mover> movers(List<Entity> entities) {
        var out = new ArrayList<TrackerScan.Mover>(entities.size());
        for (var e : entities)
            out.add(new TrackerScan.Mover(e.position(), lastPos(e), e.getBbWidth(), e.getBbHeight(),
                    e instanceof ItemEntity || e instanceof FallingBlockEntity));
        return out;
    }

    /**
     * Where the entity stood a tick ago. A server player's step is measured against {@link PlayerSteps}. An entity whose
     * chunk does not tick entities keeps the last step it took, so it counts as standing where it is.
     */
    private static Vec3 lastPos(Entity e) {
        if (e.level() instanceof ServerLevel level && !level.isPositionEntityTicking(e.blockPosition())) return e.position();
        if (e instanceof ServerPlayer player) return PlayerSteps.last(player);
        return new Vec3(e.xo, e.yo, e.zo);
    }

    @Override public boolean shouldCauseReequipAnimation(ItemStack from, ItemStack to, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(from, to);
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("item.frozendawn.proximity_tracker.model").withStyle(ChatFormatting.GRAY));
        text.add(Component.translatable(on(stack) ? "item.frozendawn.proximity_tracker.on" : "item.frozendawn.proximity_tracker.off")
                .withStyle(on(stack) ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));
        text.add(Component.translatable("item.frozendawn.proximity_tracker.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
