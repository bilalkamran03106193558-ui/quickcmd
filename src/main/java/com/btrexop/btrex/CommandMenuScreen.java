package com.btrexop.btrex;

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
    private static final int SLOT_SIZE = 44;
    private static final int GAP = 10;
    private double scrollOffset = 0;

    public CommandMenuScreen() {
        super(Text.literal("BTrex Commands"));
    }

    @Override
    protected void init() {
        int bottomY = this.height - 34;
        int centerX = this.width / 2;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Add Cmd"), b -> {
            if (this.client != null) {
                ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("New", "", "minecraft:emerald", ""));
                this.client.setScreen(new CommandSettingsScreen(this, ConfigManager.shortcuts.size() - 1));
            }
        }).dimensions(centerX - 135, bottomY, 85, 22).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Settings"), b -> {
            if (this.client != null) {
                this.client.setScreen(new CommandSettingsScreen(this, 0));
            }
        }).dimensions(centerX - 42, bottomY, 84, 22).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Templates"), b -> {
            if (this.client != null) {
                ConfigManager.applyTemplate("SMP");
            }
        }).dimensions(centerX + 50, bottomY, 85, 22).build());
    }

    private List<ConfigManager.ShortcutEntry> getActiveCommands() {
        List<ConfigManager.ShortcutEntry> list = new ArrayList<>();
        for (ConfigManager.ShortcutEntry e : ConfigManager.shortcuts) {
            if (!e.isEmpty()) list.add(e);
        }
        return list;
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
        List<ConfigManager.ShortcutEntry> active = getActiveCommands();
        int rows = (int) Math.ceil(active.size() / (double) COLS);
        int contentH = rows * (SLOT_SIZE + GAP);
        int viewH = this.height - 105;
        int maxScroll = Math.max(0, contentH - viewH);
        scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - verticalAmount * 28));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;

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
        context.fill(0, 0, this.width, this.height, 0xCC0A0E18);
        context.fill(0, 0, this.width, 40, 0xEE0D1526);
        context.fill(0, 39, this.width, 41, 0xFF00B4FF);
        context.drawCenteredTextWithShadow(this.textRenderer, "§b§lBTREX §fCOMMANDS", this.width / 2, 15, 0xFFFFFF);

        List<ConfigManager.ShortcutEntry> active = getActiveCommands();
        int totalW = COLS * SLOT_SIZE + (COLS - 1) * GAP;
        int startX = (this.width - totalW) / 2;
        int startY = 52;

        ConfigManager.ShortcutEntry hovered = null;

        context.enableScissor(0, startY - 2, this.width, this.height - 44);
        for (int i = 0; i < active.size(); i++) {
            ConfigManager.ShortcutEntry entry = active.get(i);
            int col = i % COLS;
            int row = i / COLS;
            int x = startX + col * (SLOT_SIZE + GAP);
            int y = (int) (startY + row * (SLOT_SIZE + GAP) - scrollOffset);

            boolean isHover = mouseX >= x && mouseX <= x + SLOT_SIZE && mouseY >= y && mouseY <= y + SLOT_SIZE && mouseY >= startY && mouseY <= this.height - 45;
            if (isHover) hovered = entry;

            int bg = isHover ? 0xEE183052 : 0xCC11192B;
            int border = isHover ? 0xFF00D4FF : 0xFF28486B;

            context.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, bg);
            context.fill(x, y, x + SLOT_SIZE, y + 1, border);
            context.fill(x, y + SLOT_SIZE - 1, x + SLOT_SIZE, y + SLOT_SIZE, border);
            context.fill(x, y, x + 1, y + SLOT_SIZE, border);
            context.fill(x + SLOT_SIZE - 1, y, x + SLOT_SIZE, y + SLOT_SIZE, border);

            context.drawItem(getIconStack(entry.iconItem), x + 14, y + 14);

            if (entry.hotkey != null && !entry.hotkey.isEmpty()) {
                context.drawTextWithShadow(this.textRenderer, "§e" + entry.hotkey.toUpperCase(), x + 4, y + 3, 0xFFFFFF);
            }
        }
        context.disableScissor();

        context.fill(0, this.height - 44, this.width, this.height, 0xEE0D1526);
        context.fill(0, this.height - 44, this.width, this.height - 42, 0xFF00B4FF);

        super.render(context, mouseX, mouseY, delta);

        if (hovered != null) {
            List<Text> tooltip = new ArrayList<>();
            String name = (hovered.label != null && !hovered.label.isEmpty()) ? hovered.label : hovered.command;
            tooltip.add(Text.literal("§b§l" + name));
            tooltip.add(Text.literal("§7Command: §f" + hovered.command));
            if (hovered.hotkey != null && !hovered.hotkey.isEmpty()) {
                tooltip.add(Text.literal("§7Direct Key: §e[" + hovered.hotkey.toUpperCase() + "] §8(run)"));
                tooltip.add(Text.literal("§7Edit Key: §a[Shift+" + hovered.hotkey.toUpperCase() + "] §8(open chat)"));
            }
            tooltip.add(Text.literal("§8(Click to run now)"));
            context.drawTooltip(this.textRenderer, tooltip, mouseX, mouseY);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
