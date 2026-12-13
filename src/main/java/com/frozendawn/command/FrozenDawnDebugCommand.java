package com.frozendawn.command;

import com.frozendawn.lore.PayoffState;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** Composes the operator surface without duplicating any gameplay authority. */
final class FrozenDawnDebugCommand {
    static final List<String> HELP_CATEGORIES = List.of(
            "world", "hearth", "heart", "postmaeve", "aggregate", "architect", "maeve", "uplink", "shepherd", "suit", "lore", "terminus");

    private static final List<String> HEARTH_CHILDREN = List.of(
            "status", "list", "locate", "force-select", "reconcile", "watcher",
            "population", "master", "architect", "transmission", "notice", "survey",
            "relationship", "violation", "mood", "advance");

    private FrozenDawnDebugCommand() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> commands() {
        LiteralCommandNode<CommandSourceStack> legacyHearth =
                FrozenDawnHearthCommand.hearthCommands().build();
        CommandNode<CommandSourceStack> postMaeve = requiredChild(legacyHearth, "postmaeve");
        postMaeve.addChild(requiredChild(legacyHearth, "bloom"));
        CommandNode<CommandSourceStack> heart = requiredChild(legacyHearth, "heart");
        // Development builds only: show the caller the last memory node from their own ledger.
        if (!net.neoforged.fml.loading.FMLEnvironment.production) heart.addChild(heartMemoryPreview().build());

        LiteralArgumentBuilder<CommandSourceStack> hearth = Commands.literal("hearth")
                .executes(command(legacyHearth));
        for (String child : HEARTH_CHILDREN) {
            hearth.then(requiredChild(legacyHearth, child));
        }

        LiteralArgumentBuilder<CommandSourceStack> debug = Commands.literal("debug")
                .requires(source -> source.hasPermission(2))
                .executes(context -> sendHelp(context.getSource(), "debug"))
                .then(FrozenDawnWorldCommand.worldCommands())
                .then(hearth)
                .then(heart)
                .then(postMaeve)
                .then(AggregateCommand.commands())
                .then(ArchitectDebugCommand.commands())
                .then(MaeveDebugCommand.commands())
                .then(UplinkDebugCommand.commands())
                .then(ShepherdDebugCommand.commands())
                .then(CycloneDebugCommand.commands())
                .then(FrozenDawnSuitCommand.suitCommands())
                .then(TerminusDebugCommand.commands())
                .then(requiredChild(legacyHearth, "lore"));
        // Development builds only: force natural Cold Flora spawn tries and report why they fail.
        if (!net.neoforged.fml.loading.FMLEnvironment.production) debug.then(FloraDebugCommand.commands());
        // Development builds only: read the payoff flag, clear it so a playtest can fire it again, or replay the opening.
        if (!net.neoforged.fml.loading.FMLEnvironment.production) debug.then(payoffCommands());
        // Development builds only: play either ending's screen to the caller, without launching or saving anything.
        if (!net.neoforged.fml.loading.FMLEnvironment.production) debug.then(endingCommands());
        // Development builds only: play a descent clip at the caller, place the descent, or go to one of its pieces.
        if (!net.neoforged.fml.loading.FMLEnvironment.production) debug.then(descentCommands());
        return debug;
    }

    /** The last memory node from the caller's own ledger, or from one of the spec's three sample runs. */
    private static LiteralArgumentBuilder<CommandSourceStack> heartMemoryPreview() {
        LiteralArgumentBuilder<CommandSourceStack> sample = Commands.literal("sample");
        for (var entry : java.util.Map.of(
                "main", new com.frozendawn.homo.HeartMemoryLedger(4, 12, 31, 3, 38, 5, false),
                "peaceful", new com.frozendawn.homo.HeartMemoryLedger(4, 12, 0, 0, 0, 7, false),
                "massacre", new com.frozendawn.homo.HeartMemoryLedger(4, 12, 31, 9, 40, 5, true)).entrySet()) {
            sample.then(Commands.literal(entry.getKey()).executes(context ->
                    showMemory(context.getSource().getPlayerOrException(), entry.getValue())));
        }
        return Commands.literal("memory5")
                .executes(context -> {
                    var player = context.getSource().getPlayerOrException();
                    return showMemory(player, com.frozendawn.homo.HeartMemoryLedger.of(player));
                })
                .then(sample);
    }

    private static int showMemory(net.minecraft.server.level.ServerPlayer player,
                                  com.frozendawn.homo.HeartMemoryLedger ledger) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                new com.frozendawn.network.HeartMemoryNodeEventPayload(-1,
                        com.frozendawn.homo.HeartLattice.NODE_COUNT - 1, 0, 0, ledger, true));
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> payoffCommands() {
        return Commands.literal("payoff")
                .then(Commands.literal("status").executes(context -> {
                    var server = context.getSource().getServer();
                    context.getSource().sendSuccess(() -> Component.literal(PayoffState.describe(server)), false);
                    return 1;
                }))
                .then(Commands.literal("reset").executes(context -> {
                    PayoffState.setForTest(context.getSource().getServer(), false);
                    context.getSource().sendSuccess(() -> Component.literal("Payoff cleared: not fired, Terminus unturned"), true);
                    return 1;
                }))
                // Plays the first-join opening again, so a playtest can compare it with the replay.
                .then(Commands.literal("opening").executes(context -> {
                    var player = context.getSource().getPlayerOrException();
                    com.frozendawn.event.WorldTickHandler.freezeForAwakening(player);
                    net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new com.frozendawn.network.OpenOrsaAwakeningPayload());
                    return 1;
                }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> endingCommands() {
        LiteralArgumentBuilder<CommandSourceStack> play = Commands.literal("play");
        for (var entry : java.util.Map.of("plain", false, "truth", true).entrySet()) {
            play.then(Commands.literal(entry.getKey()).executes(context -> {
                var player = context.getSource().getPlayerOrException();
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                        com.frozendawn.world.RocketLaunchManager.buildEndingPayload(
                                player.serverLevel(), player, entry.getValue()));
                return 1;
            }));
        }
        return Commands.literal("ending").then(play);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> descentCommands() {
        LiteralArgumentBuilder<CommandSourceStack> play = Commands.literal("play");
        for (com.frozendawn.descent.DescentEra era : com.frozendawn.descent.DescentEra.values()) {
            play.then(Commands.literal(era.clipName()).executes(context ->
                    playAtCaller(context.getSource(), era.sound(), net.minecraft.sounds.SoundSource.BLOCKS)));
        }
        play.then(Commands.literal("icicle").executes(context -> playAtCaller(context.getSource(),
                com.frozendawn.init.ModSounds.DESCENT_ICICLE, net.minecraft.sounds.SoundSource.AMBIENT)));
        LiteralArgumentBuilder<CommandSourceStack> go = Commands.literal("goto");
        for (com.frozendawn.descent.DescentLayout.Piece piece : com.frozendawn.descent.DescentLayout.pieces()) {
            go.then(Commands.literal(piece.id()).executes(context -> gotoPiece(context.getSource(), piece)));
        }
        return Commands.literal("descent").then(play)
                .then(Commands.literal("place").executes(context -> placeDescent(context.getSource())))
                .then(go)
                .then(Commands.literal("where").executes(context -> whereDescent(context.getSource())))
                .then(Commands.literal("here").executes(context -> descentHere(context.getSource())));
    }

    /** The world's descent: the candidate being watched and how much of its footprint is fresh, or the built hatch. */
    private static int whereDescent(CommandSourceStack source) {
        var level = source.getServer().overworld();
        var state = com.frozendawn.data.DescentSiteState.get(source.getServer());
        if (state.built()) {
            var hatch = state.hatch();
            source.sendSuccess(() -> Component.literal("Descent built: hatch at " + hatch.toShortString() + " ")
                    .append(goButton("[Go to the hatch]", "/tp @s " + hatch.getX() + " " + (hatch.getY() + 1) + " " + hatch.getZ())), false);
            return 1;
        }
        var top = com.frozendawn.descent.DescentSitePlacement.candidate(level, state);
        if (top == null) {
            source.sendFailure(Component.literal("No descent planned yet"));
            return 0;
        }
        var box = com.frozendawn.descent.DescentLayout.box(top);
        int footprint = com.frozendawn.descent.DescentSitePlan.footprint(top).size();
        int x = (box.minX() + box.maxX()) / 2, z = (box.minZ() + box.maxZ()) / 2;
        source.sendSuccess(() -> Component.literal("Descent candidate " + state.progress().index() + " centred at "
                + x + ", " + z + ": " + state.progress().fresh().size() + " of " + footprint + " footprint chunks fresh ")
                .append(goButton("[Go to the candidate]", "/spreadplayers " + x + " " + z + " 0 16 false @s")), false);
        return 1;
    }

    private static Component goButton(String label, String command) {
        return Component.literal(label).withStyle(style -> style.withColor(net.minecraft.ChatFormatting.YELLOW)
                .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, command)));
    }

    /** Builds the world's descent with its hatch at the caller's column, skipping the checks. */
    private static int descentHere(CommandSourceStack source) {
        var level = source.getServer().overworld();
        if (source.getLevel() != level) {
            source.sendFailure(Component.literal("The descent is built in the overworld"));
            return 0;
        }
        var state = com.frozendawn.data.DescentSiteState.get(source.getServer());
        net.minecraft.core.BlockPos feet = net.minecraft.core.BlockPos.containing(source.getPosition());
        if (!com.frozendawn.descent.DescentSitePlacement.here(level, state, feet.getX(), feet.getZ())) {
            source.sendFailure(Component.literal("This world already has its descent: hatch at " + state.hatch().toShortString()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Descent built: hatch at " + state.hatch().toShortString()), false);
        return 1;
    }

    /** Places the whole stack with the site's floor at the caller's feet, going down, and records it as known space. */
    private static int placeDescent(CommandSourceStack source) {
        var site = com.frozendawn.descent.DescentLayout.pieces().getFirst();
        net.minecraft.core.BlockPos feet = net.minecraft.core.BlockPos.containing(source.getPosition());
        List<net.minecraft.core.BlockPos> origins =
                com.frozendawn.descent.DescentPlacer.place(source.getLevel(), feet.subtract(site.entry()));
        if (source.getLevel().dimension() == net.minecraft.world.level.Level.OVERWORLD)
            com.frozendawn.data.DescentSiteState.get(source.getServer()).record(com.frozendawn.descent.DescentSitePlacement.boxes(origins));
        var bottom = com.frozendawn.descent.DescentLayout.pieces().getLast();
        net.minecraft.core.BlockPos end = origins.getLast().offset(bottom.exit());
        source.sendSuccess(() -> Component.literal("Descent placed: top " + feet.toShortString()
                + ", bottom " + end.toShortString()), false);
        return 1;
    }

    /** Moves the caller to a piece's entry in the last stack placed this session. */
    private static int gotoPiece(CommandSourceStack source, com.frozendawn.descent.DescentLayout.Piece piece)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var placed = com.frozendawn.descent.DescentPlacer.last();
        if (placed == null) {
            source.sendFailure(Component.literal("No descent placed this session: use /fd descent place"));
            return 0;
        }
        var level = source.getServer().getLevel(placed.dimension());
        int index = com.frozendawn.descent.DescentLayout.pieces().indexOf(piece);
        net.minecraft.core.BlockPos at = placed.origins().get(index).offset(piece.entry());
        var player = source.getPlayerOrException();
        player.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, player.getYRot(), player.getXRot());
        return 1;
    }

    private static int playAtCaller(CommandSourceStack source,
                                    net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound,
                                    net.minecraft.sounds.SoundSource category) {
        var at = source.getPosition();
        source.getLevel().playSeededSound(null, at.x, at.y, at.z, sound, category, 1.0F, 1.0F,
                source.getLevel().getRandom().nextLong());
        return 1;
    }

    static int sendHelp(CommandSourceStack source, String requestedCategory) {
        String category = requestedCategory.toLowerCase(Locale.ROOT);
        List<String> lines = switch (category) {
            case "world" -> List.of(
                    "/fd world status [verbose] | catchup | pause | preset <name>",
                    "/fd world reactorsite (builds a ruined ORSA reactor 24 blocks ahead)",
                    "/fd world set day <day>",
                    "/fd world set phase <phase> [early|mid|late]",
                    "/fd world reset confirm");
            case "hearth" -> List.of(
                    "/fd hearth status [verbose] | list [verbose]",
                    "/fd hearth locate <major|minor> | reconcile",
                    "/fd hearth advance <ticks|days> <amount>",
                    "/fd hearth population|master|architect|watcher|mood|relationship");
            case "heart" -> List.of(
                    "/fd heart status [verbose] | start | set-stage <stage>",
                    "/fd heart load|nodes|collapse|maeve",
                    "/fd heart reset confirm");
            case "postmaeve" -> List.of(
                    "/fd postmaeve status [verbose] | encounters | moon | bloom",
                    "/fd postmaeve <archivist|rimebound|resonant|remnant|frostwrithe> ...",
                    "Use tab completion for spawn, force, set, purge, and reset actions.");
            case "aggregate" -> List.of(
                    "/fd aggregate status [verbose] | pressure | stage | spawn | trait",
                    "/fd aggregate stillpoint ...",
                    "/fd aggregate resolve confirm | reset confirm");
            case "architect" -> List.of(
                    "/fd architect lab setup|reset|run|dump|inspect",
                    "/fd architect lab scenario <name> | target static|live | seed <seed>",
                    "/fd architect list (every loaded Architect; use selectors or UUIDs)",
                    "/fd architect inspect|dump|stop <entity>",
                    "/fd architect record <entity> [seed] (starts a fresh journal)",
                    "/fd architect mark <entity> <label>",
                    "/fd architect approach <entity> <target> (forces a live approach run)",
                    "/fd architect reset <entity> (clears planner and recovery state)",
                    "Lab worlds: /function frozendawn:lab/help");
            case "maeve" -> List.of(
                    "/fd maeve status",
                    "/fd maeve dump [player-or-uuid] (yourself by default; console requires a subject)",
                    "/fd maeve explain <pattern> [player-or-uuid] (belief, evidence, contradictions and uncertainty)",
                    "Read-only tactical beliefs, observed evidence, commitment decisions and cooldowns.");
            case "uplink" -> List.of(
                    "/fd uplink dump (archive progress, cooldown, signal sites, pressure and supply drops)");
            case "shepherd" -> List.of(
                    "/fd shepherd dump (stage, last position, follower, affinity, flags and the node she would resume)",
                    "/fd shepherd state (her feelings and drives) | why (what her resting face comes from)",
                    "/fd shepherd mind (coherence, stage, walls found, and what she makes of each person)",
                    "/fd shepherd coherence <0-1> (set her coherence, to see a slow reply; her floor is 0.3)",
                    "/fd shepherd saw <deed> (a deed through the real door: cooldown and range apply)",
                    "/fd shepherd feel <feeling> (a feeling at its fullest, to look at her face)",
                    "/fd shepherd want <drive> <0-1> (set a want, to see what she does about it)",
                    "/fd shepherd witness <wall> (bring her to the walls and have her find this one)",
                    "/fd shepherd slip (the recording cuts in over her at the next poll, if the moment allows)",
                    "/fd shepherd replay (clear her score and flags and restart the first meeting on the next right-click)",
                    "/fd shepherd affinity <value> (set her score, -1000 to 1000)",
                    "/fd shepherd skipday (run her cooldowns, and if nobody is near her, her clock on you, a day on)",
                    "/fd shepherd resetgap (let her speak up unasked at the next poll)",
                    "/fd shepherd hearthhere (treat your spot as a Hearth for her line about the wall)");
            case "terminus" -> List.of(
                    "/fd terminus status | restore (clears your toll) | due (half a heart back now) | turned <true|false> (the world's log)",
                    "/fd terminus vault place (a new site and vault 32 blocks ahead) | reset | status | fight start | fight round|pull|burn <1-3> | fight clock <seconds>",
                    "Playtest only: in play the toll and the turn never reverse.");
            case "suit" -> List.of(
                    "/fd suit status [verbose] | punctures <0-2>",
                    "/fd suit hearthrot status [verbose] | infect | set-stage ...");
            case "lore" -> List.of(
                    "/fd lore status [verbose] | grant | spawn-carrier | explain",
                    "/fd lore reset-player <player> confirm",
                    "/fd lore reset-world-semantic confirm");
            case "debug" -> List.of(
                    "/fd cyclone status|plan|start <severity> [player] [bearing]|stage <stage>|end",
                    "/fd <world|hearth|heart|postmaeve|aggregate|architect|suit|lore> ...",
                    "Destructive reset, purge, resolve, and completion actions require 'confirm'.",
                    "Use /frozendawn help <category> for focused examples.");
            default -> {
                source.sendFailure(Component.literal(
                        "Unknown category '" + requestedCategory + "'. Expected: "
                                + String.join(", ", HELP_CATEGORIES)));
                yield List.of();
            }
        };
        if (lines.isEmpty()) {
            return 0;
        }
        FrozenDawnCommandOutput.heading(source, title(category) + " Commands");
        for (String line : lines) {
            FrozenDawnCommandOutput.item(source, line);
        }
        return 1;
    }

    private static Command<CommandSourceStack> command(CommandNode<CommandSourceStack> node) {
        Command<CommandSourceStack> command = node.getCommand();
        if (command == null) {
            throw new IllegalStateException("Missing command executor for " + node.getName());
        }
        return command;
    }

    private static CommandNode<CommandSourceStack> requiredChild(
            CommandNode<CommandSourceStack> parent, String name) {
        CommandNode<CommandSourceStack> child = parent.getChild(name);
        if (child == null) {
            throw new IllegalStateException(
                    "Missing command node " + parent.getName() + " " + name);
        }
        return child;
    }

    private static String title(String value) {
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }
}
