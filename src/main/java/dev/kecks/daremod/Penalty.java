package dev.kecks.daremod;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import java.util.function.Consumer;
import java.util.function.Predicate;

/** A funny punishment. minStreak = how many fails in a row are needed before it can show up. */
public record Penalty(String id, String name, String desc, int minStreak, Predicate<ServerPlayer> can, Consumer<Ctx> run) {

    public record Ctx(MinecraftServer server, ServerPlayer p, PlayerState st) {
        public ServerLevel level() {
            return p.level();
        }

        public RandomSource rnd() {
            return p.getRandom();
        }
    }
}
