package dev.kecks.daremod;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

/** Remembers completed, failed and best streak per player: config/daremod_stats.properties */
public final class StatsStore {
    private StatsStore() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("daremod_stats.properties");
    }

    public static void load(Map<UUID, PlayerState> states) {
        Path f = file();
        if (!Files.exists(f)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(f)) {
            p.load(r);
        } catch (IOException e) {
            DareMod.LOGGER.warn("Could not read stats", e);
            return;
        }
        for (String key : p.stringPropertyNames()) {
            if (!key.endsWith(".name")) continue;
            String uuidStr = key.substring(0, key.length() - 5);
            try {
                UUID id = UUID.fromString(uuidStr);
                PlayerState st = new PlayerState(id);
                st.name = p.getProperty(uuidStr + ".name", "?");
                st.completed = Integer.parseInt(p.getProperty(uuidStr + ".completed", "0"));
                st.failed = Integer.parseInt(p.getProperty(uuidStr + ".failed", "0"));
                st.bestStreak = Integer.parseInt(p.getProperty(uuidStr + ".best", "0"));
                states.put(id, st);
            } catch (IllegalArgumentException ignored) {
                // broken line, skip
            }
        }
    }

    public static void save(Map<UUID, PlayerState> states) {
        Properties p = new Properties();
        for (PlayerState st : states.values()) {
            String k = st.id.toString();
            p.setProperty(k + ".name", st.name);
            p.setProperty(k + ".completed", Integer.toString(st.completed));
            p.setProperty(k + ".failed", Integer.toString(st.failed));
            p.setProperty(k + ".best", Integer.toString(st.bestStreak));
        }
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Dare Mod stats");
        } catch (IOException e) {
            DareMod.LOGGER.warn("Could not save stats", e);
        }
    }
}
