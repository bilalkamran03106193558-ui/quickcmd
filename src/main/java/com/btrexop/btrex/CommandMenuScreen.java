package com.btrexop.btrex;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public class CommandMenuScreen extends Screen {
    private static final int COLS = 5;
    private static final int VISIBLE_ROWS = 3;
    private static final int SLOT_W = 68;
    private static final int SLOT_H = 56;
    private static final int GAP = 6;
    private static final int PANEL_PAD = 14;

    private double scrollOffset = 0;

    public CommandMenuScreen() {
        super(Text.literal("BT COMMAND MACRO"));
    }

    private List<ConfigManager.ShortcutEntry> getActiveCommands() {
        List<ConfigManager.ShortcutEntry> list = new ArrayList<>();
        for (ConfigManager.ShortcutEntry entry : ConfigManager.shortcuts) {
            if (!entry.isEmpty()) {
                list.add(entry);
            }
        }
        return list;
    }

    private int getGridWidth() {
        return COLS * SLOT_W + (COLS - 1) * GAP;
    }

    private int getGridHeight() {
        return VISIBLE_ROWS * SLOT_H + (VISIBLE_ROWS - 1) * GAP;
    }

    private int getPanelWidth() {
        return getGridWidth() + PANEL_PAD * 2 + 12;
    }

    private int getPanelHeight() {
        return getGridHeight() + 108;
    }

    @Override
    protected void init() {
        int panelW = getPanelWidth();
        int panelH = getPanelHeight();
        int panelX = (this.width - panelW) / 2;
        int panelY = (this.height - panelH) / 2 + 10;

        int btnY = panelY + panelH - 30;
        int btnGap = 6;
        int btnW = (panelW - PANEL_PAD * 2 - btnGap * 3) / 4;
        int startX = panelX + PANEL_PAD;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Add Cmd").formatted(Formatting.GREEN), b -> {
            ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("New", "/spawn", "minecraft:emerald", ""));
            ConfigManager.save();
            if (this.client != null) {
                this.client.setScreen(new CommandSettingsScreen(this, ConfigManager.shortcuts.size() - 1));
            }
        }).dimensions(startX, btnY, btnW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Templates").formatted(Formatting.GOLD), b -> {
            applyPvpTemplate();
        }).dimensions(startX + (btnW + btnGap), btnY, btnW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Settings").formatted(Formatting.AQUA), b -> {
            if (this.client != null) {
                this.client.setScreen(new CommandSettingsScreen(this, 0));
            }
        }).dimensions(startX + (btnW + btnGap) * 2, btnY, btnW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("BTREX").formatted(Formatting.BLUE), b -> {
            this.close();
        }).dimensions(startX + (btnW + btnGap) * 3, btnY, btnW, 20).build());
    }

    private void applyPvpTemplate() {
        ConfigManager.shortcuts.clear();
        ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Kit PvP", "/kit pvp", "minecraft:netherite_sword", "1"));
        ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Heal", "/heal", "minecraft:golden_apple", "2"));
        ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Spawn", "/spawn", "minecraft:ender_pearl", "3"));
        ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Ender Chest", "/ec", "minecraft:ender_chest", "4"));
        ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Duel", "/duel", "minecraft:iron_sword", "5"));
        ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Repair", "/fix", "minecraft:diamond_chestplate", "6"));
        ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Shop", "/shop", "minecraft:splash_potion", "7"));
        ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Combat Info", "/combat", "minecraft:redstone", "8"));
        ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Team", "/team", "minecraft:shield", "9"));
        ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Track", "/track", "minecraft:compass", "R"));
        ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Back", "/back", "minecraft:clock", "F"));
        ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Lifesteal", "/hearts", "minecraft:totem_of_undying", "X"));
        ConfigManager.save();
        scrollOffset = 0;
    }

    private ItemStack getIconStack(String itemId) {
        if (itemId == null || itemId.isEmpty()) return new ItemStack(Items.PAPER);
        Identifier id = Identifier.tryParse(itemId.trim());
        if (id == null) return new ItemStack(Items.PAPER);
        Item item = Registries.ITEM.get(id);
        return item == Items.AIR ? new ItemStack(Items.PAPER) : new ItemStack(item);
    }

    private double getMaxScroll(int itemCount) {
        int rows = (int) Math.ceil(itemCount / (double) COLS);
        int contentH = rows * SLOT_H + Math.max(0, rows - 1) * GAP;
        return Math.max(0, contentH - getGridHeight());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int count = getActiveCommands().size();
        scrollOffset = Math.max(0, Math.min(getMaxScroll(count), scrollOffset - verticalAmount * 24));
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;

        double mouseX = click.x();
        double mouseY = click.y();

        List<ConfigManager.ShortcutEntry> active = getActiveCommands();
        int panelW = getPanelWidth();
        int panelH = getPanelHeight();
        int panelX = (this.width - panelW) / 2;
        int panelY = (this.height - panelH) / 2 + 10;

        int gridX = panelX + PANEL_PAD;
        int gridY = panelY + 56;
        int gridH = getGridHeight();

        if (mouseY >= gridY && mouseY <= gridY + gridH) {
            for (int i = 0; i < active.size(); i++) {
                int col = i % COLS;
                int row = i / COLS;
                int x = gridX + col * (SLOT_W + GAP);
                int y = (int) (gridY + row * (SLOT_H + GAP) - scrollOffset);

                if (mouseX >= x && mouseX <= x + SLOT_W && mouseY >= y && mouseY <= y + SLOT_H) {
                    BTrexClient.executeCommand(active.get(i).command);
                    this.close();
                    return true;
                }
            }
        }
        return false;
    }

    private void drawBoxBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Blurred/dimmed backdrop
        context.fill(0, 0, this.width, this.height, 0x88050810);

        int panelW = getPanelWidth();
        int panelH = getPanelHeight();
        int panelX = (this.width - panelW) / 2;
        int panelY = (this.height - panelH) / 2 + 10;

        // Main dark translucent container
        context.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xE60B0F1A);
        drawBoxBorder(context, panelX, panelY, panelW, panelH, 0xFF1F2B44);

        // Glowing crimson & cyan corner brackets (matching your screenshot)
        int cRed = 0xFFFF3B4E;
        int cCyan = 0xFF00E5FF;
        // Top-left red
        context.fill(panelX - 1, panelY - 1, panelX + 26, panelY + 2, cRed);
        context.fill(panelX - 1, panelY - 1, panelX + 2, panelY + 26, cRed);
        // Top-right cyan
        context.fill(panelX + panelW - 25, panelY - 1, panelX + panelW + 1, panelY + 2, cCyan);
        context.fill(panelX + panelW - 2, panelY - 1, panelX + panelW + 1, panelY + 26, cCyan);
        // Bottom-left red
        context.fill(panelX - 1, panelY + panelH - 2, panelX + 26, panelY + panelH + 1, cRed);
        context.fill(panelX - 1, panelY + panelH - 25, panelX + 2, panelY + panelH + 1, cRed);
        // Bottom-right cyan
        context.fill(panelX + panelW - 25, panelY + panelH - 2, panelX + panelW + 1, panelY + panelH + 1, cCyan);
        context.fill(panelX + panelW - 2, panelY + panelH - 25, panelX + panelW + 1, panelY + panelH + 1, cCyan);

        // Header banner
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("BT COMMAND MACRO").formatted(Formatting.AQUA, Formatting.BOLD),
                this.width / 2, panelY + 14, 0x00E5FF);
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("BTrex v2.2  •  Press M or use Hotkeys").formatted(Formatting.GRAY),
                this.width / 2, panelY + 28, 0x99AAB5);

        // Subtle divider line under header
        context.fill(panelX + PANEL_PAD, panelY + 44, panelX + panelW - PANEL_PAD, panelY + 45, 0xFF1E3A5F);

        List<ConfigManager.ShortcutEntry> active = getActiveCommands();
        int gridX = panelX + PANEL_PAD;
        int gridY = panelY + 56;
        int gridW = getGridWidth();
        int gridH = getGridHeight();

        // Clip grid area so scrolled slots stay inside the box
        context.enableScissor(gridX - 2, gridY - 2, gridX + gridW + 2, gridY + gridH + 2);

        ConfigManager.ShortcutEntry hovered = null;

        for (int i = 0; i < active.size(); i++) {
            ConfigManager.ShortcutEntry entry = active.get(i);
            int col = i % COLS;
            int row = i / COLS;
            int x = gridX + col * (SLOT_W + GAP);
            int y = (int) (gridY + row * (SLOT_H + GAP) - scrollOffset);

            boolean isHovered = mouseX >= x && mouseX <= x + SLOT_W && mouseY >= y && mouseY <= y + SLOT_H
                    && mouseY >= gridY && mouseY <= gridY + gridH;

            int bg = isHovered ? 0xEE182B49 : 0xCC121928;
            int border = isHovered ? 0xFFFFFFFF : 0xFF2B3E5E;

            context.fill(x, y, x + SLOT_W, y + SLOT_H, bg);
            drawBoxBorder(context, x, y, SLOT_W, SLOT_H, border);

            // Item icon centered near top
            context.drawItem(getIconStack(entry.iconItem), x + (SLOT_W - 16) / 2, y + 12);

            // Small yellow hotkey badge in top-left corner
            if (entry.hotkey != null && !entry.hotkey.trim().isEmpty()) {
                String k = entry.hotkey.trim().toUpperCase();
                context.fill(x + 3, y + 3, x + 5 + this.textRenderer.getWidth(k) + 2, y + 13, 0xAA000000);
                drawBoxBorder(context, x + 3, y + 3, this.textRenderer.getWidth(k) + 4, 10, 0xFFFFD54F);
                context.drawTextWithShadow(this.textRenderer, k, x + 5, y + 4, 0xFFFFD54F);
            }

            // Label & command below icon
            String label = (entry.label == null || entry.label.isEmpty()) ? "Cmd" : entry.label;
            context.drawCenteredTextWithShadow(this.textRenderer, label, x + SLOT_W / 2, y + 32, 0xFFFFFF);
            String cmd = entry.command.startsWith("/") ? entry.command : "/" + entry.command;
            if (cmd.length() > 11) cmd = cmd.substring(0, 10) + "..";
            context.drawCenteredTextWithShadow(this.textRenderer, "(" + cmd + ")", x + SLOT_W / 2, y + 43, 0x99AAB5);

            if (isHovered) {
                hovered = entry;
            }
        }

        context.disableScissor();

        // Vertical scrollbar on the right of the grid
        int sbX = gridX + gridW + 6;
        context.fill(sbX, gridY, sbX + 4, gridY + gridH, 0xFF1A2233);
        double maxScroll = getMaxScroll(active.size());
        if (maxScroll > 0) {
            int thumbH = Math.max(20, (int) (gridH * (gridH / (gridH + maxScroll))));
            int thumbY = gridY + (int) ((gridH - thumbH) * (scrollOffset / maxScroll));
            context.fill(sbX, thumbY, sbX + 4, thumbY + thumbH, 0xFF00E5FF);
        }

        // Render bottom buttons
        super.render(context, mouseX, mouseY, delta);

        // Clean Minecraft hover tooltip (uses proper Formatting so no § codes show)
        if (hovered != null) {
            List<Text> tooltip = new ArrayList<>();
            String name = (hovered.label == null || hovered.label.isEmpty()) ? "Command" : hovered.label;
            String cmd = hovered.command.startsWith("/") ? hovered.command : "/" + hovered.command;
            tooltip.add(Text.literal(name).formatted(Formatting.AQUA, Formatting.BOLD));
            tooltip.add(Text.literal("Command: ").formatted(Formatting.GRAY).append(Text.literal(cmd).formatted(Formatting.WHITE)));
            if (hovered.hotkey != null && !hovered.hotkey.trim().isEmpty()) {
                String k = hovered.hotkey.trim().toUpperCase();
                tooltip.add(Text.literal("Shortcut Key: ").formatted(Formatting.GRAY).append(Text.literal("[" + k + "]").formatted(Formatting.YELLOW)));
                tooltip.add(Text.literal("Shift + " + k + " to edit in chat").formatted(Formatting.GREEN));
            }
            tooltip.add(Text.literal("(Click to run command)").formatted(Formatting.DARK_GRAY));
            context.drawTooltip(this.textRenderer, tooltip, mouseX, mouseY);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
