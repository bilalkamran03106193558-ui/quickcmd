package com.btrexop.btrex;

import net.minecraft.client.gl.RenderPipelines;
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
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public class CommandSettingsScreen extends Screen {
    private static final int PICK_COLS = 6;
    private static final int PICK_SIZE = 22;
    private static final int PANEL_W = 420;
    private static final int PANEL_H = 248;

    private static final Identifier PANEL_FRAME = Identifier.of("btrex", "textures/gui/panel_frame.png");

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
        super(Text.literal("BT Command Macro - Editor"));
        this.parent = parent;
        this.selectedIndex = selectedIndex;
    }

    @Override
    protected void init() {
        if (ConfigManager.shortcuts.isEmpty()) {
            ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("Shop", "/shop", "minecraft:emerald", ""));
            ConfigManager.save();
        }
        if (selectedIndex < 0 || selectedIndex >= ConfigManager.shortcuts.size()) {
            selectedIndex = 0;
        }

        int panelX = (this.width - PANEL_W) / 2;
        int panelY = (this.height - PANEL_H) / 2;
        int leftX = panelX + 16;
        int fieldW = 194;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
            saveCurrent();
            selectedIndex = (selectedIndex - 1 + ConfigManager.shortcuts.size()) % ConfigManager.shortcuts.size();
            loadCurrent();
        }).dimensions(leftX, panelY + 30, 24, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
            saveCurrent();
            selectedIndex = (selectedIndex + 1) % ConfigManager.shortcuts.size();
            loadCurrent();
        }).dimensions(leftX + fieldW - 24, panelY + 30, 24, 18).build());

        labelField = new TextFieldWidget(this.textRenderer, leftX, panelY + 62, fieldW, 18, Text.literal("Label"));
        labelField.setMaxLength(32);
        this.addDrawableChild(labelField);

        commandField = new TextFieldWidget(this.textRenderer, leftX, panelY + 94, fieldW, 18, Text.literal("Command"));
        commandField.setMaxLength(128);
        this.addDrawableChild(commandField);

        hotkeyField = new TextFieldWidget(this.textRenderer, leftX, panelY + 126, 118, 18, Text.literal("Hotkey"));
        hotkeyField.setMaxLength(8);
        this.addDrawableChild(hotkeyField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Sub").formatted(Formatting.GOLD), b -> {
            saveCurrent();
            ConfigManager.ShortcutEntry entry = ConfigManager.shortcuts.get(selectedIndex);
            int n = entry.subCommands.size() + 1;
            entry.subCommands.add(new ConfigManager.ShortcutEntry("Sub " + n, entry.command + " " + n, entry.iconItem, ""));
            ConfigManager.save();
        }).dimensions(leftX + 124, panelY + 126, 70, 18).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal(ConfigManager.config.holdMode ? "HOLD" : "TOGGLE"),
                b -> {
                    ConfigManager.config.holdMode = !ConfigManager.config.holdMode;
                    ConfigManager.save();
                    b.setMessage(Text.literal(ConfigManager.config.holdMode ? "HOLD" : "TOGGLE"));
                }).dimensions(leftX, panelY + 154, 94, 18).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("RGB: " + (ConfigManager.config.rgbBreathingBorder ? "ON" : "OFF")),
                b -> {
                    ConfigManager.config.rgbBreathingBorder = !ConfigManager.config.rgbBreathingBorder;
                    ConfigManager.save();
                    b.setMessage(Text.literal("RGB: " + (ConfigManager.config.rgbBreathingBorder ? "ON" : "OFF")));
                }).dimensions(leftX + 100, panelY + 154, 94, 18).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Trail: " + (ConfigManager.config.hoverTrail ? "ON" : "OFF")),
                b -> {
                    ConfigManager.config.hoverTrail = !ConfigManager.config.hoverTrail;
                    ConfigManager.save();
                    b.setMessage(Text.literal("Trail: " + (ConfigManager.config.hoverTrail ? "ON" : "OFF")));
                }).dimensions(leftX, panelY + 178, 94, 18).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("HUD: " + (ConfigManager.config.hideHudWhileOpen ? "OFF" : "ON")),
                b -> {
                    ConfigManager.config.hideHudWhileOpen = !ConfigManager.config.hideHudWhileOpen;
                    ConfigManager.save();
                    b.setMessage(Text.literal("HUD: " + (ConfigManager.config.hideHudWhileOpen ? "OFF" : "ON")));
                }).dimensions(leftX + 100, panelY + 178, 94, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Add").formatted(Formatting.GREEN), b -> {
            saveCurrent();
            ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("New", "/spawn", "minecraft:emerald", ""));
            selectedIndex = ConfigManager.shortcuts.size() - 1;
            ConfigManager.save();
            loadCurrent();
        }).dimensions(leftX, panelY + 210, 62, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Delete").formatted(Formatting.RED), b -> {
            if (!ConfigManager.shortcuts.isEmpty()) {
                ConfigManager.shortcuts.remove(selectedIndex);
                if (selectedIndex >= ConfigManager.shortcuts.size()) {
                    selectedIndex = Math.max(0, ConfigManager.shortcuts.size() - 1);
                }
                ConfigManager.save();
                if (ConfigManager.shortcuts.isEmpty()) ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry());
                loadCurrent();
            }
        }).dimensions(leftX + 66, panelY + 210, 62, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done").formatted(Formatting.AQUA), b -> {
            saveCurrent();
            if (this.client != null) this.client.setScreen(parent);
        }).dimensions(leftX + 132, panelY + 210, 62, 20).build());

        int rightX = panelX + 242;
        searchField = new TextFieldWidget(this.textRenderer, rightX, panelY + 46, PICK_COLS * PICK_SIZE, 18, Text.literal("Search Items..."));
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
            if (q.isEmpty() || id.contains(q)) filteredItems.add(item);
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

    private void drawBoxBorder(DrawContext ctx, int x, int y, int w, int h, int color) {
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
        int maxScroll = Math.max(0, rows * PICK_SIZE - 154);
        itemScroll = Math.max(0, Math.min(maxScroll, itemScroll - verticalAmount * 22));
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;

        int panelX = (this.width - PANEL_W) / 2;
        int panelY = (this.height - PANEL_H) / 2;
        int rightX = panelX + 242;
        int startY = panelY + 70;
        int gridH = 154;

        double mx = click.x();
        double my = click.y();

        if (mx >= rightX && mx <= rightX + PICK_COLS * PICK_SIZE && my >= startY && my <= startY + gridH) {
            for (int i = 0; i < filteredItems.size(); i++) {
                int col = i % PICK_COLS;
                int row = i / PICK_COLS;
                int x = rightX + col * PICK_SIZE;
                int y = (int) (startY + row * PICK_SIZE - itemScroll);
                if (mx >= x && mx <= x + PICK_SIZE && my >= y && my <= y + PICK_SIZE) {
                    ConfigManager.shortcuts.get(selectedIndex).iconItem = Registries.ITEM.getId(filteredItems.get(i)).toString();
                    ConfigManager.save();
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasPanelFrame() {
        return this.client != null && this.client.getResourceManager().getResource(PANEL_FRAME).isPresent();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int panelX = (this.width - PANEL_W) / 2;
        int panelY = (this.height - PANEL_H) / 2;
        int leftX = panelX + 16;
        int rightX = panelX + 242;

        context.fill(0, 0, this.width, this.height, 0x8804070E);
        if (hasPanelFrame()) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, PANEL_FRAME, panelX, panelY, 0f, 0f, PANEL_W, PANEL_H, PANEL_W, PANEL_H);
        } else {
            context.fill(panelX, panelY, panelX + PANEL_W, panelY + PANEL_H, 0xF00A101D);
            drawBoxBorder(context, panelX, panelY, PANEL_W, PANEL_H, 0xFF00E5FF);
            context.fill(panelX, panelY, panelX + 28, panelY + 3, 0xFFFF3B4E);
            context.fill(panelX, panelY, panelX + 3, panelY + 28, 0xFFFF3B4E);
        }

        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("BT COMMAND MACRO  •  EDITOR").formatted(Formatting.AQUA, Formatting.BOLD),
                this.width / 2, panelY + 10, 0x00E5FF);

        ConfigManager.ShortcutEntry cur = ConfigManager.shortcuts.get(selectedIndex);
        context.drawCenteredTextWithShadow(this.textRenderer,
                "Slot " + (selectedIndex + 1) + "/" + ConfigManager.shortcuts.size() + "  (Sub: " + cur.subCommands.size() + ")",
                leftX + 78, panelY + 35, 0xFFFFFF);

        context.fill(leftX + 140, panelY + 29, leftX + 162, panelY + 49, 0xCC10192A);
        drawBoxBorder(context, leftX + 140, panelY + 29, 22, 20, 0xFF00E5FF);
        context.drawItem(getCurrentIconStack(), leftX + 143, panelY + 31);

        context.drawTextWithShadow(this.textRenderer, "Label", leftX, panelY + 52, 0x9BB0C9);
        context.drawTextWithShadow(this.textRenderer, "Command", leftX, panelY + 84, 0x9BB0C9);
        context.drawTextWithShadow(this.textRenderer, "Hotkey", leftX, panelY + 116, 0x9BB0C9);
        context.drawTextWithShadow(this.textRenderer, "Icon Picker", rightX, panelY + 34, 0x00E5FF);

        String currentIconId = cur.iconItem;
        int startY = panelY + 70;
        int gridH = 154;

        context.enableScissor(rightX - 2, startY - 2, rightX + PICK_COLS * PICK_SIZE + 2, startY + gridH + 2);
        for (int i = 0; i < filteredItems.size(); i++) {
            Item item = filteredItems.get(i);
            String idStr = Registries.ITEM.getId(item).toString();
            boolean isSelected = idStr.equals(currentIconId);

            int col = i % PICK_COLS;
            int row = i / PICK_COLS;
            int x = rightX + col * PICK_SIZE;
            int y = (int) (startY + row * PICK_SIZE - itemScroll);
            if (y + PICK_SIZE < startY || y > startY + gridH) continue;

            context.fill(x, y, x + PICK_SIZE - 2, y + PICK_SIZE - 2, isSelected ? 0xCC103A5C : 0x88101A2B);
            if (isSelected) drawBoxBorder(context, x, y, PICK_SIZE - 2, PICK_SIZE - 2, 0xFF00E5FF);
            context.drawItem(new ItemStack(item), x + 2, y + 2);
        }
        context.disableScissor();

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
