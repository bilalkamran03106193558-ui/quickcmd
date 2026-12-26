package com.btrexop.btrex;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CommandMenuScreen extends Screen {
    private static final int PER_PAGE = 10;
    private static final int DEADZONE_RADIUS = 36;

    private final boolean openedByHold;
    private int page = 0;
    private int hoveredIndex = -1;
    private int lastHoveredIndex = -1;
    private long openTime = System.currentTimeMillis();
    private boolean savedHudHidden = false;

    private ConfigManager.ShortcutEntry activeParent = null;
    private final Map<Integer, Float> hoverTrail = new HashMap<>();

    public CommandMenuScreen() {
        this(false);
    }

    public CommandMenuScreen(boolean openedByHold) {
        super(Text.literal("BT Command Macro"));
        this.openedByHold = openedByHold;
    }

    @Override
    protected void init() {
        openTime = System.currentTimeMillis();

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && ConfigManager.config.hideHudWhileOpen) {
            savedHudHidden = mc.options.hudHidden;
            mc.options.hudHidden = true;
        }

        int by = this.height - 26;
        int cx = this.width / 2;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Settings").formatted(Formatting.AQUA), b -> {
            if (this.client != null) this.client.setScreen(new CommandSettingsScreen(this, 0));
        }).dimensions(cx - 104, by, 64, 18).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal(ConfigManager.config.hideHudWhileOpen ? "HUD: OFF" : "HUD: ON")
                        .formatted(ConfigManager.config.hideHudWhileOpen ? Formatting.RED : Formatting.GREEN),
                b -> {
                    ConfigManager.config.hideHudWhileOpen = !ConfigManager.config.hideHudWhileOpen;
                    ConfigManager.save();
                    if (this.client != null) this.client.options.hudHidden = ConfigManager.config.hideHudWhileOpen;
                    b.setMessage(Text.literal(ConfigManager.config.hideHudWhileOpen ? "HUD: OFF" : "HUD: ON")
                            .formatted(ConfigManager.config.hideHudWhileOpen ? Formatting.RED : Formatting.GREEN));
                }).dimensions(cx - 32, by, 64, 18).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal(ConfigManager.config.soundEnabled ? "SFX: ON" : "SFX: OFF")
                        .formatted(ConfigManager.config.soundEnabled ? Formatting.YELLOW : Formatting.GRAY),
                b -> {
                    ConfigManager.config.soundEnabled = !ConfigManager.config.soundEnabled;
                    ConfigManager.save();
                    b.setMessage(Text.literal(ConfigManager.config.soundEnabled ? "SFX: ON" : "SFX: OFF")
                            .formatted(ConfigManager.config.soundEnabled ? Formatting.YELLOW : Formatting.GRAY));
                }).dimensions(cx + 40, by, 64, 18).build());
    }

    @Override
    public void removed() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && ConfigManager.config.hideHudWhileOpen) {
            mc.options.hudHidden = savedHudHidden;
        }
        super.removed();
    }

    @Override
    public void tick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.player !=
