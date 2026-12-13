package com.frozendawn.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandSourceStack;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class FrozenDawnCommandTreeTest {

    @Test
    void publicRootContainsOnlyDiagnosticsAndDebugGateway() {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher();
        CommandNode<CommandSourceStack> root = dispatcher.getRoot().getChild("frozendawn");

        assertEquals(Set.of("help", "status", "locate", "win", "debug"),
                childNames(root));
        assertNull(root.getChild("world"));
        assertNull(root.getChild("hearth"));
        assertNull(root.getChild("aggregate"));
        assertNull(root.getChild("suit"));
    }

    @Test
    void debugSurfaceIsGroupedByAuthorityDomain() {
        CommandNode<CommandSourceStack> debug = dispatcher().getRoot()
                .getChild("frozendawn").getChild("debug");

        // "flora", "payoff", "ending" and "descent" are development-only; tests run as a development build.
        assertEquals(Set.of("world", "hearth", "heart", "postmaeve",
                        "aggregate", "architect", "maeve", "uplink", "shepherd", "cyclone", "suit", "terminus", "lore", "flora", "payoff", "ending",
                        "descent"), childNames(debug));
        assertNotNull(debug.getChild("postmaeve").getChild("bloom"));
        assertNull(debug.getChild("hearth").getChild("postmaeve"));
        assertNull(debug.getChild("hearth").getChild("heart"));
        assertNull(debug.getChild("hearth").getChild("lore"));
    }

    @Test
    void destructiveCommandsRequireExplicitConfirmation() {
        CommandNode<CommandSourceStack> debug = dispatcher().getRoot()
                .getChild("frozendawn").getChild("debug");

        assertNotNull(debug.getChild("world").getChild("reset").getChild("confirm"));
        assertNotNull(debug.getChild("heart").getChild("reset").getChild("confirm"));
        assertNotNull(debug.getChild("aggregate").getChild("reset").getChild("confirm"));
        assertNotNull(debug.getChild("lore").getChild("reset-world-semantic")
                .getChild("confirm"));
        assertNotNull(debug.getChild("lore").getChild("loop").getChild("reset")
                .getChild("confirm").getCommand());
        assertNull(debug.getChild("lore").getChild("loop").getChild("reset").getCommand());
        assertNull(debug.getChild("world").getChild("reset").getCommand());
        assertNull(debug.getChild("aggregate").getChild("resolve").getCommand());
    }

    @Test
    void theReturnNoticeHasADevOnlyOweAndAConfirmedReset() {
        CommandNode<CommandSourceStack> notice = dispatcher().getRoot()
                .getChild("frozendawn").getChild("debug").getChild("hearth").getChild("notice");
        assertNotNull(notice.getCommand());
        // "owe" and "reset" are development-only; tests run as a development build.
        assertNotNull(notice.getChild("owe").getCommand());
        assertNull(notice.getChild("reset").getCommand());
        assertNotNull(notice.getChild("reset").getChild("confirm").getCommand());
    }

    @Test
    void theLastMemoryNodeHasADevOnlyPreview() {
        CommandNode<CommandSourceStack> heart = dispatcher().getRoot()
                .getChild("frozendawn").getChild("debug").getChild("heart");
        // Development-only; tests run as a development build.
        assertNotNull(heart.getChild("memory5").getCommand());
        for (String sample : Set.of("main", "peaceful", "massacre")) {
            assertNotNull(heart.getChild("memory5").getChild("sample").getChild(sample).getCommand(), sample);
        }
    }

    @Test
    void eitherEndingPlaysOnDemand() {
        CommandNode<CommandSourceStack> play = dispatcher().getRoot()
                .getChild("frozendawn").getChild("debug").getChild("ending").getChild("play");
        // Development-only; tests run as a development build.
        assertEquals(Set.of("plain", "truth"), childNames(play));
        assertNotNull(play.getChild("plain").getCommand());
        assertNotNull(play.getChild("truth").getCommand());
    }

    @Test
    void eachDescentClipPlaysOnDemand() {
        CommandNode<CommandSourceStack> play = dispatcher().getRoot()
                .getChild("frozendawn").getChild("debug").getChild("descent").getChild("play");
        // Development-only; tests run as a development build.
        assertEquals(Set.of("music_box", "maunder", "famine", "late_antique", "bronze_age", "four_kiloyear",
                "eight_kiloyear", "younger_dryas", "glacial_maximum", "icicle"), childNames(play));
        for (CommandNode<CommandSourceStack> clip : play.getChildren()) assertNotNull(clip.getCommand(), clip.getName());
    }

    @Test
    void theDescentPlacesAndGoesToEachPiece() {
        CommandNode<CommandSourceStack> descent = dispatcher().getRoot()
                .getChild("frozendawn").getChild("debug").getChild("descent");
        // Development-only; tests run as a development build.
        assertEquals(Set.of("play", "place", "goto", "where", "here"), childNames(descent));
        for (String leaf : List.of("place", "where", "here")) assertNotNull(descent.getChild(leaf).getCommand(), leaf);
        CommandNode<CommandSourceStack> go = descent.getChild("goto");
        assertEquals(Set.of("site", "house_1816", "maunder", "famine", "late_antique", "bronze_age", "four_kiloyear",
                "eight_kiloyear", "younger_dryas", "glacial_maximum", "crawl", "chamber_zero"), childNames(go));
        for (CommandNode<CommandSourceStack> piece : go.getChildren()) assertNotNull(piece.getCommand(), piece.getName());
    }

    @Test
    void fdRedirectsToTheDebugGateway() {
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher();
        CommandNode<CommandSourceStack> debug = dispatcher.getRoot()
                .getChild("frozendawn").getChild("debug");
        assertSame(debug, dispatcher.getRoot().getChild("fd").getRedirect());
    }

    @Test
    void primaryStatusesKeepDeepDiagnosticsBehindVerbose() {
        CommandNode<CommandSourceStack> debug = dispatcher().getRoot()
                .getChild("frozendawn").getChild("debug");

        assertVerbose(debug.getChild("world").getChild("status"));
        assertVerbose(debug.getChild("hearth").getChild("status"));
        assertNotNull(debug.getChild("hearth").getChild("list").getChild("verbose"));
        assertVerbose(debug.getChild("heart").getChild("status"));
        assertVerbose(debug.getChild("postmaeve").getChild("status"));
        assertVerbose(debug.getChild("aggregate").getChild("status"));
        assertVerbose(debug.getChild("aggregate").getChild("stillpoint")
                .getChild("status"));
        assertVerbose(debug.getChild("suit").getChild("status"));
        assertVerbose(debug.getChild("suit").getChild("hearthrot")
                .getChild("status"));
        assertVerbose(debug.getChild("lore").getChild("status"));
        assertNotNull(debug.getChild("lore").getChild("loop").getChild("status").getCommand());
        assertNotNull(debug.getChild("lore").getChild("loop").getChild("play").getChild("beat").getCommand());
        assertNotNull(debug.getChild("lore").getChild("loop").getChild("owe-broken").getCommand());
    }

    @Test
    void aReleaseBuildKeepsTheLoopsPlaytestCommandsOut() {
        CommandNode<CommandSourceStack> loop = ThaevenLoreCommand.commands(false).build().getChild("loop");

        assertEquals(Set.of("status", "reset"), childNames(loop));
    }

    @Test
    void architectLabHasAFullResetAndOperatorBoundary() {
        var commands = dispatcher();
        var architect = commands.getRoot().getChild("frozendawn").getChild("debug").getChild("architect");
        var maeve = commands.getRoot().getChild("frozendawn").getChild("debug").getChild("maeve");
        assertEquals(Set.of("status", "dump", "explain", "confidence"), childNames(maeve));
        var lab = architect.getChild("lab");
        assertNotNull(lab.getChild("reset").getCommand());
        assertNotNull(lab.getChild("run").getCommand());
        assertNotNull(lab.getChild("dump").getCommand());
        for (int permission : new int[]{1, 2}) {
            var source = new CommandSourceStack(net.minecraft.commands.CommandSource.NULL,
                    net.minecraft.world.phys.Vec3.ZERO, net.minecraft.world.phys.Vec2.ZERO, null, permission,
                    "test", net.minecraft.network.chat.Component.literal("test"), null, null);
            assertEquals(permission == 2, architect.getRequirement().test(source));
            assertEquals(permission == 2, maeve.getRequirement().test(source));
            assertEquals(permission == 2, commands.getRoot().getChild("fd").getRequirement().test(source));
        }
    }

    private static CommandDispatcher<CommandSourceStack> dispatcher() {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        FrozenDawnCommand.register(dispatcher);
        return dispatcher;
    }

    private static Set<String> childNames(CommandNode<CommandSourceStack> node) {
        return node.getChildren().stream().map(CommandNode::getName)
                .collect(Collectors.toSet());
    }

    private static void assertVerbose(CommandNode<CommandSourceStack> status) {
        assertNotNull(status);
        assertNotNull(status.getChild("verbose"));
    }
}
