package dev.kecks.daremod;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.function.Function;

/** All dare types and the weighted random picker. */
public final class Dares {
    private Dares() {}

    private record Entry(int weight, Function<RandomSource, Dare> make) {}

    private static final String[] PHRASES = {
            "I am a potato",
            "my mom is proud of me",
            "I fear nothing but cows",
            "I surrender to the chickens",
            "all hail the pumpkin",
            "I am the dare champion",
            "creepers are my friends",
            "this mod is too hard"
    };

    private static final Block[] STAND_BLOCKS = {Blocks.SAND, Blocks.GRAVEL, Blocks.STONE, Blocks.DIRT, Blocks.GRASS_BLOCK};
    private static final String[] STAND_NAMES = {"Sand", "Gravel", "Stone", "Dirt", "a Grass Block"};

    private static final Item[] COLLECT = {
            Items.OAK_LOG, Items.COBBLESTONE, Items.DIRT, Items.SAND, Items.GRAVEL, Items.COAL, Items.WHEAT_SEEDS, Items.STICK
    };
    private static final int[] COLLECT_N = {8, 20, 32, 16, 12, 4, 6, 8};

    private static final Item[] CRAFT = {Items.CRAFTING_TABLE, Items.WOODEN_PICKAXE, Items.STICK, Items.TORCH, Items.CHEST};
    private static final int[] CRAFT_N = {1, 1, 4, 4, 1};

    private static final List<Entry> ENTRIES = List.of(
            new Entry(10, r -> new JumpDare(r.nextIntBetweenInclusive(15, 40))),
            new Entry(8, r -> new SquatDare(r.nextIntBetweenInclusive(10, 25))),
            new Entry(8, r -> new SpinDare(r.nextIntBetweenInclusive(3, 6))),
            new Entry(8, r -> new FreezeDare(r.nextIntBetweenInclusive(10, 20))),
            new Entry(8, r -> new ChatDare(PHRASES[r.nextInt(PHRASES.length)])),
            new Entry(8, r -> new WalkDare(r.nextIntBetweenInclusive(80, 200))),
            new Entry(6, r -> new StandOnDare(r.nextInt(5))),
            new Entry(4, r -> new WaterDare()),
            new Entry(7, r -> new BreakDare(r.nextIntBetweenInclusive(12, 30))),
            new Entry(6, r -> new ClimbDare(r.nextIntBetweenInclusive(8, 14))),
            new Entry(4, r -> new DigDare(r.nextIntBetweenInclusive(8, 12))),
            new Entry(6, r -> new NoDamageDare(r.nextIntBetweenInclusive(30, 60))),
            new Entry(6, r -> new CollectDare(r.nextInt(COLLECT.length))),
            new Entry(5, r -> new KillDare(r.nextIntBetweenInclusive(1, 3))),
            new Entry(4, r -> new CraftDare(r.nextInt(CRAFT.length)))
    );

    public static List<String> ids() {
        return List.of("jump", "squat", "spin", "freeze", "chat", "walk", "standon", "water",
                "break", "climb", "dig", "nodamage", "collect", "kill", "craft");
    }

    /** A specific dare type with random parameters, or null for an unknown id. */
    public static Dare byId(String id, RandomSource r) {
        return switch (id.toLowerCase()) {
            case "jump" -> new JumpDare(r.nextIntBetweenInclusive(15, 40));
            case "squat" -> new SquatDare(r.nextIntBetweenInclusive(10, 25));
            case "spin" -> new SpinDare(r.nextIntBetweenInclusive(3, 6));
            case "freeze" -> new FreezeDare(r.nextIntBetweenInclusive(10, 20));
            case "chat" -> new ChatDare(PHRASES[r.nextInt(PHRASES.length)]);
            case "walk" -> new WalkDare(r.nextIntBetweenInclusive(80, 200));
            case "standon" -> new StandOnDare(r.nextInt(STAND_BLOCKS.length));
            case "water" -> new WaterDare();
            case "break" -> new BreakDare(r.nextIntBetweenInclusive(12, 30));
            case "climb" -> new ClimbDare(r.nextIntBetweenInclusive(8, 14));
            case "dig" -> new DigDare(r.nextIntBetweenInclusive(8, 12));
            case "nodamage" -> new NoDamageDare(r.nextIntBetweenInclusive(30, 60));
            case "collect" -> new CollectDare(r.nextInt(COLLECT.length));
            case "kill" -> new KillDare(r.nextIntBetweenInclusive(1, 3));
            case "craft" -> new CraftDare(r.nextInt(CRAFT.length));
            default -> null;
        };
    }

    public static Dare random(RandomSource r) {
        int total = 0;
        for (Entry e : ENTRIES) total += e.weight();
        int roll = r.nextInt(total);
        for (Entry e : ENTRIES) {
            roll -= e.weight();
            if (roll < 0) return e.make().apply(r);
        }
        return ENTRIES.get(0).make().apply(r);
    }

    // ------------------------------------------------------------------ helpers

    static int stat(ServerPlayer p, Identifier id) {
        return p.getStats().getValue(Stats.CUSTOM.get(id));
    }

    static int crafted(ServerPlayer p, Item item) {
        return p.getStats().getValue(Stats.ITEM_CRAFTED.get(item));
    }

    static String nameOf(Item item) {
        return new ItemStack(item).getHoverName().getString();
    }

    // ------------------------------------------------------------------ dares

    static final class JumpDare extends Dare {
        final int n;
        JumpDare(int n) { this.n = n; }
        public String text() { return "Jump " + n + " times"; }
        public int seconds() { return 20 + n; }
        public void start(ServerPlayer p, Progress s) { s.base = stat(p, Stats.JUMP); }
        public Status tick(ServerPlayer p, Progress s) {
            s.count = (int) (stat(p, Stats.JUMP) - s.base);
            return s.count >= n ? Status.SUCCESS : Status.RUNNING;
        }
        public String progress(ServerPlayer p, Progress s) { return Math.min(s.count, n) + "/" + n; }
    }

    static final class SquatDare extends Dare {
        final int n;
        SquatDare(int n) { this.n = n; }
        public String text() { return "Squat (sneak) " + n + " times"; }
        public int seconds() { return 25 + n; }
        public void start(ServerPlayer p, Progress s) { s.lastSneak = p.isShiftKeyDown(); }
        public Status tick(ServerPlayer p, Progress s) {
            boolean now = p.isShiftKeyDown();
            if (now && !s.lastSneak) s.count++;
            s.lastSneak = now;
            return s.count >= n ? Status.SUCCESS : Status.RUNNING;
        }
        public String progress(ServerPlayer p, Progress s) { return Math.min(s.count, n) + "/" + n; }
    }

    static final class SpinDare extends Dare {
        final int circles;
        SpinDare(int circles) { this.circles = circles; }
        public String text() { return "Spin around " + circles + " full circles"; }
        public int seconds() { return 25; }
        public void start(ServerPlayer p, Progress s) { s.lastYaw = p.getYRot(); }
        public Status tick(ServerPlayer p, Progress s) {
            float yaw = p.getYRot();
            s.acc += Math.abs(Mth.wrapDegrees(yaw - s.lastYaw));
            s.lastYaw = yaw;
            s.count = (int) (s.acc / 360.0);
            return s.acc >= 360.0 * circles ? Status.SUCCESS : Status.RUNNING;
        }
        public String progress(ServerPlayer p, Progress s) { return Math.min(s.count, circles) + "/" + circles; }
    }

    static final class FreezeDare extends Dare {
        final int sec;
        FreezeDare(int sec) { this.sec = sec; }
        public String text() { return "Do NOT move for " + sec + " seconds"; }
        public int seconds() { return sec + 3; }
        public int difficulty() { return 2; }
        public void start(ServerPlayer p, Progress s) { s.x = p.getX(); s.z = p.getZ(); }
        public Status tick(ServerPlayer p, Progress s) {
            double dx = p.getX() - s.x, dz = p.getZ() - s.z;
            if (dx * dx + dz * dz > 0.64) return Status.FAIL;
            s.ticks++;
            return s.ticks >= sec * 20 ? Status.SUCCESS : Status.RUNNING;
        }
        public String progress(ServerPlayer p, Progress s) { return (s.ticks / 20) + "/" + sec + "s"; }
    }

    static final class ChatDare extends Dare {
        final String phrase;
        ChatDare(String phrase) { this.phrase = phrase; }
        public String text() { return "Say \"" + phrase + "\" in chat"; }
        public int seconds() { return 30; }
        public Status tick(ServerPlayer p, Progress s) { return s.count >= 1 ? Status.SUCCESS : Status.RUNNING; }
        public void onChat(ServerPlayer p, Progress s, String message) {
            if (message != null && message.toLowerCase().contains(phrase.toLowerCase())) s.count = 1;
        }
    }

    static final class WalkDare extends Dare {
        final int blocks;
        WalkDare(int blocks) { this.blocks = blocks; }
        static long dist(ServerPlayer p) { return (long) stat(p, Stats.WALK_ONE_CM) + stat(p, Stats.SPRINT_ONE_CM); }
        public String text() { return "Run " + blocks + " blocks"; }
        public int seconds() { return 20 + blocks / 3; }
        public void start(ServerPlayer p, Progress s) { s.base = dist(p); }
        public Status tick(ServerPlayer p, Progress s) {
            s.count = (int) ((dist(p) - s.base) / 100);
            return s.count >= blocks ? Status.SUCCESS : Status.RUNNING;
        }
        public String progress(ServerPlayer p, Progress s) { return Math.min(s.count, blocks) + "/" + blocks; }
    }

    static final class StandOnDare extends Dare {
        final int idx;
        StandOnDare(int idx) { this.idx = idx; }
        public String text() { return "Stand on " + STAND_NAMES[idx] + " for 4 seconds"; }
        public int seconds() { return 60; }
        public Status tick(ServerPlayer p, Progress s) {
            boolean ok = p.onGround() && p.level().getBlockState(p.blockPosition().below()).is(STAND_BLOCKS[idx]);
            if (ok) s.ticks++; else s.ticks = 0;
            return s.ticks >= 80 ? Status.SUCCESS : Status.RUNNING;
        }
        public String progress(ServerPlayer p, Progress s) { return (s.ticks / 20) + "/4s"; }
    }

    static final class WaterDare extends Dare {
        public String text() { return "Stand in water for 5 seconds"; }
        public int seconds() { return 60; }
        public Status tick(ServerPlayer p, Progress s) {
            if (p.isInWater()) s.ticks++; else s.ticks = 0;
            return s.ticks >= 100 ? Status.SUCCESS : Status.RUNNING;
        }
        public String progress(ServerPlayer p, Progress s) { return (s.ticks / 20) + "/5s"; }
    }

    static final class BreakDare extends Dare {
        final int n;
        BreakDare(int n) { this.n = n; }
        public String text() { return "Break " + n + " blocks"; }
        public int seconds() { return 45; }
        public int difficulty() { return 2; }
        public Status tick(ServerPlayer p, Progress s) { return s.count >= n ? Status.SUCCESS : Status.RUNNING; }
        public void onBreak(ServerPlayer p, Progress s) { s.count++; }
        public String progress(ServerPlayer p, Progress s) { return Math.min(s.count, n) + "/" + n; }
    }

    static final class ClimbDare extends Dare {
        final int n;
        ClimbDare(int n) { this.n = n; }
        public String text() { return "Get " + n + " blocks higher than you are now"; }
        public int seconds() { return 60; }
        public int difficulty() { return 2; }
        public void start(ServerPlayer p, Progress s) { s.y = p.getY(); }
        public Status tick(ServerPlayer p, Progress s) {
            s.count = (int) (p.getY() - s.y);
            return s.count >= n ? Status.SUCCESS : Status.RUNNING;
        }
        public String progress(ServerPlayer p, Progress s) { return Math.max(0, Math.min(s.count, n)) + "/" + n; }
    }

    static final class DigDare extends Dare {
        final int n;
        DigDare(int n) { this.n = n; }
        public String text() { return "Dig down " + n + " blocks"; }
        public int seconds() { return 75; }
        public int difficulty() { return 2; }
        public void start(ServerPlayer p, Progress s) { s.y = p.getY(); }
        public Status tick(ServerPlayer p, Progress s) {
            s.count = (int) (s.y - p.getY());
            return s.count >= n ? Status.SUCCESS : Status.RUNNING;
        }
        public String progress(ServerPlayer p, Progress s) { return Math.max(0, Math.min(s.count, n)) + "/" + n; }
    }

    static final class NoDamageDare extends Dare {
        final int sec;
        NoDamageDare(int sec) { this.sec = sec; }
        public String text() { return "Take NO damage for " + sec + " seconds"; }
        public int seconds() { return sec + 3; }
        public int difficulty() { return 2; }
        public void start(ServerPlayer p, Progress s) { s.base = stat(p, Stats.DAMAGE_TAKEN); }
        public Status tick(ServerPlayer p, Progress s) {
            if (stat(p, Stats.DAMAGE_TAKEN) > s.base) return Status.FAIL;
            s.ticks++;
            return s.ticks >= sec * 20 ? Status.SUCCESS : Status.RUNNING;
        }
        public String progress(ServerPlayer p, Progress s) { return (s.ticks / 20) + "/" + sec + "s"; }
    }

    static final class CollectDare extends Dare {
        final Item item;
        final int n;
        final String name;
        CollectDare(int idx) {
            this.item = COLLECT[idx];
            this.n = COLLECT_N[idx];
            this.name = nameOf(item);
        }
        public String text() { return "Collect " + n + "x " + name; }
        public int seconds() { return 90; }
        public int difficulty() { return 2; }
        public void start(ServerPlayer p, Progress s) { s.base = p.getInventory().countItem(item); }
        public Status tick(ServerPlayer p, Progress s) {
            s.count = (int) (p.getInventory().countItem(item) - s.base);
            return s.count >= n ? Status.SUCCESS : Status.RUNNING;
        }
        public String progress(ServerPlayer p, Progress s) { return Math.max(0, Math.min(s.count, n)) + "/" + n; }
    }

    static final class CraftDare extends Dare {
        final Item item;
        final int n;
        final String name;
        CraftDare(int idx) {
            this.item = CRAFT[idx];
            this.n = CRAFT_N[idx];
            this.name = nameOf(item);
        }
        public String text() { return "Craft " + n + "x " + name; }
        public int seconds() { return 90; }
        public int difficulty() { return 3; }
        public void start(ServerPlayer p, Progress s) { s.base = crafted(p, item); }
        public Status tick(ServerPlayer p, Progress s) {
            s.count = (int) (crafted(p, item) - s.base);
            return s.count >= n ? Status.SUCCESS : Status.RUNNING;
        }
        public String progress(ServerPlayer p, Progress s) { return Math.max(0, Math.min(s.count, n)) + "/" + n; }
    }

    static final class KillDare extends Dare {
        final int n;
        KillDare(int n) { this.n = n; }
        public String text() { return "Kill " + n + (n == 1 ? " mob" : " mobs") + " (animals count, you monster)"; }
        public int seconds() { return 60 + 30 * n; }
        public int difficulty() { return 3; }
        public void start(ServerPlayer p, Progress s) { s.base = stat(p, Stats.MOB_KILLS); }
        public Status tick(ServerPlayer p, Progress s) {
            s.count = (int) (stat(p, Stats.MOB_KILLS) - s.base);
            return s.count >= n ? Status.SUCCESS : Status.RUNNING;
        }
        public String progress(ServerPlayer p, Progress s) { return Math.min(s.count, n) + "/" + n; }
    }
}
