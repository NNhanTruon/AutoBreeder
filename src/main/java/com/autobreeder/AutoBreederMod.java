package com.autobreeder;

import com.autobreeder.command.AutoBreederCommand;
import com.autobreeder.config.AutoBreederConfig;
import com.autobreeder.core.AutoBreederManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AutoBreederMod implements ModInitializer {
    public static final String MOD_ID = "autobreeder";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static AutoBreederConfig config;
    private static AutoBreederManager manager;

    @Override
    public void onInitialize() {
        config = AutoBreederConfig.load();
        manager = new AutoBreederManager(config);

        ServerTickEvents.END_SERVER_TICK.register(server -> manager.tick(server));
        CommandRegistrationCallback.EVENT.register(AutoBreederCommand::register);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> manager.onServerStarted(server));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> manager.onServerStopping(server));

        LOGGER.info("Auto Breeder initialized for Minecraft 26.2");
    }

    public static AutoBreederConfig config() {
        return config;
    }

    public static AutoBreederManager manager() {
        return manager;
    }

    public static void reloadConfig() {
        config = AutoBreederConfig.load();
        manager.applyConfig(config);
    }
}