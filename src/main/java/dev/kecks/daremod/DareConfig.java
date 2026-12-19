package dev.kecks.daremod;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Simple properties config: config/daremod.properties */
public final class DareConfig {
    private DareConfig() {}

    public static boolean enabled = true;
    /** true: everybody gets the SAME dare at the same time (race, first one gets a bonus). */
    public static boolean syncDares = true;
    public static boolean includeCreative = false;
    public static int firstDelaySeconds = 30;
    public static int minIntervalSeconds = 60;
    public static int maxIntervalSeconds = 120;
    public static double timeMultiplier = 1.0;
    /** Maximum number of punishments stacked on one failed dare. */
    public static int maxPenalties = 4;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("daremod.properties");
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) {
            save();
            return;
        }
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(f)) {
            p.load(r);
        } catch (IOException e) {
            DareMod.LOGGER.warn("Could not read config, using defaults", e);
            return;
        }
        enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
        syncDares = Boolean.parseBoolean(p.getProperty("sync_dares", "true"));
        includeCreative = Boolean.parseBoolean(p.getProperty("include_creative", "false"));
        firstDelaySeconds = parseInt(p.getProperty("first_delay_seconds"), 30, 5, 3600);
        minIntervalSeconds = parseInt(p.getProperty("min_interval_seconds"), 60, 10, 3600);
        maxIntervalSeconds = parseInt(p.getProperty("max_interval_seconds"), 120, 10, 3600);
        if (maxIntervalSeconds < minIntervalSeconds) maxIntervalSeconds = minIntervalSeconds;
        maxPenalties = parseInt(p.getProperty("max_penalties", "4"), 4, 1, 8);
        try {
            timeMultiplier = Math.max(0.25, Math.min(5.0, Double.parseDouble(p.getProperty("time_multiplier", "1.0"))));
        } catch (NumberFormatException e) {
            timeMultiplier = 1.0;
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("enabled", Boolean.toString(enabled));
        p.setProperty("sync_dares", Boolean.toString(syncDares));
        p.setProperty("include_creative", Boolean.toString(includeCreative));
        p.setProperty("first_delay_seconds", Integer.toString(firstDelaySeconds));
        p.setProperty("min_interval_seconds", Integer.toString(minIntervalSeconds));
        p.setProperty("max_interval_seconds", Integer.toString(maxIntervalSeconds));
        p.setProperty("max_penalties", Integer.toString(maxPenalties));
        p.setProperty("time_multiplier", Double.toString(timeMultiplier));
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Dare Mod config. sync_dares=true gives all players the same dare at the same time.");
        } catch (IOException e) {
            DareMod.LOGGER.warn("Could not save config", e);
        }
    }

    private static int parseInt(String s, int def, int min, int max) {
        if (s == null) return def;
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(s.trim())));
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
