package com.example.minipal;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public double size = 0.45;
    public double followDistance = 1.5;
    public double followSpeed = 1.0;
    public double teleportDistance = 16;
    public boolean autoTaunts = true;
    public int tauntMinSeconds = 30;
    public int tauntMaxSeconds = 60;
    public boolean showSpeech = true;
    public String sword = "minecraft:diamond_sword";
    public String armor = "diamond"; // leather, chainmail, iron, golden, diamond, netherite
    public Map<String, String> lines = new LinkedHashMap<>();

    public static Config current = new Config();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("minipal/config.json");

    public static String load() {
        try {
            if (Files.exists(FILE)) {
                Config read = GSON.fromJson(Files.readString(FILE), Config.class);
                if (read != null) current = read;
            }
            current.fix();
            save(); // creates the file and adds any missing settings
            return "Config loaded";
        } catch (IOException | RuntimeException e) {
            return "Couldn't read config.json: " + e.getMessage();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(current));
        } catch (IOException e) {
            System.err.println("Mini Pal couldn't save its config: " + e.getMessage());
        }
    }

    private void fix() {
        size = Math.clamp(size, 0.1, 2.0);
        followDistance = Math.clamp(followDistance, 0.5, 8.0);
        followSpeed = Math.clamp(followSpeed, 0.25, 4.0);
        teleportDistance = Math.clamp(teleportDistance, followDistance + 4, 64.0);
        tauntMinSeconds = Math.clamp(tauntMinSeconds, 5, 3600);
        tauntMaxSeconds = Math.clamp(tauntMaxSeconds, tauntMinSeconds, 3600);
        if (lines == null) lines = new LinkedHashMap<>();
        for (MiniPal.Taunt t : MiniPal.Taunt.values()) lines.putIfAbsent(t.name().toLowerCase(java.util.Locale.ROOT), t.line);
    }
}
