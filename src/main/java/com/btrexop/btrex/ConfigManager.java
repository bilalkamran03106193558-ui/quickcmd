package com.btrexop.btrex;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("btrex_macros.json").toFile();

    public static ConfigData config = new ConfigData();
    public static List<ShortcutEntry> shortcuts = new ArrayList<>();

    public static class ConfigData {
        public boolean holdMode = false;
        public boolean soundEnabled = true;
        public boolean hideHudWhileOpen = false;
        public boolean rgbBreathingBorder = false;
        public boolean hoverTrail = false;
        public float dimOpacity = 0.55f;
        public int wheelRadius = 80;
        public String loginPassword = "";
        public String loginHotkey = ".";
        public List<ShortcutEntry> shortcuts = new ArrayList<>();
    }

    public static class ShortcutEntry {
        public String label = "";
        public String command = "";
        public String iconItem = "minecraft:paper";
        public String hotkey = "";
        public String section = "center"; // "center", "left", or "right"
        public List<ShortcutEntry> subCommands = new ArrayList<>();

        public ShortcutEntry() {}

        public ShortcutEntry(String label, String command, String iconItem, String hotkey) {
            this.label = label;
            this.command = command;
            this.iconItem = iconItem;
            this.hotkey = hotkey;
            this.section = "center";
        }

        public ShortcutEntry(String label, String command, String iconItem, String hotkey, String section) {
            this.label = label;
            this.command = command;
            this.iconItem = iconItem;
            this.hotkey = hotkey;
            this.section = (section == null || section.isEmpty()) ? "center" : section;
        }

        public boolean isEmpty() {
            return (label == null || label.trim().isEmpty())
                    && (command == null || command.trim().isEmpty());
        }

        public boolean hasSubCommands() {
            return subCommands != null && !subCommands.isEmpty();
        }
    }

    private static void populateDefaults() {
        shortcuts.clear();

        // Center grid
        shortcuts.add(new ShortcutEntry("Spawn", "/spawn", "minecraft:compass", "", "center"));
        shortcuts.add(new ShortcutEntry("Home", "/home", "minecraft:red_bed", "", "center"));
        shortcuts.add(new ShortcutEntry("AH", "/ah", "minecraft:emerald", "", "center"));
        shortcuts.add(new ShortcutEntry("AH Sell", "/ah sell ", "minecraft:gold_ingot", "", "center"));
        shortcuts.add(new ShortcutEntry("Balance", "/bal", "minecraft:sunflower", "", "center"));
        shortcuts.add(new ShortcutEntry("Sell Hand", "/sell hand", "minecraft:diamond", "", "center"));

        // Left sidebar
        shortcuts.add(new ShortcutEntry("TPA", "/tpa ", "minecraft:ender_pearl", "", "left"));
        shortcuts.add(new ShortcutEntry("Set Home", "/sethome", "minecraft:lodestone", "", "left"));
        shortcuts.add(new ShortcutEntry("Warp", "/warp", "minecraft:end_portal_frame", "", "left"));
        shortcuts.add(new ShortcutEntry("Kit", "/kit", "minecraft:chest", "", "left"));

        // Right sidebar
        shortcuts.add(new ShortcutEntry("Msg", "/msg ", "minecraft:paper", "", "right"));
        shortcuts.add(new ShortcutEntry("Reply", "/r ", "minecraft:writable_book", "", "right"));
        shortcuts.add(new ShortcutEntry("Rules", "/rules", "minecraft:book", "", "right"));
        shortcuts.add(new ShortcutEntry("RTP", "/rtp", "minecraft:chorus_fruit", "", "right"));
    }

    public static void load() {
        if (!CONFIG_FILE.exists()) {
            config = new ConfigData();
            shortcuts = new ArrayList<>();
            populateDefaults();
            save();
            return;
        }
        try (FileReader reader = new FileReader(CONFIG_FILE)) {
            ConfigData loaded = GSON.fromJson(reader, ConfigData.class);
            if (loaded != null) {
                config = loaded;
                if (config.shortcuts != null) {
                    shortcuts = config.shortcuts;
                } else {
                    shortcuts = new ArrayList<>();
                    config.shortcuts = shortcuts;
                }
                if (config.loginPassword == null) config.loginPassword = "";
                if (config.loginHotkey == null) config.loginHotkey = ".";
                for (ShortcutEntry e : shortcuts) {
                    if (e.section == null || e.section.isEmpty()) e.section = "center";
                    if (e.subCommands == null) e.subCommands = new ArrayList<>();
                }
            }
        } catch (Exception e) {
            config = new ConfigData();
            shortcuts = new ArrayList<>();
            populateDefaults();
        }
    }

    public static void save() {
        try {
            File parent = CONFIG_FILE.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            config.shortcuts = shortcuts;
            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                GSON.toJson(config, writer);
            }
        } catch (Exception ignored) {
        }
    }
}
