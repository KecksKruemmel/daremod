package dev.kecks.daremod;

import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Everything the mod remembers about one player. */
public final class PlayerState {
    public record Snap(ServerLevel level, Vec3 pos) {}

    public final UUID id;
    public String name = "?";

    // active dare
    public Dare dare;
    public Dare.Progress prog;
    public int ticksLeft;
    public int ticksTotal;
    public ServerBossEvent bar;

    // stats
    public int completed;
    public int failed;
    public int streak;
    public int bestStreak;
    public int failStreak;
    /** "Get out of shame free" card: skips the next punishment. */
    public boolean immunity;

    /** Things that must be undone (scale, pumpkin, spawned mobs). Run on disconnect. */
    public final List<Runnable> cleanups = new ArrayList<>();
    /** Position history, one entry per second, used by Lag Spike (rewind). */
    public final ArrayDeque<Snap> history = new ArrayDeque<>();

    public PlayerState(UUID id) {
        this.id = id;
    }
}
