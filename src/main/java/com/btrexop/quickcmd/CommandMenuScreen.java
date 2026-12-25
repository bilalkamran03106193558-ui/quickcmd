package com.btrexop.quickcmd;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class CommandMenuScreen extends Screen {
    private static final int COLS = 3;
    private static final int BTN_W = 110;
    private static final int BTN_H = 28;
    private static final int GAP = 8;

    public CommandMenuScreen() {
        super(Text.literal("Command Shortcuts"));
    }

    @Override
    protected void init() {
        int totalW = COLS * BTN_W + (COLS - 1) * GAP;
        int startX = (this.width - totalW) / 2;
        int startY = (this.height - (3 * BTN_H + 2 * GAP)) / 2 - 15;

        for (int i = 0; i < ConfigManager.SLOT_COUNT; i++) {
            final ConfigManager.ShortcutEntry entry = ConfigManager.shortcuts.get(i);
            int col = i % COLS;
            int row = i / COLS;
            int x = startX + col * (BTN_W + GAP);
            int y = startY + row * (BTN_H + GAP);

            String label = entry.isEmpty() ? "Empty" :
                    (entry.label != null && !entry.label.isEmpty() ? entry.label : entry.command);

            ButtonWidget btn = ButtonWidget.builder(Text.literal("   " + label), b -> {
                if (!entry.isEmpty()) {
                    sendCommand(entry.command);
                    this.close();
                }
            }).dimensions(x, y, BTN_W, BTN_H).build();

            btn.active = !entry.isEmpty();
            this.addDrawableChild(btn);
        }

        // Settings button at the bottom
        int settingsY = startY + 3 * (BTN_H + GAP) + 12;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Settings"), b -> {
            if (this.client != null) {
                this.client.setScreen(new CommandSettingsScreen(this));
            }
        }).dimensions((this.width - 120) / 2, settingsY, 120, 22).build());
    }

    private void sendCommand(String rawCmd) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.player.networkHandler == null) return;
        String cmd = rawCmd.trim();
        if (cmd.startsWith("/")) {
            cmd = cmd.substring(1);
        }
        mc.player.networkHandler.sendChatCommand(cmd);
    }

    private ItemStack getIconStack(String itemId) {
        if (itemId == null || itemId.isEmpty()) return ItemStack.EMPTY;
        Identifier id = Identifier.tryParse(itemId.trim());
        if (id == null) return new ItemStack(Items.PAPER);
        Item item = Registries.ITEM.get(id);
        return item == Items.AIR ? new ItemStack(Items.PAPER) : new ItemStack(item);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 24, 0xFFFFFF);

        int totalW = COLS * BTN_W + (COLS - 1) * GAP;
        int startX = (this.width - totalW) / 2;
        int startY = (this.height - (3 * BTN_H + 2 * GAP)) / 2 - 15;

        for (int i = 0; i < ConfigManager.SLOT_COUNT; i++) {
            ConfigManager.ShortcutEntry entry = ConfigManager.shortcuts.get(i);
            if (!entry.isEmpty()) {
                int col = i % COLS;
                int row = i / COLS;
                int iconX = startX + col * (BTN_W + GAP) + 6;
                int iconY = startY + row * (BTN_H + GAP) + 6;
                context.drawItem(getIconStack(entry.iconItem), iconX, iconY);
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
