package com.btrexop.quickcmd;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("quickcmd.json");
    public static final int SLOT_COUNT = 9;

    public static List<ShortcutEntry> shortcuts = new ArrayList<>();

    public static class ShortcutEntry {
        public String label = "";
        public String command = "";
        public String iconItem = "minecraft:paper";

        public ShortcutEntry() {}

        public ShortcutEntry(String label, String command, String iconItem) {
            this.label = label;
            this.command = command;
            this.iconItem = iconItem;
        }

        public boolean isEmpty() {
            return command == null || command.trim().isEmpty();
        }
    }

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                ShortcutEntry[] loaded = GSON.fromJson(json, ShortcutEntry[].class);
                shortcuts.clear();
                if (loaded != null) {
                    for (ShortcutEntry entry : loaded) {
                        shortcuts.add(entry != null ? entry : new ShortcutEntry());
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        while (shortcuts.size() < SLOT_COUNT) {
            shortcuts.add(new ShortcutEntry());
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(shortcuts));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
