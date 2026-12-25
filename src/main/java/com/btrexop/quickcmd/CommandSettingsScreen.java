package com.btrexop.quickcmd;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class CommandSettingsScreen extends Screen {
    private final Screen parent;
    private int selectedSlot = 0;

    private TextFieldWidget labelField;
    private TextFieldWidget commandField;
    private TextFieldWidget iconField;

    public CommandSettingsScreen(Screen parent) {
        super(Text.literal("QuickCmd Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;

        // Slot selector buttons (1 to 9)
        int slotBtnW = 24;
        int totalSlotW = ConfigManager.SLOT_COUNT * (slotBtnW + 2);
        int slotStartX = centerX - totalSlotW / 2;

        for (int i = 0; i < ConfigManager.SLOT_COUNT; i++) {
            final int slotIndex = i;
            ButtonWidget b = ButtonWidget.builder(Text.literal(String.valueOf(i + 1)), btn -> {
                saveCurrentSlot();
                this.selectedSlot = slotIndex;
                loadSlotIntoFields();
            }).dimensions(slotStartX + i * (slotBtnW + 2), 45, slotBtnW, 20).build();
            this.addDrawableChild(b);
        }

        int fieldW = 220;
        int fieldX = centerX - fieldW / 2;

        labelField = new TextFieldWidget(this.textRenderer, fieldX, 90, fieldW, 20, Text.literal("Label"));
        labelField.setMaxLength(32);
        this.addDrawableChild(labelField);

        commandField = new TextFieldWidget(this.textRenderer, fieldX, 130, fieldW, 20, Text.literal("Command"));
        commandField.setMaxLength(128);
        this.addDrawableChild(commandField);

        iconField = new TextFieldWidget(this.textRenderer, fieldX, 170, fieldW, 20, Text.literal("Item ID"));
        iconField.setMaxLength(64);
        this.addDrawableChild(iconField);

        loadSlotIntoFields();

        // Bottom action buttons
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Clear Slot"), b -> {
            labelField.setText("");
            commandField.setText("");
            iconField.setText("minecraft:paper");
            saveCurrentSlot();
        }).dimensions(centerX - 110, 208, 100, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Save & Back"), b -> {
            saveCurrentSlot();
            if (this.client != null) {
                this.client.setScreen(parent);
            }
        }).dimensions(centerX + 10, 208, 100, 20).build());
    }

    private void loadSlotIntoFields() {
        ConfigManager.ShortcutEntry entry = ConfigManager.shortcuts.get(selectedSlot);
        labelField.setText(entry.label != null ? entry.label : "");
        commandField.setText(entry.command != null ? entry.command : "");
        iconField.setText(entry.iconItem != null && !entry.iconItem.isEmpty() ? entry.iconItem : "minecraft:paper");
    }

    private void saveCurrentSlot() {
        ConfigManager.ShortcutEntry entry = ConfigManager.shortcuts.get(selectedSlot);
        entry.label = labelField.getText().trim();
        entry.command = commandField.getText().trim();
        entry.iconItem = iconField.getText().trim();
        ConfigManager.save();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int centerX = this.width / 2;
        int fieldX = centerX - 110;

        context.drawCenteredTextWithShadow(this.textRenderer, "QuickCmd Settings - Slot " + (selectedSlot + 1), centerX, 22, 0xFFFFFF);
        context.drawTextWithShadow(this.textRenderer, "Button Name (e.g. Shop):", fieldX, 78, 0xCCCCCC);
        context.drawTextWithShadow(this.textRenderer, "Command (e.g. /shop, /home, /ah):", fieldX, 118, 0xCCCCCC);
        context.drawTextWithShadow(this.textRenderer, "Icon Item ID (e.g. minecraft:emerald):", fieldX, 158, 0xCCCCCC);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
