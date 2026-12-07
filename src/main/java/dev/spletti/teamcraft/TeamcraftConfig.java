package dev.spletti.teamcraft;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

public class TeamcraftConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("teamcraft.json");
    private static TeamcraftConfig INSTANCE = null;

    public boolean deleteEmptyTeams = true;

    public static TeamcraftConfig get() {
       if (INSTANCE == null) {
            INSTANCE = loadConfig();
        }
       return INSTANCE;
    }

    private static TeamcraftConfig loadConfig() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                    return GSON.fromJson(reader, TeamcraftConfig.class);
                }
            } else {
                TeamcraftConfig config = new TeamcraftConfig();
                saveConfig(config);
                return config;
            }
        } catch (Exception e) {
            System.err.println("Error loading config file: " + e.getMessage());
            return new TeamcraftConfig();
        }
    }

    private static void saveConfig(TeamcraftConfig config) {
        try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
            GSON.toJson(config, writer);
        } catch (IOException e) {
            System.err.println("Errot Saving config file: " + e.getMessage());
        }
    }

    public void save() {
        saveConfig(this);
    }
}