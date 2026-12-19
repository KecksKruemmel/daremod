package dev.kecks.daremod;

import net.minecraft.server.level.ServerPlayer;

/** One kind of dare with its parameters. Instances hold NO per player state, so they can be shared. */
public abstract class Dare {
    public enum Status { RUNNING, SUCCESS, FAIL }

    /** Per player progress of the current dare. */
    public static final class Progress {
        public long base;
        public int count;
        public int ticks;
        public double x, y, z;
        public double acc;
        public float lastYaw;
        public boolean lastSneak;
    }

    /** Text shown to the player, e.g. "Jump 25 times". */
    public abstract String text();

    /** Time limit in seconds. */
    public abstract int seconds();

    /** 1 easy, 2 medium, 3 hard. Decides the reward tier. */
    public int difficulty() {
        return 1;
    }

    public void start(ServerPlayer p, Progress s) {}

    public abstract Status tick(ServerPlayer p, Progress s);

    public String progress(ServerPlayer p, Progress s) {
        return "";
    }

    public void onChat(ServerPlayer p, Progress s, String message) {}

    public void onBreak(ServerPlayer p, Progress s) {}
}
