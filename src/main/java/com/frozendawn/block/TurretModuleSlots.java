package com.frozendawn.block;

import com.frozendawn.defense.TurretModules;
import com.frozendawn.item.TurretModuleItem;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** The turret's three module slots, one for each kind. How many a slot holds is the tier. */
public final class TurretModuleSlots extends SimpleContainer {
    public static final int SIZE = 3;

    public TurretModuleSlots() { super(SIZE); }

    public TurretModules modules() { return new TurretModules(tier(0), tier(1), tier(2)); }

    private int tier(int slot) { return fits(slot, getItem(slot)) ? Math.min(TurretModules.MAX_TIER, getItem(slot).getCount()) : 0; }

    private static boolean fits(int slot, ItemStack stack) { return stack.getItem() instanceof TurretModuleItem module && module.kind().ordinal() == slot; }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return fits(slot, stack); }
    @Override public int getMaxStackSize() { return TurretModules.MAX_TIER; }
}
