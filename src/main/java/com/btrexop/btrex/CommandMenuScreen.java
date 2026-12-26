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
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public class CommandMenuScreen extends Screen {
    private static final int COLS = 5;
    private static final int SLOT_SIZE = 34;
    private static final int GAP = 8;
    private double scrollOffset = 0;

    public CommandMenuScreen() {
        super(Text.literal("BTREX COMMANDS"));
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

    @Override
    protected void init() {
        int bottomY = this.height - 32;
        int centerX = this.width / 2;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Add Cmd"), b -> {
            ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("New", "/spawn", "minecraft:emerald", ""));
            ConfigManager.save();
            if (this.client != null) {
                this.client.setScreen(new CommandSettingsScreen(this, ConfigManager.shortcuts.size() - 1));
            }
        }).dimensions(centerX - 104, bottomY, 96, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Settings"), b -> {
            if (this.client != null) {
                this.client.setScreen(new CommandSettingsScreen(this, 0));
            }
        }).dimensions(centerX + 8, bottomY, 96, 20).build());
    }

    private ItemStack getIconStack(String itemId) {
        if (itemId == null || itemId.isEmpty()) return new ItemStack(Items.PAPER);
        Identifier id = Identifier.tryParse(itemId.trim());
        if (id == null) return new ItemStack(Items.PAPER);
        Item item = Registries.ITEM.get(id);
        return item == Items.AIR ? new ItemStack(Items.PAPER) : new ItemStack(item);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scrollOffset = Math.max(0, scrollOffset - verticalAmount * 20);
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;

        double mouseX = click.x();
        double mouseY = click.y();

        List<ConfigManager.ShortcutEntry> active = getActiveCommands();
        int totalW = COLS * SLOT_SIZE + (COLS - 1) * GAP;
        int startX = (this.width - totalW) / 2;
        int startY = 52;

        if (mouseY >= startY && mouseY <= this.height - 45) {
            for (int i = 0; i < active.size(); i++) {
                int col = i % COLS;
                int row = i / COLS;
                int x = startX + col * (SLOT_SIZE + GAP);
                int y = (int) (startY + row * (SLOT_SIZE + GAP) - scrollOffset);

                if (mouseX >= x && mouseX <= x + SLOT_SIZE && mouseY >= y && mouseY <= y + SLOT_SIZE) {
                    BTrexClient.executeCommand(active.get(i).command);
                    this.close();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 22, 0x00D2FF);

        List<ConfigManager.ShortcutEntry> active = getActiveCommands();
        int totalW = COLS * SLOT_SIZE + (COLS - 1) * GAP;
        int startX = (this.width - totalW) / 2;
        int startY = 52;

        ConfigManager.ShortcutEntry hovered = null;

        for (int i = 0; i < active.size(); i++) {
            ConfigManager.ShortcutEntry entry = active.get(i);
            int col = i % COLS;
            int row = i / COLS;
            int x = startX + col * (SLOT_SIZE + GAP);
            int y = (int) (startY + row * (SLOT_SIZE + GAP) - scrollOffset);

            if (y + SLOT_SIZE < startY || y > this.height - 45) continue;

            boolean isHovered = mouseX >= x && mouseX <= x + SLOT_SIZE && mouseY >= y && mouseY <= y + SLOT_SIZE;
            int bgColor = isHovered ? 0xCC103A5C : 0xAA0A101D;
            int borderColor = isHovered ? 0xFF00D2FF : 0xFF1E3A5F;

            context.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, bgColor);
            context.fill(x, y, x + SLOT_SIZE, y + 1, borderColor);
            context.fill(x, y + SLOT_SIZE - 1, x + SLOT_SIZE, y + SLOT_SIZE, borderColor);
            context.fill(x, y, x + 1, y + SLOT_SIZE, borderColor);
            context.fill(x + SLOT_SIZE - 1, y, x + SLOT_SIZE, y + SLOT_SIZE, borderColor);
            context.drawItem(getIconStack(entry.iconItem), x + 9, y + 9);

            if (entry.hotkey != null && !entry.hotkey.trim().isEmpty()) {
                context.drawTextWithShadow(this.textRenderer, entry.hotkey.trim().toUpperCase(), x + 3, y + 3, 0xFFFF55);
            }

            if (isHovered) {
                hovered = entry;
            }
        }

        if (hovered != null) {
            List<Text> tooltip = new ArrayList<>();
            tooltip.add(Text.literal("§b" + (hovered.label == null || hovered.label.isEmpty() ? "Command" : hovered.label)));
            tooltip.add(Text.literal("§7" + hovered.command));
            if (hovered.hotkey != null && !hovered.hotkey.trim().isEmpty()) {
                String k = hovered.hotkey.trim().toUpperCase();
                tooltip.add(Text.literal("§a[" + k + "] Run  §e[Shift+" + k + "] Edit"));
            }
            context.drawTooltip(this.textRenderer, tooltip, mouseX, mouseY);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
