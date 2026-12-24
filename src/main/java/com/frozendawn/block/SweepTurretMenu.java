package com.frozendawn.block;

import com.frozendawn.block.SweepTurretBlock.Status;
import com.frozendawn.defense.BarrelWear;
import com.frozendawn.defense.TurretModules;
import com.frozendawn.defense.TurretTargeting;
import com.frozendawn.init.ModMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** The turret's switches and readings. The dial's dots come separately, in {@link com.frozendawn.network.SweepTurretViewPayload}. */
public final class SweepTurretMenu extends AbstractContainerMenu {
    /** Button ids. {@link #MODE} plus a mode's ordinal picks that mode. */
    public static final int ARM = 0, MODE = 1, TURN_LEFT = 5, TURN_RIGHT = 6, SHOW_RANGE = 7, CUTOFF = 8, BOOTED = 9;
    private static final int VIEW_TICKS = 5;

    /** Why it is not firing: the first of these that applies. */
    public enum Reason { NONE, OFF, NO_LINK, OVERHEATED, NO_POWER, FIXED_AIM, NO_TARGET }

    /** Each value goes over the wire as a signed short, so the last three take two. */
    private static final int STATUS = 0, ARMED = 1, AIM = 2, FACING = 3, HEAT = 4, LOCKOUT = 5, FIRE_SECONDS = 6, CUT = 7, BARREL = 8,
            AIR = 9, VACUUM = 10, BOOT = 11, WHY = 12, FIXED = 13, DRAWN = 14, NEEDED = 16, KILLS = 18, SIZE = 20;

    /** Where the module slots and the inventory's drawer sit on the screen. */
    public static final int MODULES_X = 236, MODULES_Y = 197, MODULES_STEP = 19, DRAWER_X = 9, DRAWER_Y = 135;

    private final BlockPos pos;
    private final Player player;
    private final ContainerData data = new SimpleContainerData(SIZE);
    private final TurretModuleSlots modules;
    /** Only the screen looks at these: slots it does not show are not there to click. */
    private boolean inventoryShown, modulesShown;

    public SweepTurretMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos(), buffer.readVarIntArray(SIZE), new TurretModuleSlots());
    }

    SweepTurretMenu(int id, Inventory inventory, SweepTurretBlockEntity turret) {
        this(id, inventory, turret.getBlockPos(), read(turret), turret.moduleSlots());
    }

    private SweepTurretMenu(int id, Inventory inventory, BlockPos pos, int[] values, TurretModuleSlots modules) {
        super(ModMenuTypes.SWEEP_TURRET.get(), id);
        this.pos = pos;
        player = inventory.player;
        set(values);
        addDataSlots(data);
        this.modules = modules;
        for (int i = 0; i < TurretModuleSlots.SIZE; i++) addSlot(new ModuleSlot(i));
        for (int i = 9; i < 36; i++) addSlot(new DrawerSlot(inventory, i, DRAWER_Y + (i / 9 - 1) * 18));
        for (int i = 0; i < 9; i++) addSlot(new DrawerSlot(inventory, i, DRAWER_Y + 58));
    }

    private final class ModuleSlot extends Slot {
        private ModuleSlot(int index) { super(modules, index, MODULES_X + index * MODULES_STEP, MODULES_Y); }
        @Override public boolean mayPlace(ItemStack stack) { return modules.canPlaceItem(getContainerSlot(), stack); }
        @Override public int getMaxStackSize(ItemStack stack) { return modules.room(getContainerSlot()); }
        @Override public boolean isActive() { return modulesShown; }
    }

    private final class DrawerSlot extends Slot {
        private DrawerSlot(Inventory inventory, int index, int y) { super(inventory, index, DRAWER_X + index % 9 * 18, y); }
        @Override public boolean isActive() { return inventoryShown; }
    }

    /** What the screen shows now. */
    public void show(boolean modules, boolean inventory) {
        modulesShown = modules;
        inventoryShown = inventory;
    }

    public TurretModules modules() { return modules.modules(); }
    /** How many more modules a slot takes, going by what the others hold. */
    public int room(int slot) { return modules.room(slot); }

    /** What the client needs to draw the first frame right. */
    static void open(FriendlyByteBuf buffer, SweepTurretBlockEntity turret) {
        buffer.writeBlockPos(turret.getBlockPos());
        buffer.writeVarIntArray(read(turret));
    }

    private static int[] read(SweepTurretBlockEntity turret) {
        var out = new int[SIZE];
        out[STATUS] = turret.getBlockState().getValue(SweepTurretBlock.STATUS).ordinal();
        out[ARMED] = turret.armed() ? 1 : 0;
        out[AIM] = turret.mode().ordinal();
        out[FACING] = Math.floorMod((int) turret.facingYaw(), 360);
        out[HEAT] = (int) Math.min(Short.MAX_VALUE, Math.round(turret.heat().heat() * 1000));
        out[LOCKOUT] = turret.lockoutSeconds();
        out[FIRE_SECONDS] = turret.fireSeconds();
        out[CUT] = turret.cutoff() ? 1 : 0;
        out[BARREL] = BarrelWear.percent(turret.wear());
        out[AIR] = Math.round(turret.air());
        out[VACUUM] = turret.vacuum() ? 1 : 0;
        out[BOOT] = turret.bootDue() ? 1 : 0;
        out[WHY] = turret.reason().ordinal();
        out[FIXED] = turret.fixedAim() ? 1 : 0;
        wide(out, DRAWN, turret.drawnWatts());
        wide(out, NEEDED, turret.neededWatts());
        wide(out, KILLS, turret.kills());
        return out;
    }

    private static void wide(int[] out, int at, int value) {
        out[at] = value & 0xFFFF;
        out[at + 1] = value >>> 16;
    }

    private void set(int[] values) { for (int i = 0; i < Math.min(SIZE, values.length); i++) data.set(i, values[i]); }
    private int wide(int at) { return data.get(at) & 0xFFFF | (data.get(at + 1) & 0xFFFF) << 16; }
    private <T> T one(T[] values, int at) { return values[Math.clamp(data.get(at), 0, values.length - 1)]; }

    public BlockPos pos() { return pos; }
    public Status status() { return one(Status.values(), STATUS); }
    public boolean armed() { return data.get(ARMED) != 0; }
    public TurretTargeting mode() { return one(TurretTargeting.values(), AIM); }
    /** The middle of the arc as a Minecraft yaw, 0 to 359: 0 south, 90 west. */
    public int facing() { return data.get(FACING); }
    /** 1 is the limit. With the cutoff off it goes past. */
    public double heat() { return data.get(HEAT) / 1000.0; }
    public int lockoutSeconds() { return data.get(LOCKOUT); }
    public int fireSeconds() { return data.get(FIRE_SECONDS); }
    public boolean cutoff() { return data.get(CUT) != 0; }
    public int barrel() { return data.get(BARREL); }
    public int air() { return data.get(AIR); }
    public boolean vacuum() { return data.get(VACUUM) != 0; }
    public boolean bootDue() { return data.get(BOOT) != 0; }
    public Reason reason() { return one(Reason.values(), WHY); }
    public boolean fixedAim() { return data.get(FIXED) != 0; }
    public int drawnWatts() { return wide(DRAWN); }
    public int neededWatts() { return wide(NEEDED); }
    public int kills() { return wide(KILLS); }

    private SweepTurretBlockEntity turret() {
        return player.level().getBlockEntity(pos) instanceof SweepTurretBlockEntity turret ? turret : null;
    }

    @Override public void broadcastChanges() {
        var turret = turret();
        if (turret != null) {
            set(read(turret));
            if (player instanceof ServerPlayer viewer && viewer.level().getGameTime() % VIEW_TICKS == 0)
                PacketDistributor.sendToPlayer(viewer, turret.view());
        }
        super.broadcastChanges();
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        var turret = turret();
        if (turret == null || !stillValid(player)) return false;
        switch (id) {
            case ARM -> turret.setArmed(!turret.armed());
            case TURN_LEFT -> turret.turn(-1);
            case TURN_RIGHT -> turret.turn(1);
            case SHOW_RANGE -> { }
            case CUTOFF -> turret.setCutoff(!turret.cutoff());
            case BOOTED -> turret.booted();
            default -> {
                if (id < MODE || id >= MODE + TurretTargeting.values().length) return false;
                turret.setMode(TurretTargeting.values()[id - MODE]);
            }
        }
        return true;
    }

    /** A wreck has no screen, so losing the gun closes it. */
    @Override public boolean stillValid(Player player) {
        var turret = turret();
        return turret != null && !turret.wrecked() && !player.isSpectator() && player.distanceToSqr(pos.getCenter()) <= 64;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        var slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var before = stack.copy();
        int own = TurretModuleSlots.SIZE;
        if (!(index < own ? moveItemStackTo(stack, own, slots.size(), true) : moveItemStackTo(stack, 0, own, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }
}
