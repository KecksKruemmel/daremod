package dev.kecks.daremod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public final class DareCommand {
    private DareCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("dare")
                .executes(DareCommand::status)
                .then(Commands.literal("skip").executes(DareCommand::skip))
                .then(Commands.literal("top").executes(DareCommand::top))
                .then(Commands.literal("stats")
                        .executes(c -> stats(c, c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> stats(c, EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("force")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(DareCommand::force))
                .then(Commands.literal("toggle")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(DareCommand::toggle))
                .then(Commands.literal("sync")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(DareCommand::sync))
                .then(Commands.literal("interval")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("min", IntegerArgumentType.integer(10, 3600))
                                .then(Commands.argument("max", IntegerArgumentType.integer(10, 3600))
                                        .executes(DareCommand::interval))))
                .then(Commands.literal("give")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("type", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(Dares.ids(), b))
                                        .executes(DareCommand::give))))
                .then(Commands.literal("punish")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("penalty", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(Penalties.ids(), b))
                                        .executes(DareCommand::punish)))));
    }

    private static int reply(CommandContext<CommandSourceStack> c, Component msg) {
        c.getSource().sendSuccess(() -> msg, false);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        PlayerState st = DareManager.state(p);
        if (st.dare != null) {
            return reply(c, Msg.prefix().append(Msg.text("Current dare: " + st.dare.text()
                    + " (" + (st.ticksLeft / 20) + "s left)", ChatFormatting.YELLOW)));
        }
        reply(c, Msg.prefix().append(Msg.text("Dare Mod: random dares, real loot, hilarious punishments.", ChatFormatting.YELLOW)));
        reply(c, Msg.text("Next dare in about " + DareManager.secondsUntilNext() + " seconds.", ChatFormatting.GRAY));
        reply(c, Msg.text("/dare skip (chicken out = punishment), /dare stats, /dare top", ChatFormatting.GRAY));
        return 1;
    }

    private static int skip(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        if (!DareManager.skip(c.getSource().getServer(), p)) {
            c.getSource().sendFailure(Component.literal("You have no active dare. Nothing to chicken out of."));
            return 0;
        }
        return 1;
    }

    private static int stats(CommandContext<CommandSourceStack> c, ServerPlayer target) {
        PlayerState st = DareManager.state(target);
        return reply(c, Msg.prefix().append(Msg.text(st.name + ": " + st.completed + " completed, " + st.failed
                + " failed, streak " + st.streak + ", best streak " + st.bestStreak
                + (st.immunity ? ", holds a GET OUT OF SHAME FREE card" : ""), ChatFormatting.YELLOW)));
    }

    private static int top(CommandContext<CommandSourceStack> c) {
        List<PlayerState> all = new ArrayList<>(DareManager.STATES.values());
        all.sort(Comparator.comparingInt((PlayerState s) -> s.completed).reversed());
        reply(c, Msg.prefix().append(Msg.text("Dare leaderboard", ChatFormatting.GOLD)));
        int rank = 1;
        for (PlayerState s : all) {
            if (rank > 5) break;
            reply(c, Msg.text("#" + rank + " " + s.name + ": " + s.completed + " completed, " + s.failed + " failed",
                    ChatFormatting.YELLOW));
            rank++;
        }
        return 1;
    }

    private static int force(CommandContext<CommandSourceStack> c) {
        if (!DareManager.forceRound()) {
            c.getSource().sendFailure(Component.literal("A dare round is already running."));
            return 0;
        }
        return reply(c, Msg.prefix().append(Msg.text("Starting a dare round right now.", ChatFormatting.YELLOW)));
    }

    private static int toggle(CommandContext<CommandSourceStack> c) {
        DareConfig.enabled = !DareConfig.enabled;
        DareConfig.save();
        return reply(c, Msg.prefix().append(Msg.text("Dare Mod is now " + (DareConfig.enabled ? "ON" : "OFF"), ChatFormatting.YELLOW)));
    }

    private static int sync(CommandContext<CommandSourceStack> c) {
        DareConfig.syncDares = !DareConfig.syncDares;
        DareConfig.save();
        return reply(c, Msg.prefix().append(Msg.text("Same dare for everyone (race mode): "
                + (DareConfig.syncDares ? "ON" : "OFF"), ChatFormatting.YELLOW)));
    }

    private static int interval(CommandContext<CommandSourceStack> c) {
        int min = IntegerArgumentType.getInteger(c, "min");
        int max = Math.max(min, IntegerArgumentType.getInteger(c, "max"));
        DareConfig.minIntervalSeconds = min;
        DareConfig.maxIntervalSeconds = max;
        DareConfig.save();
        return reply(c, Msg.prefix().append(Msg.text("Dares now come every " + min + " to " + max + " seconds.", ChatFormatting.YELLOW)));
    }

    private static int give(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        if (!DareConfig.enabled) {
            c.getSource().sendFailure(Component.literal("Dare Mod is OFF. Use /dare toggle first."));
            return 0;
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "players");
        String type = StringArgumentType.getString(c, "type");
        Dare d = Dares.byId(type, c.getSource().getServer().overworld().getRandom());
        if (d == null) {
            c.getSource().sendFailure(Component.literal("Unknown dare type. Use tab completion."));
            return 0;
        }
        int given = 0;
        for (ServerPlayer p : players) {
            DareManager.giveDare(p, d);
            given++;
        }
        return reply(c, Msg.prefix().append(Msg.text("Gave a " + type + " dare to " + given + " player(s)", ChatFormatting.YELLOW)));
    }

    private static int punish(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "players");
        Penalty pen = Penalties.byId(StringArgumentType.getString(c, "penalty"));
        if (pen == null) {
            c.getSource().sendFailure(Component.literal("Unknown punishment. Use tab completion."));
            return 0;
        }
        for (ServerPlayer p : players) {
            DareManager.applyPenalties(c.getSource().getServer(), p, DareManager.state(p), 1, pen);
        }
        return reply(c, Msg.prefix().append(Msg.text("Punished " + players.size() + " player(s) with " + pen.name(), ChatFormatting.YELLOW)));
    }
}
