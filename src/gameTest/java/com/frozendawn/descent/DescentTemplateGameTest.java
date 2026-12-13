package com.frozendawn.descent;

import com.frozendawn.FrozenDawn;
import com.frozendawn.gametest.GameTestReporting;
import com.frozendawn.gametest.GameTestTemplates;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The descent's templates load at their recorded sizes and carry no text (CH-44) and nothing of anyone's (CH-45). */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DescentTemplateGameTest {
    /** Block and item ids that carry or hold text. */
    private static final Set<String> TEXT = Set.of("lectern", "written_book", "writable_book", "filled_map", "map",
            "name_tag", "book", "enchanted_book", "knowledge_book");
    /** Things in chamber zero or the crawl that would make them someone's. */
    private static final Set<String> SOMEONES = Set.of("respawn_anchor", "player_head", "player_wall_head", "chest",
            "trapped_chest", "barrel", "ender_chest", "armor_stand", "lodestone");

    @BeforeBatch(batch = "descent_templates")
    public static void report(ServerLevel level) {
        GameTestReporting.installReporter(level);
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_templates", timeoutTicks = 20)
    public static void everyTemplateLoads(GameTestHelper h) {
        for (DescentLayout.Piece piece : DescentLayout.pieces()) {
            StructureTemplate template = template(h, piece.template());
            Vec3i size = template.getSize();
            h.assertTrue(size.equals(piece.size()), piece.id() + " is " + size + ", recorded " + piece.size());
            h.assertTrue(!saved(h, template).getList("blocks", Tag.TAG_COMPOUND).isEmpty(), piece.id() + " has blocks");
        }
        h.succeed();
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_templates", timeoutTicks = 20)
    public static void noTemplateCarriesText(GameTestHelper h) {
        List<String> found = new ArrayList<>();
        for (DescentLayout.Piece piece : DescentLayout.pieces()) {
            CompoundTag saved = saved(h, template(h, piece.template()));
            for (String name : paletteNames(saved)) {
                String path = ResourceLocation.parse(name).getPath();
                if (path.contains("sign") || path.contains("banner") || TEXT.contains(path)) found.add(piece.id() + ": " + name);
            }
            for (Tag block : saved.getList("blocks", Tag.TAG_COMPOUND)) {
                if (((CompoundTag) block).contains("nbt")) scan(piece.id(), ((CompoundTag) block).getCompound("nbt"), found);
            }
            for (Tag entity : saved.getList("entities", Tag.TAG_COMPOUND)) {
                CompoundTag nbt = ((CompoundTag) entity).getCompound("nbt");
                String id = ResourceLocation.parse(nbt.getString("id")).getPath();
                if (id.contains("item_frame") || id.equals("item_display") || id.equals("text_display")) {
                    found.add(piece.id() + ": " + id);
                }
                scan(piece.id(), nbt, found);
            }
        }
        h.assertTrue(found.isEmpty(), "text in the descent: " + found);
        h.succeed();
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_templates", timeoutTicks = 20)
    public static void chamberZeroIsNobodys(GameTestHelper h) {
        List<String> found = new ArrayList<>();
        for (String id : List.of("crawl", "chamber_zero")) {
            CompoundTag saved = saved(h, template(h, DescentLayout.piece(id).orElseThrow().template()));
            for (String name : paletteNames(saved)) {
                String path = ResourceLocation.parse(name).getPath();
                var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(name));
                if (path.endsWith("_bed") || SOMEONES.contains(path) || block instanceof DescentInstrumentBlock) {
                    found.add(id + ": " + name);
                }
            }
            for (Tag entity : saved.getList("entities", Tag.TAG_COMPOUND)) {
                String eid = ((CompoundTag) entity).getCompound("nbt").getString("id");
                if (SOMEONES.contains(ResourceLocation.parse(eid).getPath())) found.add(id + ": " + eid);
            }
        }
        h.assertTrue(found.isEmpty(), "someone's things below the count: " + found);
        h.succeed();
    }

    private static StructureTemplate template(GameTestHelper h, ResourceLocation id) {
        var template = h.getLevel().getStructureManager().get(id);
        if (template.isEmpty()) throw new AssertionError("no template " + id);
        return template.get();
    }

    private static CompoundTag saved(GameTestHelper h, StructureTemplate template) {
        return template.save(new CompoundTag());
    }

    private static List<String> paletteNames(CompoundTag saved) {
        List<String> names = new ArrayList<>();
        ListTag palette = saved.getList("palette", Tag.TAG_COMPOUND);
        for (Tag entry : palette) names.add(((CompoundTag) entry).getString("Name"));
        return names;
    }

    /** Any custom name, written text or text-bearing item anywhere inside {@code tag}. */
    private static void scan(String piece, CompoundTag tag, List<String> found) {
        for (String key : tag.getAllKeys()) {
            Tag value = tag.get(key);
            if (key.equals("CustomName") || key.equals("minecraft:custom_name") || key.equals("minecraft:item_name")
                    || key.equals("minecraft:written_book_content") || key.equals("minecraft:writable_book_content")
                    || key.equals("front_text") || key.equals("back_text")) {
                found.add(piece + ": " + key);
            }
            if (key.equals("id") && value instanceof net.minecraft.nbt.StringTag s
                    && TEXT.contains(ResourceLocation.parse(s.getAsString()).getPath())) {
                found.add(piece + ": " + s.getAsString());
            }
            if (value instanceof CompoundTag c) scan(piece, c, found);
            if (value instanceof ListTag list) {
                for (Tag item : list) if (item instanceof CompoundTag c) scan(piece, c, found);
            }
        }
    }
}
