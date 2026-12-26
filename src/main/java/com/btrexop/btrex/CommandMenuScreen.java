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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CommandMenuScreen extends Screen {
    private static final int COLS = 9;
    private static final int ROWS = 3;
    private static final int PER_PAGE = COLS * ROWS;
    private static final int SLOT_SIZE = 22;
    private static final int GAP = 2;

    private final boolean openedByHold;
    private int page = 0;
    private int hoveredIndex = -1;
    private int lastHoveredIndex = -1;
    private boolean savedHudHidden = false;

    private ConfigManager.ShortcutEntry activeParent = null;
    private final Map<String, ItemStack> iconCache = new HashMap<>();

    public CommandMenuScreen() {
        this(false);
    }

    public CommandMenuScreen(boolean openedByHold) {
        super(Text.literal("BT Command Macro"));
        this.openedByHold = openedByHold;
    }

    @Override
    protected void init() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && ConfigManager.config.hideHudWhileOpen) {
            savedHudHidden = mc.options.hudHidden;
            mc.options.hudHidden = true;
        }

        int gridH = ROWS * SLOT_SIZE + (ROWS - 1) * GAP;
        int startY = (this.height - gridH) / 2;
        int cx = this.width / 2;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Settings"), b -> {
            if (this.client != null) this.client.setScreen(new CommandSettingsScreen(this, 0));
        }).dimensions(cx - 45, startY + gridH + 10, 90, 20).build());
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
        if (mc != null && mc.player != null && mc.getWindow() != null) {
            KeyBinding[] moveKeys = {
                    mc.options.forwardKey, mc.options.backKey, mc.options.leftKey,
                    mc.options.rightKey, mc.options.jumpKey, mc.options.sprintKey
            };
            for (KeyBinding kb : moveKeys) {
                int code = InputUtil.fromTranslationKey(kb.getBoundKeyTranslationKey()).getCode();
                if (code > 0) kb.setPressed(InputUtil.isKeyPressed(mc.getWindow(), code));
            }
        }
    }

    private List<ConfigManager.ShortcutEntry> getCurrentList() {
        if (activeParent != null && activeParent.hasSubCommands()) return activeParent.subCommands;
        List<ConfigManager.ShortcutEntry> list = new ArrayList<>();
        for (ConfigManager.ShortcutEntry e : ConfigManager.shortcuts) {
            if (e != null && !e.isEmpty()) list.add(e);
        }
        return list;
    }

    private List<ConfigManager.ShortcutEntry> getPageItems() {
        List<ConfigManager.ShortcutEntry> all = getCurrentList();
        if (all.isEmpty()) return all;
        int start = page * PER_PAGE;
        int end = Math.min(all.size(), start + PER_PAGE);
        if (start >= all.size()) {
            page = 0;
            start = 0;
            end = Math.min(all.size(), PER_PAGE);
        }
        return all.subList(start, end);
    }

    public void onHoldKeyReleased(boolean shiftDown) {
        List<ConfigManager.ShortcutEntry> items = getPageItems();
        if (hoveredIndex >= 0 && hoveredIndex < items.size()) {
            triggerSlot(items.get(hoveredIndex), shiftDown);
        } else {
            this.close();
        }
    }

    private void triggerSlot(ConfigManager.ShortcutEntry entry, boolean shiftDown) {
        if (entry == null) return;
        if (shiftDown && entry.hasSubCommands()) {
            activeParent = entry;
            page = 0;
            return;
        }
        if (shiftDown) {
            this.close();
            BTrexClient.openChatWithCommand(entry.command);
        } else {
            this.close();
            BTrexClient.executeCommand(entry.command);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int totalPages = Math.max(1, (int) Math.ceil(getCurrentList().size() / (double) PER_PAGE));
        if (totalPages > 1) {
            page = (page + (verticalAmount > 0 ? -1 : 1) + totalPages) % totalPages;
            playClickSound();
        }
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;

        List<ConfigManager.ShortcutEntry> items = getPageItems();
        if (hoveredIndex >= 0 && hoveredIndex < items.size()) {
            if (click.button() == 1) {
                int realIdx = ConfigManager.shortcuts.indexOf(items.get(hoveredIndex));
                if (this.client != null) {
                    this.client.setScreen(new CommandSettingsScreen(this, Math.max(0, realIdx)));
                }
                return true;
            }
            boolean shift = this.client != null && this.client.getWindow() != null &&
                    (InputUtil.isKeyPressed(this.client.getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT)
                            || InputUtil.isKeyPressed(this.client.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT));
            triggerSlot(items.get(hoveredIndex), shift);
            return true;
        } else if (activeParent != null && click.button() == 1) {
            activeParent = null;
            page = 0;
            playClickSound();
            return true;
        }
        return false;
    }

    private void playClickSound() {
        if (ConfigManager.config.soundEnabled && this.client != null && this.client.player != null) {
            this.client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35f, 1.4f);
        }
    }

    private ItemStack getIconStack(String itemId) {
        if (itemId == null || itemId.isEmpty()) return new ItemStack(Items.PAPER);
        return iconCache.computeIfAbsent(itemId.trim(), key -> {
            Identifier id = Identifier.tryParse(key);
            if (id == null) return new ItemStack(Items.PAPER);
            Item item = Registries.ITEM.get(id);
            return item == Items.AIR ? new ItemStack(Items.PAPER) : new ItemStack(item);
        });
    }

    private void drawBorder(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int dimAlpha = (int) (Math.max(0f, Math.min(1f, ConfigManager.config.dimOpacity)) * 255);
        context.fill(0, 0, this.width, this.height, (dimAlpha << 24) | 0x050810);

        List<ConfigManager.ShortcutEntry> items = getPageItems();
        hoveredIndex = -1;

        if (items.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("No command set").formatted(Formatting.GRAY),
                    this.width / 2, this.height / 2 - 4, 0xAAAAAA);
        } else {
            int gridW = COLS * SLOT_SIZE + (COLS - 1) * GAP;
            int gridH = ROWS * SLOT_SIZE + (ROWS - 1) * GAP;
            int startX = (this.width - gridW) / 2;
            int startY = (this.height - gridH) / 2;

            for (int i = 0; i < items.size(); i++) {
                int col = i % COLS;
                int row = i / COLS;
                int sx = startX + col * (SLOT_SIZE + GAP);
                int sy = startY + row * (SLOT_SIZE + GAP);

                boolean hovered = mouseX >= sx && mouseX <= sx + SLOT_SIZE && mouseY >= sy && mouseY <= sy + SLOT_SIZE;
                if (hovered) hoveredIndex = i;

                int bg = hovered ? 0xCC555555 : 0xCC2B2B2B;
                int border = hovered ? 0xFFFFFFFF : 0xFF000000;
                context.fill(sx, sy, sx + SLOT_SIZE, sy + SLOT_SIZE, bg);
                drawBorder(context, sx, sy, SLOT_SIZE, SLOT_SIZE, border);

                ConfigManager.ShortcutEntry entry = items.get(i);
                context.drawItem(getIconStack(entry.iconItem), sx + 3, sy + 3);
            }
        }

        if (hoveredIndex != lastHoveredIndex && hoveredIndex != -1) {
            playClickSound();
        }
        lastHoveredIndex = hoveredIndex;

        if (hoveredIndex >= 0 && hoveredIndex < items.size()) {
            ConfigManager.ShortcutEntry h = items.get(hoveredIndex);
            List<Text> tip = new ArrayList<>();
            tip.add(Text.literal(h.label.isEmpty() ? "Command" : h.label).formatted(Formatting.WHITE, Formatting.BOLD));
            tip.add(Text.literal(h.command).formatted(Formatting.GRAY));
            if (h.hotkey != null && !h.hotkey.trim().isEmpty()) {
                tip.add(Text.literal("Hotkey: " + h.hotkey.trim().toUpperCase()).formatted(Formatting.YELLOW));
            }
            tip.add(Text.literal("Right-Click: Edit").formatted(Formatting.DARK_GRAY));
            context.drawTooltip(this.textRenderer, tip, mouseX, mouseY);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
