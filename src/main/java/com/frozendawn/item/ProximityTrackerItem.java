package com.frozendawn.item;

import com.frozendawn.block.WallTrackerBlock;
import com.frozendawn.block.WallTrackerBlockEntity;
import com.frozendawn.defense.PlayerSteps;
import com.frozendawn.defense.TrackerDot;
import com.frozendawn.defense.TrackerGlitch;
import com.frozendawn.defense.TrackerMode;
import com.frozendawn.defense.TrackerScan;
import com.frozendawn.event.WorldTickHandler;
import com.frozendawn.init.ModDataComponents;
import com.frozendawn.network.TrackerPingPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The ORSA MT-2 Proximity Tracker. Use switches it on, and sneak-use steps its {@link TrackerMode}; while on
 * and held in either hand it pays the mode's draw from carried Power Cells and scans the arc ahead every ping. The client draws the screen and plays the beep
 * from its own copy of the same scan.
 */
public final class ProximityTrackerItem extends Item {
    /** Signal's Moving: a blip this near whose mover the holder cannot see. Game Over, Man: more blips than this. */
    public static final int UNSEEN_RANGE = 5, CROWD = 8;

    public ProximityTrackerItem(Properties properties) { super(properties); }

    public static boolean on(ItemStack stack) { return stack.getOrDefault(ModDataComponents.TRACKER_ON.get(), false); }
    public static boolean powered(ItemStack stack) { return stack.getOrDefault(ModDataComponents.TRACKER_POWERED.get(), false); }

    public static TrackerMode mode(ItemStack stack) { return stack.getOrDefault(ModDataComponents.TRACKER_MODE.get(), TrackerMode.SCAN); }

    /** The tracker a player holds, switched on and paid for, or empty. Main hand first: only it pings and is drawn. */
    public static ItemStack live(Player player) {
        for (var stack : List.of(player.getMainHandItem(), player.getOffhandItem()))
            if (stack.getItem() instanceof ProximityTrackerItem && on(stack) && powered(stack)) return stack;
        return ItemStack.EMPTY;
    }

    /** Whether this tracker runs its holder's ping: with one live in each hand, only the main hand's does. */
    public static boolean pings(Player player, ItemStack stack) { return live(player) == stack; }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!level.isClientSide && player.isSecondaryUseActive()) {
            var mode = mode(stack).next(stack.has(ModDataComponents.TRACKER_LINK.get()));
            stack.set(ModDataComponents.TRACKER_MODE.get(), mode);
            player.displayClientMessage(modeName(mode), true);
        } else if (!level.isClientSide) {
            boolean on = !on(stack);
            stack.set(ModDataComponents.TRACKER_ON.get(), on);
            if (!on) stack.set(ModDataComponents.TRACKER_POWERED.get(), false);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Using the tracker on a Wall Tracker links its base feed to it, in place of any other. */
    @Override public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        if (!(level.getBlockState(pos).getBlock() instanceof WallTrackerBlock)) return super.useOn(context);
        if (!level.isClientSide) {
            context.getItemInHand().set(ModDataComponents.TRACKER_LINK.get(), GlobalPos.of(level.dimension(), pos.immutable()));
            if (context.getPlayer() != null)
                context.getPlayer().displayClientMessage(Component.translatable("item.frozendawn.proximity_tracker.linked"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        boolean held = player.getMainHandItem() == stack || player.getOffhandItem() == stack;
        boolean powered = held && on(stack) && PowerCellItem.pay(player, mode(stack).watts() / 20);
        if (powered != powered(stack)) stack.set(ModDataComponents.TRACKER_POWERED.get(), powered);
        if (powered && TrackerScan.isPing(level.getGameTime()) && pings(player, stack) && player instanceof ServerPlayer holder) {
            if (mode(stack) == TrackerMode.FEED) {
                PacketDistributor.sendToPlayer(holder, feed(holder.serverLevel(), stack));
                return;
            }
            var ping = ping(level, holder, mode(stack));
            award(holder, ping);
            PacketDistributor.sendToPlayer(holder, friends(ping));
        }
    }

    /**
     * The badge carriers near a ping's holder, moving or not: the holder's client may see one move on a tick the server
     * did not.
     */
    public static TrackerPingPayload friends(Ping ping) {
        return TrackerPingPayload.friends(ping.entities().stream()
                .filter(e -> e instanceof Player player && OrsaIdBadgeItem.carriedBy(player)).map(Entity::getId).toList());
    }

    /** What the linked Wall Tracker last saw, or no signal. Never loads its chunk. */
    public static TrackerPingPayload feed(ServerLevel level, ItemStack stack) {
        var link = stack.get(ModDataComponents.TRACKER_LINK.get());
        if (link == null || link.dimension() != level.dimension() || !level.isLoaded(link.pos())
                || !(level.getBlockEntity(link.pos()) instanceof WallTrackerBlockEntity wall) || !wall.reporting())
            return TrackerPingPayload.noSignal();
        return TrackerPingPayload.feed(wall.dots());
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

        /** What the glass draws, nearest first, with friends drawn hollow. */
        public List<TrackerDot> dots(Predicate<Entity> friend) {
            return shown().stream().map(blip -> new TrackerDot(blip.distance(), blip.bearingDegrees(), blip.height(), flags(blip, friend))).toList();
        }

        private int flags(TrackerScan.Blip blip, Predicate<Entity> friend) {
            if (blip.noise()) return 0;
            var entity = entity(blip);
            return (TrackerDot.big(entity.getBbWidth(), entity.getBbHeight()) ? TrackerDot.BIG : 0) | (friend.test(entity) ? TrackerDot.FRIEND : 0);
        }

        /** Where each real mover stands, by {@link #key}, for the next ping's trails. */
        public Map<Long, Vec3> positions() {
            var out = new HashMap<Long, Vec3>();
            for (var blip : real) out.put(key(entity(blip)), entity(blip).position());
            return out;
        }
    }

    /** Where the holder faces, level: by yaw alone, so looking straight down keeps the arc. */
    public static Vec3 facing(Player holder) { return Vec3.directionFromRotation(0, holder.getYRot()); }

    /** This tick's ping in the mode of the holder's live tracker, or Scan with none. */
    public static Ping ping(Level level, Player holder) { return ping(level, holder, mode(live(holder))); }

    /** This tick's ping for a holder: the mode's arc about their yaw, out to its range. Both sides draw the same blips. */
    public static Ping ping(Level level, Player holder, TrackerMode mode) {
        var entities = nearby(level, holder, mode.range());
        var real = TrackerScan.blips(movers(entities), holder.position(), facing(holder), mode.arcDegrees(), mode.range());
        long index = Math.floorDiv(level.getGameTime(), TrackerScan.PING_TICKS);
        boolean glitch = TrackerGlitch.near(level, holder.position());
        if (glitch) real = real.stream().filter(b -> !TrackerScan.dropped(index, key(entities.get(b.mover())))).toList();
        List<TrackerScan.Blip> noise = List.of();
        if (snowing(level, holder.blockPosition())) {
            var random = RandomSource.create(index * 0x9E3779B97F4A7C15L ^ key(holder));
            noise = TrackerScan.noise(random, random.nextInt(3), mode.arcDegrees());
        }
        return new Ping(real, noise, glitch, entities);
    }

    public static Component modeName(TrackerMode mode) {
        return Component.translatable("item.frozendawn.proximity_tracker.mode." + mode.getSerializedName());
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
        text.add(modeName(mode(stack)).copy().withStyle(ChatFormatting.GRAY));
        text.add(Component.translatable("item.frozendawn.proximity_tracker.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
