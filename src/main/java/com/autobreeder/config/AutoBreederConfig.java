package com.autobreeder.config;

import com.autobreeder.AutoBreederMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class AutoBreederConfig {
    public boolean enabled = true;
    public int scan_radius = 3;
    public int partner_radius = 8;
    public int scan_interval_ticks = 10;
    public int cooldown_ticks = 6000;
    public int container_cache_ticks = 20;
    public int max_pairs_per_cycle = 4;
    public boolean debug = false;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public void validate() {
        scan_radius = Math.max(1, scan_radius);
        partner_radius = Math.max(1, partner_radius);
        scan_interval_ticks = Math.max(1, scan_interval_ticks);
        cooldown_ticks = Math.max(0, cooldown_ticks);
        container_cache_ticks = Math.max(1, container_cache_ticks);
        max_pairs_per_cycle = Math.max(1, max_pairs_per_cycle);
    }

    public static AutoBreederConfig load() {
        Path path = AutoBreederModConfigPath.path();
        try {
            Files.createDirectories(path.getParent());
            if (Files.exists(path)) {
                try (Reader reader = Files.newBufferedReader(path)) {
                    AutoBreederConfig config = GSON.fromJson(reader, AutoBreederConfig.class);
                    if (config != null) {
                        config.validate();
                        config.save();
                        return config;
                    }
                }
            }
        } catch (Exception e) {
            AutoBreederMod.LOGGER.error("Could not read config; using defaults", e);
        }

        AutoBreederConfig config = new AutoBreederConfig();
        config.validate();
        config.save();
        return config;
    }

    public void save() {
        try {
            Path path = AutoBreederModConfigPath.path();
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(this, writer);
            }
        } catch (Exception e) {
            AutoBreederMod.LOGGER.error("Could not save config", e);
        }
    }

    private static final class AutoBreederModConfigPath {
        private static Path path() {
            return net.fabricmc.loader.api.FabricLoader.getInstance()
                    .getConfigDir().resolve("autobreeder.json");
        }
    }
}