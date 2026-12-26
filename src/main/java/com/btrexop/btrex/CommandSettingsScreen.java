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

import java.util.ArrayList;
import java.util.List;

public class CommandSettingsScreen extends Screen {
    private static final int PICK_COLS = 6;
    private static final int PICK_SIZE = 22;

    private final Screen parent;
    private int selectedIndex;
    private double itemScroll = 0;

    private TextFieldWidget labelField;
    private TextFieldWidget commandField;
    private TextFieldWidget hotkeyField;
    private TextFieldWidget searchField;

    private List<Item> filteredItems = new ArrayList<>();

    public CommandSettingsScreen(Screen parent, int selectedIndex) {
        super(Text.literal("BTrex Settings"));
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

        int leftX = 24;
        int fieldW = 190;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
            saveCurrent();
            selectedIndex = (selectedIndex - 1 + ConfigManager.shortcuts.size()) % ConfigManager.shortcuts.size();
            loadCurrent();
        }).dimensions(leftX, 32, 24, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
            saveCurrent();
            selectedIndex = (selectedIndex + 1) % ConfigManager.shortcuts.size();
            loadCurrent();
        }).dimensions(leftX + fieldW - 24, 32, 24, 20).build());

        labelField = new TextFieldWidget(this.textRenderer, leftX, 72, fieldW, 20, Text.literal("Label"));
        labelField.setMaxLength(32);
        this.addDrawableChild(labelField);

        commandField = new TextFieldWidget(this.textRenderer, leftX, 112, fieldW, 20, Text.literal("Command"));
        commandField.setMaxLength(128);
        this.addDrawableChild(commandField);

        hotkeyField = new TextFieldWidget(this.textRenderer, leftX, 152, fieldW, 20, Text.literal("Hotkey"));
        hotkeyField.setMaxLength(8);
        this.addDrawableChild(hotkeyField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Add"), b -> {
            saveCurrent();
            ConfigManager.shortcuts.add(new ConfigManager.ShortcutEntry("New", "/spawn", "minecraft:paper", ""));
            selectedIndex = ConfigManager.shortcuts.size() - 1;
            ConfigManager.save();
            loadCurrent();
        }).dimensions(leftX, 184, 60, 20).build());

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
        }).dimensions(leftX + 65, 184, 60, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> {
            saveCurrent();
            if (this.client != null) {
                this.client.setScreen(parent);
            }
        }).dimensions(leftX + 130, 184, 60, 20).build());

        int rightX = leftX + fieldW + 24;
        searchField = new TextFieldWidget(this.textRenderer, rightX, 64, PICK_COLS * PICK_SIZE, 20, Text.literal("Search Items..."));
        searchField.setChangedListener(s -> updateFilter(s));
        this.addDrawableChild(searchField);

        updateFilter("");
        loadCurrent();
    }

    private void updateFilter(String query) {
        filteredItems.clear();
        String q = query == null ? "" : query.trim().toLowerCase();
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

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        itemScroll = Math.max(0, itemScroll - verticalAmount * 22);
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;

        double mouseX = click.x();
        double mouseY = click.y();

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
        super.render(context, mouseX, mouseY, delta);
        int leftX = 24;
        int rightX = leftX + 190 + 24;

        context.drawCenteredTextWithShadow(this.textRenderer, "BTrex Settings", this.width / 2, 12, 0x00D2FF);
        context.drawCenteredTextWithShadow(this.textRenderer, "Slot " + (selectedIndex + 1) + " / " + ConfigManager.shortcuts.size(), leftX + 95, 38, 0xFFFFFF);

        context.drawTextWithShadow(this.textRenderer, "Name:", leftX, 60, 0xCCCCCC);
        context.drawTextWithShadow(this.textRenderer, "Command (e.g. /shop):", leftX, 100, 0xCCCCCC);
        context.drawTextWithShadow(this.textRenderer, "Hotkey (e.g. G, R, 1):", leftX, 140, 0xCCCCCC);
        context.drawTextWithShadow(this.textRenderer, "Pick Icon:", rightX, 50, 0xCCCCCC);

        int startY = 92;
        for (int i = 0; i < filteredItems.size(); i++) {
            int col = i % PICK_COLS;
            int row = i / PICK_COLS;
            int x = rightX + col * PICK_SIZE;
            int y = (int) (startY + row * PICK_SIZE - itemScroll);
            if (y + PICK_SIZE < startY || y > this.height - 42) continue;
            context.fill(x, y, x + PICK_SIZE - 2, y + PICK_SIZE - 2, 0x66101A2B);
            context.drawItem(new ItemStack(filteredItems.get(i)), x + 2, y + 2);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
