package com.btrexop.btrex;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CommandSettingsScreen extends Screen {
    private final Screen parent;
    private int selectedIndex = 0;

    private TextFieldWidget labelField;
    private TextFieldWidget commandField;
    private TextFieldWidget hotkeyField;
    private TextFieldWidget searchItemField;

    private final List<Item> allItems = new ArrayList<>();
    private final List<Item> filteredItems = new ArrayList<>();
    private double itemScroll = 0;

    private static final int PICK_COLS = 7;
    private static final int PICK_SIZE = 22;

    public CommandSettingsScreen(Screen parent) {
        this(parent, 0);
    }

    public CommandSettingsScreen(Screen parent, int initialIndex) {
        super(Text.literal("BTrex Settings"));
        this.parent = parent;
        this.selectedIndex = Math.max(0, initialIndex);
        if (ConfigManager.shortcuts.isEmpty()) {
            ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("", "", "minecraft:emerald", ""));
        }
        for (Item item : Registries.ITEM) {
            if (item != Items.AIR) allItems.add(item);
        }
    }

    @Override
    protected void init() {
        int leftX = 24;
        int fieldW = 190;

        labelField = new TextFieldWidget(this.textRenderer, leftX, 68, fieldW, 18, Text.literal("Label"));
        labelField.setMaxLength(32);
        this.addDrawableChild(labelField);

        commandField = new TextFieldWidget(this.textRenderer, leftX, 108, fieldW, 18, Text.literal("Command"));
        commandField.setMaxLength(128);
        this.addDrawableChild(commandField);

        hotkeyField = new TextFieldWidget(this.textRenderer, leftX, 148, fieldW, 18, Text.literal("Hotkey"));
        hotkeyField.setMaxLength(3);
        this.addDrawableChild(hotkeyField);

        int rightX = leftX + fieldW + 24;
        int pickerW = PICK_COLS * PICK_SIZE;

        searchItemField = new TextFieldWidget(this.textRenderer, rightX, 68, pickerW, 18, Text.literal("Search Items..."));
        searchItemField.setChangedListener(q -> updateItemFilter());
        this.addDrawableChild(searchItemField);

        loadSelected();
        updateItemFilter();

        int btnY = 180;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("< Prev"), b -> {
            saveSelected();
            if (selectedIndex > 0) selectedIndex--;
            loadSelected();
        }).dimensions(leftX, btnY, 58, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Next >"), b -> {
            saveSelected();
            if (selectedIndex < ConfigManager.shortcuts.size() - 1) selectedIndex++;
            loadSelected();
        }).dimensions(leftX + 64, btnY, 58, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ New"), b -> {
            saveSelected();
            ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("", "", "minecraft:emerald", ""));
            selectedIndex = ConfigManager.shortcuts.size() - 1;
            loadSelected();
        }).dimensions(leftX + 128, btnY, 62, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Delete"), b -> {
            if (!ConfigManager.shortcuts.isEmpty()) {
                ConfigManager.shortcuts.remove(selectedIndex);
                if (ConfigManager.shortcuts.isEmpty()) {
                    ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("", "", "minecraft:emerald", ""));
                }
                selectedIndex = Math.min(selectedIndex, ConfigManager.shortcuts.size() - 1);
                ConfigManager.save();
                loadSelected();
            }
        }).dimensions(leftX, btnY + 26, 92, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Save & Back"), b -> {
            saveSelected();
            if (this.client != null) this.client.setScreen(parent);
        }).dimensions(leftX + 98, btnY + 26, 92, 20).build());

        int tplY = this.height - 30;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ SMP Template"), b -> {
            ConfigManager.applyTemplate("SMP");
            loadSelected();
        }).dimensions(leftX, tplY, 100, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ OneBlock"), b -> {
            ConfigManager.applyTemplate("OneBlock");
            loadSelected();
        }).dimensions(leftX + 106, tplY, 90, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ PvP"), b -> {
            ConfigManager.applyTemplate("PvP");
            loadSelected();
        }).dimensions(leftX + 202, tplY, 70, 20).build());
    }

    private void updateItemFilter() {
        String q = searchItemField.getText().trim().toLowerCase(Locale.ROOT);
        filteredItems.clear();
        for (Item item : allItems) {
            String id = Registries.ITEM.getId(item).toString().toLowerCase(Locale.ROOT);
            if (q.isEmpty() || id.contains(q)) {
                filteredItems.add(item);
            }
        }
        itemScroll = 0;
    }

    private void loadSelected() {
        if (selectedIndex < 0 || selectedIndex >= ConfigManager.shortcuts.size()) return;
        ConfigManager.ShortcutEntry e = ConfigManager.shortcuts.get(selectedIndex);
        labelField.setText(e.label != null ? e.label : "");
        commandField.setText(e.command != null ? e.command : "");
        hotkeyField.setText(e.hotkey != null ? e.hotkey : "");
    }

    private void saveSelected() {
        if (selectedIndex < 0 || selectedIndex >= ConfigManager.shortcuts.size()) return;
        ConfigManager.ShortcutEntry e = ConfigManager.shortcuts.get(selectedIndex);
        e.label = labelField.getText().trim();
        e.command = commandField.getText().trim();
        e.hotkey = hotkeyField.getText().trim();
        ConfigManager.save();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int rows = (int) Math.ceil(filteredItems.size() / (double) PICK_COLS);
        int maxScroll = Math.max(0, rows * PICK_SIZE - (this.height - 140));
        itemScroll = Math.max(0, Math.min(maxScroll, itemScroll - verticalAmount * 22));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;

        int rightX = 24 + 190 + 24;
        int startY = 92;
        if (mouseX >= rightX && mouseX <= rightX + PICK_COLS * PICK_SIZE && mouseY >= startY && mouseY <= this.height - 42) {
            for (int i = 0; i < filteredItems.size(); i++) {
                int col = i % PICK_COLS;
                int row = i / PICK_COLS;
                int x = rightX + col * PICK_SIZE;
                int y = (int) (startY + row * PICK_SIZE - itemScroll);
                if (mouseX >= x && mouseX <= x + PICK_SIZE && mouseY >= y && mouseY <= y + PICK_SIZE) {
                    ConfigManager.shortcuts.get(selectedIndex).iconItem = Registries.ITEM.getId(filteredItems.get(i)).toString();
                    ConfigManager.save();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0xCC0A0E18);
        context.fill(0, 0, this.width, 38, 0xEE0D1526);
        context.fill(0, 37, this.width, 39, 0xFF00B4FF);

        context.drawCenteredTextWithShadow(this.textRenderer,
                "§b§lBTREX SETTINGS §7(" + (selectedIndex + 1) + "/" + ConfigManager.shortcuts.size() + ")",
                this.width / 2, 14, 0xFFFFFF);

        int leftX = 24;
        context.drawTextWithShadow(this.textRenderer, "§bLabel (shown on hover):", leftX, 56, 0xFFFFFF);
        context.drawTextWithShadow(this.textRenderer, "§bCommand (e.g. /sell):", leftX, 96, 0xFFFFFF);
        context.drawTextWithShadow(this.textRenderer, "§bKey (Shift+Key edits in chat):", leftX, 136, 0xFFFFFF);

        int rightX = leftX + 190 + 24;
        context.drawTextWithShadow(this.textRenderer, "§bClick Icon to Select:", rightX, 56, 0xFFFFFF);

        String currentIcon = ConfigManager.shortcuts.get(selectedIndex).iconItem;
        int startY = 92;

        context.enableScissor(rightX - 2, startY - 2, rightX + PICK_COLS * PICK_SIZE + 2, this.height - 42);
        for (int i = 0; i < filteredItems.size(); i++) {
            Item item = filteredItems.get(i);
            String id = Registries.ITEM.getId(item).toString();
            int col = i % PICK_COLS;
            int row = i / PICK_COLS;
            int x = rightX + col * PICK_SIZE;
            int y = (int) (startY + row * PICK_SIZE - itemScroll);

            if (y + PICK_SIZE < startY || y > this.height - 42) continue;

            boolean selected = id.equals(currentIcon);
            context.fill(x, y, x + PICK_SIZE - 1, y + PICK_SIZE - 1, selected ? 0xEE0055AA : 0xAA162238);
            if (selected) {
                context.fill(x, y, x + PICK_SIZE - 1, y + 1, 0xFF00D4FF);
                context.fill(x, y + PICK_SIZE - 2, x + PICK_SIZE - 1, y + PICK_SIZE - 1, 0xFF00D4FF);
            }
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
