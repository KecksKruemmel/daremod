package dev.kecks.daremod;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The brain: schedules rounds, runs dares, hands out rewards and punishments. */
public final class DareManager {
    private DareManager() {}

    public static final Map<UUID, PlayerState> STATES = new HashMap<>();

    private static final class Task {
        int delay;
        final Runnable run;
        Task(int delay, Runnable run) { this.delay = delay; this.run = run; }
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static final RandomSource RNG = RandomSource.create();

    private static final String[] SHAME = {
            "Rookie Loser", "Certified Disappointment", "Professional Clown", "Legend of Failure"
    };

    private static final String[] INSULTS = {
            "%s failed a dare that a sleepy cow could do.",
            "%s choked harder than a chicken in a wind tunnel.",
            "%s just lost to a game with no opponent.",
            "%s tried. The dare tried harder.",
            "%s has the reflexes of a wet noodle.",
            "%s was last seen losing to a pumpkin.",
            "Somewhere a creeper is laughing at %s.",
            "%s failed so hard the villagers are updating their trades.",
            "%s says it was lag. It was not lag.",
            "Breaking news: %s cannot do a dare."
    };

    private static ServerBossEvent idleBar;
    public static boolean active;
    private static int phaseTicks;
    private static int phaseTotal = 1;
    private static int tickCounter;
    private static UUID roundWinner;
    private static int roundSize;

    // ------------------------------------------------------------------ setup

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(DareManager::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(DareManager::onServerStopping);
        ServerTickEvents.END_SERVER_TICK.register(DareManager::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onDisconnect(handler.player));
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> onChat(sender, message.signedContent()));
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (player instanceof ServerPlayer sp) onBreak(sp);
        });
    }

    private static void onServerStarted(MinecraftServer server) {
        STATES.clear();
        TASKS.clear();
        active = false;
        roundWinner = null;
        StatsStore.load(STATES);
        phaseTicks = DareConfig.firstDelaySeconds * 20;
        phaseTotal = Math.max(1, phaseTicks);
        idleBar = new ServerBossEvent(Component.literal("Next dare soon"),
                BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    }

    private static void onServerStopping(MinecraftServer server) {
        for (PlayerState st : STATES.values()) {
            cancelDare(st);
            runCleanups(st);
        }
        StatsStore.save(STATES);
        if (idleBar != null) idleBar.removeAllPlayers();
    }

    public static PlayerState state(ServerPlayer p) {
        PlayerState st = STATES.computeIfAbsent(p.getUUID(), PlayerState::new);
        st.name = p.getName().getString();
        return st;
    }

    // ------------------------------------------------------------------ scheduler

    public static void schedule(int ticks, Runnable r) {
        TASKS.add(new Task(Math.max(1, ticks), r));
    }

    /** Runs cleanup after ticks, or immediately when the player disconnects. */
    public static void timed(PlayerState st, int ticks, Runnable cleanup) {
        st.cleanups.add(cleanup);
        schedule(ticks, () -> {
            if (st.cleanups.remove(cleanup)) safeRun(cleanup);
        });
    }

    private static void runCleanups(PlayerState st) {
        for (Runnable r : new ArrayList<>(st.cleanups)) {
            st.cleanups.remove(r);
            safeRun(r);
        }
    }

    private static void safeRun(Runnable r) {
        try {
            r.run();
        } catch (Exception e) {
            DareMod.LOGGER.warn("Dare task failed", e);
        }
    }

    private static void runTasks() {
        for (int i = 0; i < TASKS.size(); ) {
            Task t = TASKS.get(i);
            if (--t.delay <= 0) {
                TASKS.remove(i);
                safeRun(t.run);
            } else {
                i++;
            }
        }
    }

    // ------------------------------------------------------------------ events

    private static void onJoin(ServerPlayer p) {
        PlayerState st = state(p);
        st.dare = null;
        if (idleBar != null) idleBar.addPlayer(p);
        Msg.chat(p, Msg.prefix().append(Msg.text(
                "This server runs the Dare Mod. Finish dares to win loot. Fail and the game humiliates you. Type /dare for help.",
                ChatFormatting.YELLOW)));
    }

    private static void onDisconnect(ServerPlayer p) {
        PlayerState st = STATES.get(p.getUUID());
        if (st != null) {
            cancelDare(st);
            runCleanups(st);
        }
        if (idleBar != null) idleBar.removePlayer(p);
    }

    private static void onChat(ServerPlayer sender, String content) {
        PlayerState st = STATES.get(sender.getUUID());
        if (st != null && st.dare != null) st.dare.onChat(sender, st.prog, content);
    }

    private static void onBreak(ServerPlayer p) {
        PlayerState st = STATES.get(p.getUUID());
        if (st != null && st.dare != null) st.dare.onBreak(p, st.prog);
    }

    // ------------------------------------------------------------------ main loop

    private static void tick(MinecraftServer server) {
        tickCounter++;
        runTasks();
        if (!DareConfig.enabled || idleBar == null) return;

        List<ServerPlayer> online = server.getPlayerList().getPlayers();

        if (tickCounter % 20 == 0) {
            for (ServerPlayer p : online) {
                PlayerState st = state(p);
                if (p.isAlive()) {
                    st.history.addLast(new PlayerState.Snap(p.level(), p.position()));
                    while (st.history.size() > 6) st.history.pollFirst();
                }
                idleBar.addPlayer(p);
            }
            for (ServerPlayer q : new ArrayList<>(idleBar.getPlayers())) {
                if (!online.contains(q)) idleBar.removePlayer(q);
            }
        }

        if (!active) {
            phaseTicks--;
            if (tickCounter % 10 == 0) updateIdleBar();
            if (phaseTicks <= 0) startRound(server, online);
            return;
        }

        for (ServerPlayer p : new ArrayList<>(online)) {
            PlayerState st = STATES.get(p.getUUID());
            if (st == null || st.dare == null) continue;
            tickPlayer(server, p, st);
        }
        boolean any = false;
        for (PlayerState st : STATES.values()) {
            if (st.dare != null) { any = true; break; }
        }
        if (!any) endRound();
    }

    private static boolean eligible(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && (DareConfig.includeCreative || !p.isCreative());
    }

    private static void startRound(MinecraftServer server, List<ServerPlayer> online) {
        List<ServerPlayer> targets = new ArrayList<>();
        for (ServerPlayer p : online) if (eligible(p)) targets.add(p);
        if (targets.isEmpty()) {
            phaseTicks = 10 * 20;
            phaseTotal = phaseTicks;
            return;
        }
        active = true;
        roundWinner = null;
        roundSize = 0;
        idleBar.setVisible(false);
        Dare shared = DareConfig.syncDares ? Dares.random(RNG) : null;
        for (ServerPlayer p : targets) {
            Dare d = shared != null ? shared : Dares.random(RNG);
            giveDare(p, d);
        }
    }

    /** Gives one player a dare right now (also used by commands). */
    public static void giveDare(ServerPlayer p, Dare d) {
        if (!active) {
            active = true;
            roundWinner = null;
            roundSize = 0;
            if (idleBar != null) idleBar.setVisible(false);
        }
        roundSize++;
        PlayerState st = state(p);
        cancelDare(st);
        st.dare = d;
        st.prog = new Dare.Progress();
        d.start(p, st.prog);
        st.ticksTotal = Math.max(100, (int) (d.seconds() * 20 * DareConfig.timeMultiplier));
        st.ticksLeft = st.ticksTotal;
        st.bar = new ServerBossEvent(Component.literal("DARE"), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_20);
        st.bar.addPlayer(p);
        updateBar(p, st);
        Msg.title(p, Msg.text("DARE!", ChatFormatting.GOLD, ChatFormatting.BOLD),
                Msg.text(d.text(), ChatFormatting.YELLOW), 5, 70, 10);
        Msg.sound(p, SoundEvents.RAID_HORN.value(), 0.6f, 1.0f);
        Msg.chat(p, Msg.prefix().append(Msg.text(d.text(), ChatFormatting.YELLOW))
                .append(Msg.text("  (" + (st.ticksTotal / 20) + " seconds)", ChatFormatting.GRAY)));
    }

    private static void tickPlayer(MinecraftServer server, ServerPlayer p, PlayerState st) {
        if (!p.isAlive()) {
            cancelDare(st);
            Msg.broadcast(server, Msg.prefix().append(Msg.text(
                    st.name + " died during the dare. The dare is cancelled. Respect.", ChatFormatting.GRAY)));
            return;
        }
        Dare.Status r = st.dare.tick(p, st.prog);
        st.ticksLeft--;
        if (r == Dare.Status.SUCCESS) {
            success(server, p, st);
        } else if (r == Dare.Status.FAIL) {
            fail(server, p, st, "failed the dare");
        } else if (st.ticksLeft <= 0) {
            fail(server, p, st, "ran out of time");
        } else if (tickCounter % 4 == 0) {
            updateBar(p, st);
        }
    }

    private static void updateBar(ServerPlayer p, PlayerState st) {
        if (st.bar == null || st.dare == null) return;
        float frac = Mth.clamp(st.ticksLeft / (float) st.ticksTotal, 0f, 1f);
        st.bar.setProgress(frac);
        st.bar.setColor(frac > 0.5f ? BossEvent.BossBarColor.GREEN
                : frac > 0.2f ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
        String pr = st.dare.progress(p, st.prog);
        st.bar.setName(Msg.text("DARE: " + st.dare.text() + (pr.isEmpty() ? "" : "   [" + pr + "]")
                + "   " + (Math.max(st.ticksLeft, 0) / 20 + 1) + "s", ChatFormatting.WHITE));
    }

    private static void cancelDare(PlayerState st) {
        st.dare = null;
        st.prog = null;
        if (st.bar != null) {
            st.bar.removeAllPlayers();
            st.bar = null;
        }
    }

    // ------------------------------------------------------------------ results

    private static void success(MinecraftServer server, ServerPlayer p, PlayerState st) {
        Dare d = st.dare;
        cancelDare(st);
        st.completed++;
        st.streak++;
        st.failStreak = 0;
        st.bestStreak = Math.max(st.bestStreak, st.streak);

        boolean winner = DareConfig.syncDares && roundSize >= 2 && roundWinner == null;
        if (winner) roundWinner = p.getUUID();

        Msg.title(p, Msg.text("DARE COMPLETE!", ChatFormatting.GREEN, ChatFormatting.BOLD),
                Msg.text(winner ? "FIRST PLACE bonus!" : "Streak: " + st.streak, ChatFormatting.YELLOW), 5, 50, 10);
        Msg.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        p.level().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.5, 0.8, 0.5, 0.3);

        Msg.broadcast(server, Msg.prefix()
                .append(Msg.text(st.name, ChatFormatting.GREEN, ChatFormatting.BOLD))
                .append(Msg.text(" completed: " + d.text(), ChatFormatting.GREEN))
                .append(Msg.text(winner ? "  (FIRST!)" : "  (streak " + st.streak + ")", ChatFormatting.GOLD)));
        Rewards.give(p, st, d.difficulty(), winner);
    }

    private static void fail(MinecraftServer server, ServerPlayer p, PlayerState st, String why) {
        Dare d = st.dare;
        cancelDare(st);
        st.failed++;
        st.streak = 0;
        st.failStreak++;

        int shameIdx = Math.min(st.failStreak, SHAME.length) - 1;
        Msg.broadcast(server, Msg.prefix()
                .append(Msg.text(String.format(INSULTS[RNG.nextInt(INSULTS.length)], st.name), ChatFormatting.RED))
                .append(Msg.text("  [" + d.text() + ", " + why + "]", ChatFormatting.GRAY)));
        Msg.broadcast(server, Msg.prefix().append(Msg.text(
                "Shame level " + st.failStreak + ": " + SHAME[shameIdx], ChatFormatting.DARK_RED, ChatFormatting.BOLD)));
        Msg.title(p, Msg.text("DARE FAILED!", ChatFormatting.RED, ChatFormatting.BOLD),
                Msg.text("Shame level " + st.failStreak + ": " + SHAME[shameIdx], ChatFormatting.GRAY), 5, 50, 10);
        Msg.sound(p, SoundEvents.VILLAGER_NO, 1.5f, 0.8f);

        if (st.immunity) {
            st.immunity = false;
            Msg.chat(p, Msg.prefix().append(Msg.text(
                    "Your GET OUT OF SHAME FREE card saved you. No punishment this time.", ChatFormatting.AQUA)));
            return;
        }
        applyPenalties(server, p, st, Math.min(DareConfig.maxPenalties, st.failStreak), null);
    }

    /** Picks and applies punishments, one every 4 seconds. forced != null: apply exactly that one. */
    public static void applyPenalties(MinecraftServer server, ServerPlayer p, PlayerState st, int count, Penalty forced) {
        List<Penalty> picks = new ArrayList<>();
        if (forced != null) picks.add(forced);
        else picks.addAll(Penalties.pick(p, st, count));
        UUID id = p.getUUID();
        for (int i = 0; i < picks.size(); i++) {
            Penalty pen = picks.get(i);
            schedule(i * 80 + 1, () -> {
                ServerPlayer q = server.getPlayerList().getPlayer(id);
                if (q == null || !q.isAlive()) return;
                Msg.title(q, Msg.text(pen.name().toUpperCase(), ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                        Msg.text("PUNISHMENT", ChatFormatting.RED), 5, 50, 10);
                Msg.chat(q, Msg.prefix()
                        .append(Msg.text("Punishment: " + pen.name() + ". ", ChatFormatting.RED, ChatFormatting.BOLD))
                        .append(Msg.text(pen.desc(), ChatFormatting.GRAY)));
                pen.run().accept(new Penalty.Ctx(server, q, st));
            });
        }
    }

    private static void endRound() {
        active = false;
        int span = Math.max(0, DareConfig.maxIntervalSeconds - DareConfig.minIntervalSeconds);
        phaseTicks = (DareConfig.minIntervalSeconds + RNG.nextInt(span + 1)) * 20;
        phaseTotal = Math.max(1, phaseTicks);
        idleBar.setVisible(true);
        updateIdleBar();
        StatsStore.save(STATES);
    }

    private static void updateIdleBar() {
        idleBar.setProgress(Mth.clamp(phaseTicks / (float) phaseTotal, 0f, 1f));
        idleBar.setName(Msg.text("Next dare in " + (Math.max(phaseTicks, 0) / 20 + 1) + "s",
                ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
    }

    // ------------------------------------------------------------------ used by commands

    /** Starts a round now. Returns false when a round is already running. */
    public static boolean forceRound() {
        if (active) return false;
        phaseTicks = 1;
        return true;
    }

    public static boolean skip(MinecraftServer server, ServerPlayer p) {
        PlayerState st = state(p);
        if (st.dare == null) return false;
        fail(server, p, st, "chickened out");
        return true;
    }

    public static int secondsUntilNext() {
        return Math.max(0, phaseTicks) / 20;
    }
}
