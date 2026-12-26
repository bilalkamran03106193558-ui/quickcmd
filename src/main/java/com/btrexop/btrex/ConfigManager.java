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

    public static ModConfig config = new ModConfig();

    public static class ModConfig {
        public String centerLabel = "BTREX";
        public boolean holdMode = true;              // true = Hold Ctrl, false = Toggle
        public boolean soundEnabled = true;          // Subtle click sound on hover
        public boolean hideHudWhileOpen = false;     // Hide vanilla HUD while wheel is open
        public boolean rgbBreathingBorder = true;    // Animated RGB / breathing ring
        public boolean hoverTrail = true;            // Smooth glowing hover trail
        public int wheelRadius = 86;
        public float dimOpacity = 0.45f;
        public List<ShortcutEntry> shortcuts = new ArrayList<>();
    }

    public static class ShortcutEntry {
        public String label = "";
        public String command = "";
        public String iconItem = "minecraft:paper";
        public String hotkey = "";
        public List<ShortcutEntry> subCommands = new ArrayList<>();

        public ShortcutEntry() {}

        public ShortcutEntry(String label, String command, String iconItem, String hotkey) {
            this.label = label;
            this.command = command;
            this.iconItem = iconItem;
            this.hotkey = hotkey;
        }

        public boolean isEmpty() {
            return (command == null || command.trim().isEmpty()) && (subCommands == null || subCommands.isEmpty());
        }

        public boolean hasSubCommands() {
            return subCommands != null && !subCommands.isEmpty();
        }
    }

    // Convenience getter for compatibility
    public static List<ShortcutEntry> shortcuts = new ArrayList<>();

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                ModConfig loaded = GSON.fromJson(json, ModConfig.class);
                if (loaded != null) {
                    config = loaded;
                    if (config.shortcuts == null) config.shortcuts = new ArrayList<>();
                    shortcuts = config.shortcuts;
                }
            } catch (Exception e) {
                config = new ModConfig();
                shortcuts = config.shortcuts;
            }
        }
        if (shortcuts.isEmpty()) {
            loadDefaultPvpTemplate();
        }
    }

    public static void loadDefaultPvpTemplate() {
        shortcuts.clear();
        shortcuts.add(new ShortcutEntry("Kit PvP", "/kit pvp", "minecraft:netherite_sword", "1"));
        shortcuts.add(new ShortcutEntry("Heal", "/heal", "minecraft:golden_apple", "2"));
        shortcuts.add(new ShortcutEntry("Spawn", "/spawn", "minecraft:ender_pearl", "3"));
        ShortcutEntry ah = new ShortcutEntry("Auction", "/ah", "minecraft:chest", "4");
        ah.subCommands.add(new ShortcutEntry("Sell 100k", "/ah sell 100k", "minecraft:gold_ingot", ""));
        ah.subCommands.add(new ShortcutEntry("Sell 200k", "/ah sell 200k", "minecraft:diamond", ""));
        ah.subCommands.add(new ShortcutEntry("Sell 500k", "/ah sell 500k", "minecraft:emerald", ""));
        ah.subCommands.add(new ShortcutEntry("Open AH", "/ah", "minecraft:chest", ""));
        shortcuts.add(ah);
        shortcuts.add(new ShortcutEntry("Ender Chest", "/ec", "minecraft:ender_chest", "5"));
        shortcuts.add(new ShortcutEntry("Repair", "/fix", "minecraft:anvil", "6"));
        shortcuts.add(new ShortcutEntry("Shop", "/shop", "minecraft:emerald", "7"));
        shortcuts.add(new ShortcutEntry("Back", "/back", "minecraft:clock", "F"));
        config.shortcuts = shortcuts;
        save();
    }

    public static void save() {
        try {
            config.shortcuts = shortcuts;
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(config));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
