package com.frozendawn.block;

import com.frozendawn.defense.TurretModules;
import com.frozendawn.item.TurretModuleItem;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** The turret's three module slots, one for each kind. How many a slot holds is the tier. */
public final class TurretModuleSlots extends SimpleContainer {
    public static final int SIZE = 3;

    public TurretModuleSlots() { super(SIZE); }

    public TurretModules modules() { return with(-1, 0); }

    /** The most this slot may hold beside what the other two do: 0 to {@link TurretModules#MAX_TIER}. */
    public int room(int slot) {
        int count = TurretModules.MAX_TIER;
        while (count > 0 && !with(slot, count).valid()) count--;
        return count;
    }

    private TurretModules with(int slot, int count) {
        return new TurretModules(slot == 0 ? count : tier(0), slot == 1 ? count : tier(1), slot == 2 ? count : tier(2));
    }

    private int tier(int slot) { return fits(slot, getItem(slot)) ? Math.min(TurretModules.MAX_TIER, getItem(slot).getCount()) : 0; }

    private static boolean fits(int slot, ItemStack stack) { return stack.getItem() instanceof TurretModuleItem module && module.kind().ordinal() == slot; }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return fits(slot, stack) && room(slot) > 0; }
    @Override public int getMaxStackSize() { return TurretModules.MAX_TIER; }
}
