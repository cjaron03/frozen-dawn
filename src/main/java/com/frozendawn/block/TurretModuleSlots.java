package com.frozendawn.block;

import com.frozendawn.defense.TurretModules;
import com.frozendawn.init.ModItems;
import com.frozendawn.item.TurretModuleItem;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** The turret's three module slots, one for each kind, and a fourth for an Architect Soul. How many modules a slot holds is the tier. */
public final class TurretModuleSlots extends SimpleContainer {
    /** The modules' slots, then the soul's, then how many that makes. */
    public static final int SIZE = 3, SOUL = 3, SLOTS = 4;

    public TurretModuleSlots() { super(SLOTS); }

    public TurretModules modules() { return new TurretModules(tier(0), tier(1), tier(2), fits(SOUL, getItem(SOUL))); }

    private int tier(int slot) { return fits(slot, getItem(slot)) ? Math.min(TurretModules.MAX_TIER, getItem(slot).getCount()) : 0; }

    private static boolean fits(int slot, ItemStack stack) {
        return slot == SOUL ? stack.is(ModItems.ARCHITECT_SOUL) : stack.getItem() instanceof TurretModuleItem module && module.kind().ordinal() == slot;
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return fits(slot, stack); }
    @Override public int getMaxStackSize() { return TurretModules.MAX_TIER; }
    @Override public int getMaxStackSize(ItemStack stack) { return stack.is(ModItems.ARCHITECT_SOUL) ? 1 : super.getMaxStackSize(stack); }
}
