package com.frozendawn.defense;

import static com.frozendawn.defense.SweepTurretGameTest.*;
import static com.frozendawn.defense.TrackerFixtures.*;
import static com.frozendawn.defense.TurretModulesGameTest.HAND;
import static com.frozendawn.defense.TurretModulesGameTest.fit;
import static com.frozendawn.defense.TurretModulesGameTest.item;
import static com.frozendawn.defense.TurretModulesGameTest.lying;
import static com.frozendawn.defense.TurretModulesGameTest.open;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.SweepTurretBlockEntity;
import com.frozendawn.block.TurretModuleSlots;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sweep turret with an Architect Soul in it. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SoulTurretGameTest {
    private SoulTurretGameTest() {}

    // ---------------------------------------------------------------- slot

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_slot", timeoutTicks = 100)
    public static void theSlotTakesOneSoul(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            var player = viewer(h);
            var menu = open(h, player);
            player.getInventory().setItem(0, souls(3));
            for (String how : new String[]{"One soul goes in", "and no second one"}) {
                menu.clicked(HAND, 0, ClickType.QUICK_MOVE, player);
                int in = menu.getSlot(TurretModuleSlots.SOUL).getItem().getCount(), left = player.getInventory().countItem(ModItems.ARCHITECT_SOUL.get());
                h.assertTrue(in == 1 && left == 2 && turret(h).modules().soul(), how + ": " + in + " in, " + left + " left");
            }
            for (int click : new int[]{HAND, TurretModuleSlots.SOUL, HAND}) menu.clicked(click, 0, ClickType.PICKUP, player);
            h.assertTrue(menu.getSlot(TurretModuleSlots.SOUL).getItem().getCount() == 1, "nor by click");
            var slots = turret(h).moduleSlots();
            for (int slot = 0; slot < TurretModuleSlots.SIZE; slot++) {
                h.assertTrue(!slots.canPlaceItem(TurretModuleSlots.SOUL, new ItemStack(item(slot))), "The soul's slot takes no module");
                h.assertTrue(!slots.canPlaceItem(slot, souls(1)), "and a module's slot takes no soul");
            }
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_slot_hand", timeoutTicks = 100)
    public static void aSoulInHandOpensTheScreen(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            var player = viewer(h);
            player.setItemInHand(InteractionHand.MAIN_HAND, souls(1));
            open(h, player);
            h.assertTrue(player.getMainHandItem().is(ModItems.ARCHITECT_SOUL.get()), "The soul stays in hand until it is fitted");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_slot_drop", timeoutTicks = 100)
    public static void breakingTheBoxDropsTheSoul(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            soul(turret(h));
            breakIt(h);
            var items = lying(h);
            h.assertTrue(count(items, souls(1)) == 1 && count(items, new ItemStack(item(1))) == 2, "One soul and two Sensors lie there: " + items);
            items.forEach(ItemEntity::discard);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_slot_old", timeoutTicks = 100)
    public static void aTurretSavedWithoutASoulHasNone(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            soul(turret(h));
            edit(h, tag -> h.assertTrue(tag.getCompound("modules").getList("Items", Tag.TAG_COMPOUND).size() == 2, "Both are saved"));
            h.assertTrue(turret(h).modules().equals(new TurretModules(0, 2, 0, true)), "and loaded: " + turret(h).modules());
            fit(turret(h), 1, 2, 1);
            turret(h).moduleSlots().setItem(TurretModuleSlots.SOUL, souls(1));
            edit(h, tag -> tag.getCompound("modules").getList("Items", Tag.TAG_COMPOUND)
                    .removeIf(entry -> ((CompoundTag) entry).getByte("Slot") >= TurretModuleSlots.SIZE));
            h.assertTrue(turret(h).modules().equals(new TurretModules(1, 2, 1)), "An older save has its modules and no soul: " + turret(h).modules());
        }).thenSucceed());
    }

    // ---------------------------------------------------------------- fixtures

    static ItemStack souls(int count) { return new ItemStack(ModItems.ARCHITECT_SOUL.get(), count); }

    /** Fits a soul, and the Sensors II that wake it. */
    static void soul(SweepTurretBlockEntity turret) {
        fit(turret, 0, 2, 0);
        turret.moduleSlots().setItem(TurretModuleSlots.SOUL, souls(1));
    }

    private static int count(Iterable<ItemEntity> items, ItemStack kind) {
        int out = 0;
        for (var item : items) if (ItemStack.isSameItem(item.getItem(), kind)) out += item.getItem().getCount();
        return out;
    }
}
