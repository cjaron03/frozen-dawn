package com.frozendawn.client;

import com.frozendawn.block.SweepTurretBlock.Status;
import com.frozendawn.block.SweepTurretMenu;
import com.frozendawn.block.SweepTurretMenu.Reason;
import com.frozendawn.block.TurretModuleSlots;
import com.frozendawn.defense.TurretModules;
import com.frozendawn.defense.TurretTargeting;
import com.frozendawn.init.ModItems;
import com.frozendawn.item.TurretModuleItem;
import com.frozendawn.network.SweepTurretViewPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import org.lwjgl.glfw.GLFW;

/** The turret's panel, drawn to {@code docs/art/sweep-turret/screen.py}: a dial from above, the switches, and the gun's state. */
public final class SweepTurretScreen extends AbstractContainerScreen<SweepTurretMenu> {
    static final int W = 300, H = 222;
    static final int EDGE = 0x0B0D09, HULL = 0x2B3022, PLATE = 0x1C2017, WELL = 0x0D100B, LIP = 0x4A523A, SEAM = 0x141710, INK = 0xE6E2CC,
            MUTED = 0x9A9E82, DIM = 0x5A604A, YELLOW = 0xE3C03E, AMBER = 0xF09A3C, RED = 0xFF523C, GREEN = 0x9CC46A, UNLIT = 0x20251A, CYAN = 0x7FE0E8;
    private static final int UNLIT_RED = 0x3A1812, ARC = 0x353C20, GRID = 0x3A422C, GRID_OFF = 0x262A20, TAPE = 0x161612;
    /** Letters with no closed middle, which a stencil needs no bridge for. */
    private static final String OPEN_LETTERS = "TIVYWMNXKZ17/-. ";
    private static final String LANG = "screen.frozendawn.sweep_turret.";
    private static final String[] POINTS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};

    private SweepTurretViewPayload view;
    private SweepTurretBoot boot;
    private int ticks;
    /** Whether the modules page has the panel's place. */
    private boolean page;
    private final List<AbstractButton> front = new ArrayList<>();
    private AbstractButton back;

    public SweepTurretScreen(SweepTurretMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = W;
        imageHeight = H;
        view = new SweepTurretViewPayload(menu.pos(), List.of(), -1);
    }

    public static void receive(SweepTurretViewPayload payload) {
        if (Minecraft.getInstance().screen instanceof SweepTurretScreen screen && screen.menu.pos().equals(payload.turret())) screen.view = payload;
    }

    @Override protected void init() {
        super.init();
        front.clear();
        add(147, 41, 63, 14, SweepTurretMenu.ARM, () -> menu.armed() ? "armed" : "arm", menu::armed, () -> RED, () -> false);
        add(216, 38, 74, 20, SweepTurretMenu.SHOW_RANGE, () -> "show_range", () -> false, () -> YELLOW, () -> false);
        for (var mode : TurretTargeting.values()) {
            int i = mode.ordinal();
            add(144 + i % 2 * 74, 73 + i / 2 * 15, 72, 14, SweepTurretMenu.MODE + i, () -> "mode." + mode.name().toLowerCase(Locale.ROOT),
                    () -> menu.mode() == mode && !menu.fixedAim(), () -> YELLOW, menu::fixedAim);
        }
        add(216, 153, 74, 14, SweepTurretMenu.CUTOFF, () -> menu.cutoff() ? "on" : "off", () -> true, () -> menu.cutoff() ? GREEN : RED, () -> false);
        add(10, 189, 20, 14, SweepTurretMenu.TURN_LEFT, () -> "turn_left", () -> false, () -> YELLOW, () -> false);
        add(110, 189, 20, 14, SweepTurretMenu.TURN_RIGHT, () -> "turn_right", () -> false, () -> YELLOW, () -> false);
        front.add(addRenderableWidget(new ModulesLine()));
        back = addRenderableWidget(new Switch(leftPos + 248, topPos + 35, 42, 14, () -> page = false, () -> "back", () -> false, () -> YELLOW, () -> false));
        if (boot == null && menu.bootDue()) {
            boot = new SweepTurretBoot(font, !menu.fixedAim(), menu.armed());
            // Sent now rather than at the end: a menu that has closed can't send it.
            send(SweepTurretMenu.BOOTED);
        }
    }

    private void add(int x, int y, int w, int h, int id, Supplier<String> label, BooleanSupplier on, Supplier<Integer> rgb, BooleanSupplier dead) {
        front.add(addRenderableWidget(new Switch(leftPos + x, topPos + y, w, h, () -> send(id), label, on, rgb, dead)));
    }

    private void send(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        if (id == SweepTurretMenu.SHOW_RANGE || id == SweepTurretMenu.TURN_LEFT || id == SweepTurretMenu.TURN_RIGHT) TurretRangeOverlay.show(menu.pos());
    }

    // ---------------------------------------------------------------- the boot

    @Override protected void containerTick() {
        ticks++;
        if (boot != null) boot.tick();
    }

    private void arrange() {
        menu.showSlots(page && !booting());
        for (var button : front) button.visible = !page;
        back.visible = page;
    }

    private boolean booting() { return boot != null && boot.running(); }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (!booting() || key == GLFW.GLFW_KEY_ESCAPE) return super.keyPressed(key, scan, modifiers);
        boot.stop();
        return true;
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (!booting()) return super.mouseClicked(x, y, button);
        boot.stop();
        return true;
    }

    @Override public void removed() {
        if (boot != null) boot.stop();
        super.removed();
    }

    // ---------------------------------------------------------------- drawing

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        arrange();
        super.render(g, mouseX, mouseY, partial);
        if (booting()) boot.render(g, leftPos, topPos, partial);
        else renderTooltip(g, mouseX, mouseY);
    }

    /** An empty slot of the turret's own says what goes in it. */
    @Override protected void renderTooltip(GuiGraphics g, int mouseX, int mouseY) {
        super.renderTooltip(g, mouseX, mouseY);
        if (hoveredSlot == null || hoveredSlot.index >= TurretModuleSlots.SLOTS || hoveredSlot.hasItem() || !menu.getCarried().isEmpty()) return;
        boolean soul = hoveredSlot.index == TurretModuleSlots.SOUL;
        g.renderComponentTooltip(font, List.of(kind(hoveredSlot.index).getDescription(),
                Component.translatable(soul ? LANG + "module.soul.does" : "tooltip.frozendawn.turret_module").withStyle(ChatFormatting.DARK_GRAY)), mouseX, mouseY);
    }

    private static Item kind(int slot) {
        if (slot == TurretModuleSlots.SOUL) return ModItems.ARCHITECT_SOUL.get();
        return switch (TurretModuleItem.Kind.values()[slot]) {
            case BEAM -> ModItems.TURRET_BEAM_MODULE.get();
            case SENSORS -> ModItems.TURRET_SENSOR_MODULE.get();
            case MOUNT -> ModItems.TURRET_MOUNT_MODULE.get();
        };
    }

    private int tier(int slot) {
        var modules = menu.modules();
        return new int[] {modules.beam(), modules.sensors(), modules.mount(), modules.soul() ? 1 : 0}[slot];
    }

    /** A kind at a tier, by its short name. Tier 0 is the kind alone. */
    private static String key(int slot, int tier) {
        return slot == TurretModuleSlots.SOUL ? "module.soul" : "module." + TurretModuleItem.Kind.values()[slot].name().toLowerCase(Locale.ROOT) + "." + tier;
    }

    /** What is fitted, by its short names. */
    private List<String> fitted() {
        var names = new ArrayList<String>();
        for (int i = 0; i < TurretModuleSlots.SLOTS; i++) if (tier(i) > 0) names.add(say(key(i, tier(i))));
        return names;
    }

    @Override protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) { }

    /** What the box under the dial says. */
    private record State(String word, int rgb, String line) {}

    private State state() {
        var reason = menu.reason();
        String spotted = say("line.target");
        return switch (reason) {
            case OFF -> new State("safe", GREEN, say("line.off"));
            case NO_LINK -> new State("no_power", AMBER, say("line.no_link"));
            case OVERHEATED -> new State("overheat", AMBER, say("line.overheated", menu.lockoutSeconds()));
            case NO_POWER -> new State("no_power", AMBER, say("line.no_power", menu.neededWatts() / 1000));
            case FIXED_AIM -> new State("fixed_aim", YELLOW, say("line.fixed_aim"));
            case NO_TARGET -> new State("watching", GREEN, say("line.no_target"));
            case NONE -> menu.status() == Status.FIRING ? new State("firing", RED, menu.heat() > 1 ? say("line.past_limit") : spotted)
                    : menu.fixedAim() ? new State("fixed_aim", YELLOW, spotted) : new State("watching", GREEN, spotted);
        };
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        g.drawManaged(() -> {
            fill(g, 0, 0, W, H, EDGE);
            plate(g, 1, 1, W - 2, H - 2, HULL, false);
            for (int x : new int[] {4, W - 7}) for (int y : new int[] {4, H - 7}) rivet(g, x, y);
            hazard(g, 2, 25, W - 2, 29, YELLOW, 6);
        });
        // The header stays above ContainerTheme's rule at y 20.
        stencil(g, font, 12, 5, say("model"), YELLOW, 2, HULL);
        text(g, 64, 3, say("name"), INK);
        text(g, 64, 12, say("maker"), MUTED);
        right(g, W - 12, 3, say("kills"), MUTED);
        right(g, W - 12, 12, "%04d".formatted(menu.kills()), INK);
        if (page) page(g);
        else front(g);
        g.pose().popPose();
    }

    private void front(GuiGraphics g) {
        var state = state();
        boolean on = menu.reason() != Reason.NO_LINK && menu.reason() != Reason.NO_POWER;
        double past = Math.max(0, menu.heat() - 1);
        int heading = (menu.facing() + 180) % 360;
        g.drawManaged(() -> {
            plate(g, 6, 34, 129, 182, PLATE, true);
            dial(g, 70, 94, 54, heading, on);
            boolean lit = ticks % 10 < 6 || menu.reason() != Reason.OVERHEATED && past == 0;
            fill(g, 10, 154, 121, 18, lit ? state.rgb : DIM);
            fill(g, 11, 155, 119, 16, shade(state.rgb, 5, 0));
            plate(g, 140, 34, 155, 182, PLATE, true);
            hazard(g, 144, 38, 212, 58, YELLOW, 4);
            bar(g, 145, 118, 144, .8 * Math.min(1, menu.heat()) + .2 * Math.min(1, past), menu.heat() > .7 ? AMBER : YELLOW, 5);
            bar(g, 145, 141, 144, menu.barrel() / 100.0, menu.barrel() > 50 ? GREEN : RED, 0);
            if (!menu.cutoff()) hazard(g, 210, 153, 214, 167, RED, 3);
        });

        centre(g, 71, 94 - 54 + 3, say("point.n"), on ? MUTED : DIM);
        String word = say("status." + state.word);
        int big = width(font, word, 2) < 118 ? 2 : 1;
        stencil(g, font, 71 - width(font, word, big) / 2, big == 2 ? 156 : 159, word, state.rgb, big, shade(state.rgb, 5, 0));
        centre(g, 70, 176, state.line, on ? INK : MUTED);
        centre(g, 70, 188, say("facing"), MUTED);
        centre(g, 70, 198, "%03d %s".formatted(heading, say("point." + POINTS[Math.round(heading / 45F) % 8])), INK);

        text(g, 145, 63, say("aim_at"), MUTED);
        row(g, 108, "heat", past > 0 ? say("heat.past", Math.round(past * 100)) : say("heat.seconds", menu.fireSeconds()), past > 0 ? RED : INK);
        row(g, 131, "barrel", say("percent", menu.barrel()), menu.barrel() < 50 ? RED : INK);
        text(g, 145, 157, say("cutoff"), MUTED);
        row(g, 173, "power", say("power.of", menu.drawnWatts() / 1000, menu.neededWatts() / 1000), on ? INK : AMBER);
        row(g, 184, "cooling", say(menu.vacuum() ? "cooling.vacuum" : "cooling.air", menu.air()), INK);
        for (int i = 0; i < TurretModuleSlots.SLOTS; i++) {
            int x = 217 + i * 19, y = 197;
            plate(g, x - 1, y - 1, 18, 18, WELL, true);
            var stack = menu.getSlot(i).getItem();
            if (booting()) continue;
            if (stack.isEmpty()) ghost(g, i, x, y);
            else {
                g.renderFakeItem(stack, x, y);
                g.renderItemDecorations(font, stack, x, y);
            }
        }
    }

    /** What goes in an empty slot: its icon, with a veil over it above the items' own depth. */
    private static void ghost(GuiGraphics g, int slot, int x, int y) {
        g.renderFakeItem(kind(slot).getDefaultInstance(), x, y);
        g.fill(x, y, x + 16, y + 16, 200, 0xC0000000 | WELL);
    }

    /** Fitting modules: each slot with what it does now, over the player's own slots. */
    private void page(GuiGraphics g) {
        plate(g, 6, 33, 289, 99, PLATE, true);
        plate(g, 6, 134, 289, 83, PLATE, true);
        text(g, 12, 39, say("modules"), YELLOW);
        text(g, 58, 39, say("modules.tiers"), MUTED);
        for (var slot : menu.slots) plate(g, slot.x - 1, slot.y - 1, 18, 18, WELL, true);
        for (int i = 0; i < TurretModuleSlots.SIZE; i++) {
            int tier = tier(i), y = menu.getSlot(i).y;
            if (tier == 0) ghost(g, i, menu.getSlot(i).x, y);
            text(g, 35, y, say(key(i, tier)), tier > 0 ? INK : DIM);
            text(g, 35, y + 9, say(tier > 0 ? key(i, tier) + ".does" : "modules.empty"), tier > 0 ? MUTED : DIM);
            for (int pip = 0; pip < TurretModules.MAX_TIER; pip++) {
                fill(g, 272 + pip * 9, y + 4, 7, 7, pip < tier ? YELLOW : UNLIT);
                box(g, 272 + pip * 9, y + 4, 7, 7, LIP);
            }
        }
        boolean fitted = menu.modules().soul(), awake = menu.modules().awake();
        int y = menu.getSlot(TurretModuleSlots.SOUL).y, rgb = awake ? CYAN : AMBER;
        if (!fitted) ghost(g, TurretModuleSlots.SOUL, menu.getSlot(TurretModuleSlots.SOUL).x, y);
        text(g, 35, y, say("module.soul"), fitted ? rgb : DIM);
        text(g, 35, y + 9, say(awake ? "module.soul.does" : fitted ? "module.soul.asleep" : "modules.empty"), fitted ? MUTED : DIM);
        fill(g, 281, y + 4, 7, 7, fitted ? rgb : UNLIT);
        box(g, 281, y + 4, 7, 7, LIP);
    }

    private void row(GuiGraphics g, int y, String label, String value, int rgb) {
        text(g, 145, y, say(label), MUTED);
        right(g, 290, y, value, rgb);
    }

    /** From above, north up: the arc, everything the trackers follow, and the gun's own line. */
    private void dial(GuiGraphics g, int cx, int cy, int r, int heading, boolean on) {
        int grid = on ? GRID : GRID_OFF, edge = on ? YELLOW : DIM;
        double halfArc = menu.modules().halfArc(), range = menu.modules().range();
        boolean fixed = menu.fixedAim(), firing = menu.status() == Status.FIRING;
        for (int y = -r; y <= r; y++) for (int x = -r; x <= r; x++) {
            double q = Math.hypot(x, y);
            if (Math.abs(q - r) < .55) dot(g, cx + x, cy + y, LIP);
        }
        for (int y = 1 - r; y < r; y++) {
            int half = (int) Math.sqrt(Math.max(0, (r - .6) * (r - .6) - y * y));
            fill(g, cx - half, cy + y, 2 * half + 1, 1, WELL);
        }
        if (on && !fixed) for (int y = -r; y <= r; y++) for (int x = -r; x <= r; x++)
            if ((x + y) % 2 == 0 && Math.hypot(x, y) < r - 1
                    && Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(x, -y)) - heading)) <= halfArc) dot(g, cx + x, cy + y, ARC);
        for (int ring : new int[] {r / 3, 2 * r / 3}) for (int y = -ring; y <= ring; y++) for (int x = -ring; x <= ring; x++)
            if (Math.abs(Math.hypot(x, y) - ring) < .55) dot(g, cx + x, cy + y, grid);
        fill(g, cx - r + 1, cy, 2 * r - 1, 1, grid);
        fill(g, cx, cy - r + 1, 1, 2 * r - 1, grid);
        if (fixed && on) {
            for (int q = 6; q < r - 1; q += firing ? 1 : 4) fill(g, cx + along(heading, q), cy - up(heading, q), firing ? 1 : 2, 1, RED);
            int x = cx + along(heading, r - 8), y = cy - up(heading, r - 8);
            box(g, x - 4, y - 4, 9, 9, RED);
            fill(g, x - 6, y, 13, 1, RED);
            fill(g, x, y - 6, 1, 13, RED);
        } else if (!fixed && halfArc < 180) for (int side : new int[] {-1, 1}) for (int q = 5; q < r; q++)
            dot(g, cx + along(heading + side * halfArc, q), cy - up(heading + side * halfArc, q), edge);
        if (on) for (int i = 0; i < view.dots().size(); i++) {
            var seen = view.dots().get(i);
            double bearing = heading + seen.bearingDegrees(), out = Math.min(1, seen.distance() / range) * r;
            int x = cx + along(bearing, out), y = cy - up(bearing, out);
            fill(g, x - 1, y - 1, 3, 3, i == view.target() ? INK : AMBER);
            if (i != view.target()) continue;
            if (firing) for (int k = 6; k < Math.round(out) - 6; k++)
                if ((k - 6) % 7 < 4) dot(g, cx + along(bearing, k), cy - up(bearing, k), RED);
            for (int sx : new int[] {-1, 1}) for (int sy : new int[] {-1, 1}) {
                fill(g, x + (sx < 0 ? -5 : 3), y + sy * 5, 3, 1, RED);
                fill(g, x + sx * 5, y + (sy < 0 ? -5 : 3), 1, 3, RED);
            }
        }
        fill(g, cx - 2, cy - 2, 5, 5, on ? INK : DIM);
    }

    private static int along(double heading, double out) { return (int) Math.round(Math.sin(Math.toRadians(heading)) * out); }
    private static int up(double heading, double out) { return (int) Math.round(Math.cos(Math.toRadians(heading)) * out); }

    // ---------------------------------------------------------------- pixels, shared with the boot

    static String say(String key, Object... args) { return I18n.get(LANG + key, args); }

    static void fill(GuiGraphics g, int x, int y, int w, int h, int rgb) { g.fill(x, y, x + w, y + h, 0xFF000000 | rgb); }
    static void dot(GuiGraphics g, int x, int y, int rgb) { fill(g, x, y, 1, 1, rgb); }
    static void box(GuiGraphics g, int x, int y, int w, int h, int rgb) { g.renderOutline(x, y, w, h, 0xFF000000 | rgb); }

    /** A colour divided down, then lifted. */
    static int shade(int rgb, int by, int lift) {
        return ((rgb >> 16 & 255) / by + lift) << 16 | ((rgb >> 8 & 255) / by + lift) << 8 | (rgb & 255) / by + lift;
    }

    static void plate(GuiGraphics g, int x, int y, int w, int h, int rgb, boolean sunk) {
        fill(g, x, y, w, h, rgb);
        fill(g, x, y, w, 1, sunk ? SEAM : LIP);
        fill(g, x, y, 1, h, sunk ? SEAM : LIP);
        fill(g, x, y + h - 1, w, 1, sunk ? LIP : SEAM);
        fill(g, x + w - 1, y, 1, h, sunk ? LIP : SEAM);
    }

    private static void rivet(GuiGraphics g, int x, int y) {
        fill(g, x, y, 3, 3, LIP);
        dot(g, x + 2, y + 2, SEAM);
        dot(g, x, y, MUTED);
    }

    /** Slanted warning tape. */
    static void hazard(GuiGraphics g, int x0, int y0, int x1, int y1, int rgb, int step) {
        fill(g, x0, y0, x1 - x0, y1 - y0, TAPE);
        for (int y = y0; y < y1; y++) for (int x = step - Math.floorMod(x0 + y, 2 * step) + x0; x < x1; x += 2 * step) {
            int from = Math.max(x0, x), to = Math.min(x1, x + step);
            if (to > from) fill(g, from, y, to - from, 1, rgb);
        }
    }

    /** 24 cells lit from the left, the last few of them red. */
    private static void bar(GuiGraphics g, int x, int y, int w, double part, int rgb, int red) {
        plate(g, x, y, w + 1, 9, WELL, true);
        double cell = (w - 2) / 24.0;
        for (int i = 0; i < 24; i++) {
            int from = x + 2 + (int) Math.round(i * cell), to = x + (int) Math.round((i + 1) * cell);
            boolean hot = i >= 24 - red, lit = i < Math.round(part * 24);
            fill(g, from, y + 2, to - from + 1, 5, lit ? hot ? RED : rgb : hot ? UNLIT_RED : UNLIT);
        }
    }

    static int width(Font font, String text, int big) { return (font.width(text) - 1) * big; }

    private void text(GuiGraphics g, int x, int y, String text, int rgb) { g.drawString(font, text, x, y, 0xFF000000 | rgb, false); }
    private void right(GuiGraphics g, int x, int y, String text, int rgb) { text(g, x - width(font, text, 1), y, text, rgb); }
    private void centre(GuiGraphics g, int x, int y, String text, int rgb) { text(g, x - width(font, text, 1) / 2, y, text, rgb); }

    static void stencil(GuiGraphics g, Font font, int x, int y, String text, int rgb, int big, int back) {
        stencil(g, font, x, y, text, rgb, big, row -> back);
    }

    /** Vanilla text cut like a stencil: a bridge of whatever is behind it down the middle of each closed letter. */
    static void stencil(GuiGraphics g, Font font, int x, int y, String text, int rgb, int big, IntUnaryOperator back) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(big, big, 1);
        g.drawString(font, text, 0, 0, 0xFF000000 | rgb, false);
        g.pose().popPose();
        for (char c : text.toCharArray()) {
            int w = font.width(String.valueOf(c)), middle = (w - 1) * big / 2, wide = big > 2 ? 2 : 1;
            if (OPEN_LETTERS.indexOf(c) < 0) for (int row = 0; row < 8 * big; row++) fill(g, x + middle + 1 - wide, y + row, wide, 1, back.applyAsInt(y + row));
            x += w * big;
        }
    }

    /** One of the panel's buttons: raised when off, sunk and lit in its colour when on, greyed out when it does nothing. */
    private final class Switch extends AbstractButton {
        private final Runnable press;
        private final Supplier<String> label;
        private final BooleanSupplier on, dead;
        private final Supplier<Integer> rgb;

        Switch(int x, int y, int w, int h, Runnable press, Supplier<String> label, BooleanSupplier on, Supplier<Integer> rgb, BooleanSupplier dead) {
            super(x, y, w, h, Component.translatable(LANG + label.get()));
            this.press = press;
            this.label = label;
            this.on = on;
            this.rgb = rgb;
            this.dead = dead;
            active = !dead.getAsBoolean();
        }

        @Override public void onPress() { press.run(); }

        @Override protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            active = !dead.getAsBoolean();
            setMessage(Component.translatable(LANG + label.get()));
            boolean lit = on.getAsBoolean();
            int colour = rgb.get();
            plate(g, getX(), getY(), width, height, lit ? shade(colour, 4, 8) : HULL, lit);
            if (lit) box(g, getX(), getY(), width, height, colour);
            else if (active && isHoveredOrFocused()) box(g, getX(), getY(), width, height, MUTED);
            centre(g, getX() + width / 2, getY() + (height - 7) / 2, getMessage().getString(), !active ? DIM : lit ? colour : INK);
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }

    /** The line beside the module slots: what is fitted. A click on it or on them opens the page. */
    private final class ModulesLine extends AbstractButton {
        private ModulesLine() { super(leftPos + 143, topPos + 195, 150, 20, Component.translatable(LANG + "modules")); }

        @Override public void onPress() { page = true; }

        @Override protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            var names = fitted();
            int x = getX() + 2, y = getY() + 1, wide = 69;
            boolean near = isHoveredOrFocused();
            String all = names.isEmpty() ? say("modules.none") : names.size() == TurretModuleSlots.SLOTS ? say("modules.all") : String.join(", ", names);
            if (names.size() > 2 && font.width(all) > wide) all = say("modules.count", names.size());
            if (names.size() == 2 && font.width(all) > wide) {
                for (int i = 0; i < 2; i++) text(g, x, y + i * 9, names.get(i), near ? YELLOW : INK);
                return;
            }
            text(g, x, y, getMessage().getString(), near ? YELLOW : MUTED);
            text(g, x, y + 9, all, names.isEmpty() ? DIM : INK);
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }
}
