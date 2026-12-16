package com.frozendawn.item;

import com.frozendawn.defense.TrackerScan;
import com.frozendawn.init.ModDataComponents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.phys.Vec3;

/**
 * The ORSA MT-2 Proximity Tracker. Use switches it on; while on and held in either hand it pays 0.5 kW from carried
 * Power Cells and scans a 120-degree arc ahead, 32 blocks, every ping. The client draws the screen and plays the beep
 * from its own copy of the same scan.
 */
public final class ProximityTrackerItem extends Item {
    public static final int WATTS = 500, JOULES_PER_TICK = WATTS / 20, RANGE = 32;
    public static final double ARC_DEGREES = 120;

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
    }

    /** This tick's blips for a holder: the arc on their look, 32 blocks. */
    public static List<TrackerScan.Blip> scan(Level level, Player holder) {
        return TrackerScan.blips(movers(level, holder, RANGE), holder.position(), holder.getLookAngle(), ARC_DEGREES, RANGE);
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
            out.add(new TrackerScan.Mover(e.position(), new Vec3(e.xo, e.yo, e.zo), e.getBbWidth(), e.getBbHeight(),
                    e instanceof ItemEntity || e instanceof FallingBlockEntity));
        return out;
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
