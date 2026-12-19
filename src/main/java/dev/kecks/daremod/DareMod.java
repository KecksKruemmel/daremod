package dev.kecks.daremod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DareMod implements ModInitializer {
    public static final String MOD_ID = "daremod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        DareConfig.load();
        DareManager.init();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> DareCommand.register(dispatcher));
        LOGGER.info("Dare Mod loaded. Fail a dare and the game will humiliate you.");
    }
}
