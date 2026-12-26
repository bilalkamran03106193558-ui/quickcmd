package com.btrexop.btrex;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public class CommandSettingsScreen extends Screen {
    private static final int PANEL_W = 360;
    private static final int PANEL_H = 224;
    private static final int PICK_COLS = 6;
    private static final int PICK_SLOT = 22;
    private static final int PICK_GAP = 2;
    private static final int PICK_H = 144;

    private final Screen parent;
    private int selectedIndex;
    private double itemScroll = 0;

    private TextFieldWidget labelField;
    private TextFieldWidget commandField;
    private TextFieldWidget hotkeyField;
    private TextFieldWidget searchField;

    private List<Item> filteredItems = new ArrayList<>();
    private String lastFilterQuery = null;

    public CommandSettingsScreen(Screen parent, int selectedIndex) {
        super(Text.literal("Command Macro Settings"));
        this.parent = parent;
        this.selectedIndex = selectedIndex;
    }

    @Override
    protected void init() {
        if (ConfigManager.shortcuts.isEmpty()) {
            ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Sell", "/sell all", "minecraft:diamond_sword", "1"));
            ConfigManager.save();
        }
        if (selectedIndex < 0 || selectedIndex >= ConfigManager.shortcuts.size()) {
            selectedIndex = 0;
        }

        int px = (this.width - PANEL_W) / 2;
        int py = (this.height - PANEL_H) / 2;
        int leftX = px + 14;
        int leftW = 166;
        int rightX = px + 196;
        int rightW = PICK_COLS * PICK_SLOT + (PICK_COLS - 1) * PICK_GAP;

        // Slot switcher (< Slot 1/5 [icon] >)
        this.addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
            saveCurrent();
            selectedIndex = (selectedIndex - 1 + ConfigManager.shortcuts.size()) % ConfigManager.shortcuts.size();
            loadCurrent();
        }).dimensions(leftX, py + 28, 22, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
            saveCurrent();
            selectedIndex = (selectedIndex + 1) % ConfigManager.shortcuts.size();
            loadCurrent();
        }).dimensions(leftX + leftW - 22, py + 28, 22, 20).build());

        // Text fields
        labelField = new TextFieldWidget(this.textRenderer, leftX, py + 66, leftW, 18, Text.literal("Label"));
        labelField.setMaxLength(32);
        this.addDrawableChild(labelField);

        commandField = new TextFieldWidget(this.textRenderer, leftX, py + 100, leftW, 18, Text.literal("Command"));
        commandField.setMaxLength(128);
        this.addDrawableChild(commandField);

        hotkeyField = new TextFieldWidget(this.textRenderer, leftX, py + 134, leftW, 18, Text.literal("Hotkey"));
        hotkeyField.setMaxLength(8);
        this.addDrawableChild(hotkeyField);

        // Mode & SFX toggles
        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Mode: " + (ConfigManager.config.holdMode ? "HOLD" : "TOGGLE")),
                b -> {
                    ConfigManager.config.holdMode = !ConfigManager.config.holdMode;
                    ConfigManager.save();
                    b.setMessage(Text.literal("Mode: " + (ConfigManager.config.holdMode ? "HOLD" : "TOGGLE")));
                }).dimensions(leftX, py + 162, 80, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("SFX: " + (ConfigManager.config.soundEnabled ? "ON" : "OFF")),
                b -> {
                    ConfigManager.config.soundEnabled = !ConfigManager.config.soundEnabled;
                    ConfigManager.save();
                    b.setMessage(Text.literal("SFX: " + (ConfigManager.config.soundEnabled ? "ON" : "OFF")));
                }).dimensions(leftX + 86, py + 162, 80, 20).build());

        // Bottom row: + Add | Delete | Done
        int btnY = py + PANEL_H - 30;
        int btnW = (PANEL_W - 28 - 16) / 3;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Add"), b -> {
            saveCurrent();
            ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("New", "/spawn", "minecraft:emerald", ""));
            selectedIndex = ConfigManager.shortcuts.size() - 1;
            ConfigManager.save();
            loadCurrent();
        }).dimensions(leftX, btnY, btnW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Delete"), b -> {
            if (!ConfigManager.shortcuts.isEmpty()) {
                ConfigManager.shortcuts.remove(selectedIndex);
                if (selectedIndex >= ConfigManager.shortcuts.size()) {
                    selectedIndex = Math.max(0, ConfigManager.shortcuts.size() - 1);
                }
                ConfigManager.save();
                if (ConfigManager.shortcuts.isEmpty()) {
                    ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry());
                }
                loadCurrent();
            }
        }).dimensions(leftX + btnW + 8, btnY, btnW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> {
            saveCurrent();
            if (this.client != null) this.client.setScreen(parent);
        }).dimensions(leftX + (btnW + 8) * 2, btnY, btnW, 20).build());

        // Right-side search box for item picker
        searchField = new TextFieldWidget(this.textRenderer, rightX, py + 28, rightW, 18, Text.literal("Search..."));
        searchField.setPlaceholder(Text.literal("Search..."));
        searchField.setChangedListener(this::updateFilter);
        this.addDrawableChild(searchField);

        lastFilterQuery = null;
        updateFilter("");
        loadCurrent();
    }

    private void updateFilter(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        if (q.equals(lastFilterQuery)) return;
        lastFilterQuery = q;
        filteredItems.clear();
        for (Item item : Registries.ITEM) {
            if (item == Items.AIR) continue;
            String id = Registries.ITEM.getId(item).toString().toLowerCase();
            if (q.isEmpty() || id.contains(q)) {
                filteredItems.add(item);
            }
        }
        itemScroll = 0;
    }

    private void loadCurrent() {
        ConfigManager.ShortcutEntry entry = ConfigManager.shortcuts.get(selectedIndex);
        labelField.setText(entry.label != null ? entry.label : "");
        commandField.setText(entry.command != null ? entry.command : "");
        hotkeyField.setText(entry.hotkey != null ? entry.hotkey : "");
    }

    private void saveCurrent() {
        if (ConfigManager.shortcuts.isEmpty()) return;
        ConfigManager.ShortcutEntry entry = ConfigManager.shortcuts.get(selectedIndex);
        entry.label = labelField.getText().trim();
        entry.command = commandField.getText().trim();
        entry.hotkey = hotkeyField.getText().trim();
        ConfigManager.save();
    }

    private void drawBorder(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    private ItemStack getCurrentIconStack() {
        if (ConfigManager.shortcuts.isEmpty()) return new ItemStack(Items.PAPER);
        String idStr = ConfigManager.shortcuts.get(selectedIndex).iconItem;
        if (idStr == null || idStr.isEmpty()) return new ItemStack(Items.PAPER);
        Identifier id = Identifier.tryParse(idStr.trim());
        if (id == null) return new ItemStack(Items.PAPER);
        Item item = Registries.ITEM.get(id);
        return item == Items.AIR ? new ItemStack(Items.PAPER) : new ItemStack(item);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int rows = (int) Math.ceil(filteredItems.size() / (double) PICK_COLS);
        int contentH = rows * (PICK_SLOT + PICK_GAP);
        int maxScroll = Math.max(0, contentH - PICK_H);
        itemScroll = Math.max(0, Math.min(maxScroll, itemScroll - verticalAmount * (PICK_SLOT + PICK_GAP)));
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;

        int px = (this.width - PANEL_W) / 2;
        int py = (this.height - PANEL_H) / 2;
        int rightX = px + 196;
        int rightW = PICK_COLS * PICK_SLOT + (PICK_COLS - 1) * PICK_GAP;
        int gridY = py + 52;

        double mx = click.x();
        double my = click.y();

        if (mx >= rightX && mx <= rightX + rightW && my >= gridY && my <= gridY + PICK_H) {
            for (int i = 0; i < filteredItems.size(); i++) {
                int col = i % PICK_COLS;
                int row = i / PICK_COLS;
                int sx = rightX + col * (PICK_SLOT + PICK_GAP);
                int sy = (int) (gridY + row * (PICK_SLOT + PICK_GAP) - itemScroll);
                if (mx >= sx && mx <= sx + PICK_SLOT && my >= sy && my <= sy + PICK_SLOT) {
                    ConfigManager.shortcuts.get(selectedIndex).iconItem =
                            Registries.ITEM.getId(filteredItems.get(i)).toString();
                    ConfigManager.save();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Dimmed world background
        context.fill(0, 0, this.width, this.height, 0x88000000);

        int px = (this.width - PANEL_W) / 2;
        int py = (this.height - PANEL_H) / 2;
        int leftX = px + 14;
        int rightX = px + 196;
        int rightW = PICK_COLS * PICK_SLOT + (PICK_COLS - 1) * PICK_GAP;
        int gridY = py + 52;

        // Flat vanilla-style dark gray panel + 1px black border
        context.fill(px, py, px + PANEL_W, py + PANEL_H, 0xE6373737);
        drawBorder(context, px, py, PANEL_W, PANEL_H, 0xFF000000);

        // Title
        context.drawCenteredTextWithShadow(this.textRenderer, "Command Macro Settings",
                this.width / 2, py + 10, 0xFFFFFF);

        // Slot text + icon preview between < and >
        ConfigManager.ShortcutEntry cur = ConfigManager.shortcuts.get(selectedIndex);
        context.drawTextWithShadow(this.textRenderer,
                "Slot " + (selectedIndex + 1) + "/" + ConfigManager.shortcuts.size(),
                leftX + 30, py + 34, 0xE0E0E0);

        int previewX = leftX + 114;
        int previewY = py + 28;
        context.fill(previewX, previewY, previewX + 20, previewY + 20, 0xFF222222);
        drawBorder(context, previewX, previewY, 20, 20, 0xFF000000);
        context.drawItem(getCurrentIconStack(), previewX + 2, previewY + 2);

        // Field labels
        context.drawTextWithShadow(this.textRenderer, "Label", leftX, py + 55, 0xCFCFCF);
        context.drawTextWithShadow(this.textRenderer, "Command", leftX, py + 89, 0xCFCFCF);
        context.drawTextWithShadow(this.textRenderer, "Hotkey", leftX, py + 123, 0xCFCFCF);

        // Item picker background + scrolled 6-column grid
        context.fill(rightX - 2, gridY - 2, rightX + rightW + 2, gridY + PICK_H + 2, 0xCC1E1E1E);
        drawBorder(context, rightX - 2, gridY - 2, rightW + 4, PICK_H + 4, 0xFF000000);

        String currentIconId = cur.iconItem;
        context.enableScissor(rightX, gridY, rightX + rightW, gridY + PICK_H);
        for (int i = 0; i < filteredItems.size(); i++) {
            Item item = filteredItems.get(i);
            String idStr = Registries.ITEM.getId(item).toString();
            boolean isSelected = idStr.equals(currentIconId);

            int col = i % PICK_COLS;
            int row = i / PICK_COLS;
            int sx = rightX + col * (PICK_SLOT + PICK_GAP);
            int sy = (int) (gridY + row * (PICK_SLOT + PICK_GAP) - itemScroll);
            if (sy + PICK_SLOT < gridY || sy > gridY + PICK_H) continue;

            boolean hovered = mouseX >= sx && mouseX <= sx + PICK_SLOT && mouseY >= sy && mouseY <= sy + PICK_SLOT;
            context.fill(sx, sy, sx + PICK_SLOT, sy + PICK_SLOT,
                    isSelected ? 0xFF555555 : (hovered ? 0xFF424242 : 0xFF2B2B2B));
            drawBorder(context, sx, sy, PICK_SLOT, PICK_SLOT, isSelected ? 0xFFFFFFFF : 0xFF000000);
            context.drawItem(new ItemStack(item), sx + 3, sy + 3);
        }
        context.disableScissor();

        // Simple scrollbar indicator
        int rows = (int) Math.ceil(filteredItems.size() / (double) PICK_COLS);
        int contentH = rows * (PICK_SLOT + PICK_GAP);
        if (contentH > PICK_H) {
            int barX = rightX + rightW + 3;
            int thumbH = Math.max(16, (int) ((PICK_H / (double) contentH) * PICK_H));
            int maxScroll = contentH - PICK_H;
            int thumbY = gridY + (int) ((itemScroll / maxScroll) * (PICK_H - thumbH));
            context.fill(barX, gridY, barX + 3, gridY + PICK_H, 0x88111111);
            context.fill(barX, thumbY, barX + 3, thumbY + thumbH, 0xFFAAAAAA);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
