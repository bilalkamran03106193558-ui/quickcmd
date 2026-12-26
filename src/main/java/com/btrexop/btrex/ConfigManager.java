package com.btrexop.btrex;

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
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("btrex.json");

    public static List<ShortcutEntry> shortcuts = new ArrayList<>();

    public static class ShortcutEntry {
        public String label = "";
        public String command = "";
        public String iconItem = "minecraft:diamond";
        public String hotkey = ""; // e.g. "R", "G", "H", "1", "2", "F1", etc.

        public ShortcutEntry() {}

        public ShortcutEntry(String label, String command, String iconItem, String hotkey) {
            this.label = label;
            this.command = command;
            this.iconItem = iconItem;
            this.hotkey = hotkey;
        }

        public boolean isEmpty() {
            return command == null || command.trim().isEmpty();
        }
    }

    public static void load() {
        shortcuts.clear();
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                ShortcutEntry[] loaded = GSON.fromJson(json, ShortcutEntry[].class);
                if (loaded != null) {
                    for (ShortcutEntry entry : loaded) {
                        if (entry != null && !entry.isEmpty()) {
                            shortcuts.add(entry);
                        }
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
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

    public static void applyTemplate(String name) {
        if ("SMP".equals(name)) {
            shortcuts.add(new ShortcutEntry("Sell", "/sell", "minecraft:gold_ingot", "G"));
            shortcuts.add(new ShortcutEntry("Shop", "/shop", "minecraft:emerald", "H"));
            shortcuts.add(new ShortcutEntry("Auction", "/ah", "minecraft:chest", "J"));
            shortcuts.add(new ShortcutEntry("Home", "/home", "minecraft:compass", "K"));
            shortcuts.add(new ShortcutEntry("Spawn", "/spawn", "minecraft:ender_pearl", "L"));
            shortcuts.add(new ShortcutEntry("Balance", "/bal", "minecraft:paper", ""));
        } else if ("OneBlock".equals(name)) {
            shortcuts.add(new ShortcutEntry("Island", "/is go", "minecraft:grass_block", "I"));
            shortcuts.add(new ShortcutEntry("Shop", "/shop", "minecraft:emerald", "H"));
            shortcuts.add(new ShortcutEntry("Sell All", "/sell all", "minecraft:gold_block", "G"));
            shortcuts.add(new ShortcutEntry("Fly", "/fly", "minecraft:elytra", "V"));
        } else if ("PvP".equals(name)) {
            shortcuts.add(new ShortcutEntry("Spawn", "/spawn", "minecraft:nether_star", "R"));
            shortcuts.add(new ShortcutEntry("EnderChest", "/ec", "minecraft:ender_chest", "C"));
            shortcuts.add(new ShortcutEntry("Kit", "/kit", "minecraft:diamond_sword", "X"));
            shortcuts.add(new ShortcutEntry("Craft", "/craft", "minecraft:crafting_table", "Z"));
        }
        save();
    }
}
