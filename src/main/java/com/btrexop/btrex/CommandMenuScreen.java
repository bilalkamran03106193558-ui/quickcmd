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
    private static final int SLOT_SIZE = 24;
    private static final int GAP = 2;

    // Side scrollable vertical lists
    private static final int SIDE_W = 104;
    private static final int SIDE_ROW_H = 20;
    private static final int SIDE_VISIBLE = 8;

    private final boolean openedByHold;
    private int page = 0;
    private int sideScrollLeft = 0;
    private int sideScrollRight = 0;
    private int hoveredCenter = -1;
    private int hoveredLeft = -1;
    private int hoveredRight = -1;
    private int lastHoverKey = -1;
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

        int cx = this.width / 2;
        int by = this.height - 28;

        // Bottom row: Login button + Settings button
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Login"), b -> {
            String pass = "";
            for (ConfigManager.ShortcutEntry e : ConfigManager.shortcuts) {
                if (e != null && e.command != null && e.command.trim().toLowerCase().startsWith("/login")) {
                    pass = e.command.trim();
                    break;
                }
            }
            if (!pass.isEmpty()) {
                this.close();
                if (pass.equalsIgnoreCase("/login")) {
                    BTrexClient.openChatWithCommand("/login ");
                } else {
                    BTrexClient.executeCommand(pass);
                }
            } else {
                this.close();
                BTrexClient.openChatWithCommand("/login ");
            }
        }).dimensions(cx - 94, by, 88, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Settings"), b -> {
            if (this.client != null) this.client.setScreen(new CommandSettingsScreen(this, 0));
        }).dimensions(cx + 6, by, 88, 20).build());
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

    private List<ConfigManager.ShortcutEntry> getSavedList() {
        if (activeParent != null && activeParent.hasSubCommands()) return activeParent.subCommands;
        List<ConfigManager.ShortcutEntry> list = new ArrayList<>();
        for (ConfigManager.ShortcutEntry e : ConfigManager.shortcuts) {
            if (e != null && !e.isEmpty()) list.add(e);
        }
        return list;
    }

    private List<ConfigManager.ShortcutEntry> getPageItems(List<ConfigManager.ShortcutEntry> all) {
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
        List<ConfigManager.ShortcutEntry> items = getPageItems(getSavedList());
        if (hoveredCenter >= 0 && hoveredCenter < items.size()) {
            triggerSlot(items.get(hoveredCenter), shiftDown);
        } else {
            this.close();
        }
    }

    private void triggerSlot(ConfigManager.ShortcutEntry entry, boolean typeInChatOnly) {
        if (entry == null || entry.command == null) return;
        String cmd = entry.command.trim();
        // Shift+Right-Click OR command ending with space (like "/ah sell ") types in chat without Enter
        if (typeInChatOnly || entry.command.endsWith(" ")) {
            this.close();
            BTrexClient.openChatWithCommand(entry.command);
        } else {
            this.close();
            BTrexClient.executeCommand(cmd);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int dir = verticalAmount > 0 ? -1 : 1;
        List<ConfigManager.ShortcutEntry> all = getSavedList();
        int leftX = 10;
        int rightX = this.width - SIDE_W - 10;

        if (mouseX >= leftX && mouseX <= leftX + SIDE_W) {
            int max = Math.max(0, all.size() - SIDE_VISIBLE);
            sideScrollLeft = Math.max(0, Math.min(max, sideScrollLeft + dir));
            playClickSound();
            return true;
        } else if (mouseX >= rightX && mouseX <= rightX + SIDE_W) {
            int max = Math.max(0, all.size() - SIDE_VISIBLE);
            sideScrollRight = Math.max(0, Math.min(max, sideScrollRight + dir));
            playClickSound();
            return true;
        }

        int totalPages = Math.max(1, (int) Math.ceil(all.size() / (double) PER_PAGE));
        if (totalPages > 1) {
            page = (page + dir + totalPages) % totalPages;
            playClickSound();
        }
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;

        List<ConfigManager.ShortcutEntry> all = getSavedList();
        List<ConfigManager.ShortcutEntry> centerItems = getPageItems(all);

        ConfigManager.ShortcutEntry clicked = null;
        if (hoveredCenter >= 0 && hoveredCenter < centerItems.size()) {
            clicked = centerItems.get(hoveredCenter);
        } else if (hoveredLeft >= 0 && hoveredLeft < all.size()) {
            clicked = all.get(hoveredLeft);
        } else if (hoveredRight >= 0 && hoveredRight < all.size()) {
            clicked = all.get(hoveredRight);
        }

        if (clicked != null) {
            boolean rightClick = click.button() == 1;
            boolean shiftDown = this.client != null && this.client.getWindow() != null &&
                    (InputUtil.isKeyPressed(this.client.getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT)
                            || InputUtil.isKeyPressed(this.client.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT));

            if (rightClick && shiftDown) {
                // Shift + Right-Click: type command in chat without pressing Enter
                this.close();
                BTrexClient.openChatWithCommand(clicked.command);
            } else if (rightClick) {
                // Right-Click: open settings for that exact slot
                int realIdx = ConfigManager.shortcuts.indexOf(clicked);
                if (this.client != null) {
                    this.client.setScreen(new CommandSettingsScreen(this, Math.max(0, realIdx)));
                }
            } else {
                // Left-Click: run command immediately (or type in chat if it ends with space like "/ah sell ")
                triggerSlot(clicked, false);
            }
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

        List<ConfigManager.ShortcutEntry> all = getSavedList();
        List<ConfigManager.ShortcutEntry> centerItems = getPageItems(all);

        hoveredCenter = -1;
        hoveredLeft = -1;
        hoveredRight = -1;

        ConfigManager.ShortcutEntry tooltipEntry = null;

        // 1. Center chest-style buttons (only saved commands)
        if (centerItems.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("No command set").formatted(Formatting.GRAY),
                    this.width / 2, this.height / 2 - 4, 0xFFCCCCCC);
        } else {
            int gridW = COLS * SLOT_SIZE + (COLS - 1) * GAP;
            int gridH = ROWS * SLOT_SIZE + (ROWS - 1) * GAP;
            int startX = (this.width - gridW) / 2;
            int startY = (this.height - gridH) / 2;

            for (int i = 0; i < centerItems.size(); i++) {
                int col = i % COLS;
                int row = i / COLS;
                int sx = startX + col * (SLOT_SIZE + GAP);
                int sy = startY + row * (SLOT_SIZE + GAP);

                boolean hovered = mouseX >= sx && mouseX <= sx + SLOT_SIZE && mouseY >= sy && mouseY <= sy + SLOT_SIZE;
                if (hovered) {
                    hoveredCenter = i;
                    tooltipEntry = centerItems.get(i);
                }

                context.fill(sx, sy, sx + SLOT_SIZE, sy + SLOT_SIZE, hovered ? 0xDD555555 : 0xCC2B2B2B);
                drawBorder(context, sx, sy, SLOT_SIZE, SLOT_SIZE, hovered ? 0xFFFFFFFF : 0xFF000000);

                ConfigManager.ShortcutEntry entry = centerItems.get(i);
                context.drawItem(getIconStack(entry.iconItem), sx + 4, sy + 4);
            }
        }

        // 2. Left & Right scrollable vertical sidebars (shows icon + command text)
        if (!all.isEmpty() && this.width >= 480) {
            int sideStartY = Math.max(16, (this.height - (SIDE_VISIBLE * (SIDE_ROW_H + 2))) / 2);
            int leftX = 10;
            int rightX = this.width - SIDE_W - 10;

            for (int i = 0; i < SIDE_VISIBLE; i++) {
                int idxL = sideScrollLeft + i;
                if (idxL < all.size()) {
                    ConfigManager.ShortcutEntry e = all.get(idxL);
                    int sy = sideStartY + i * (SIDE_ROW_H + 2);
                    boolean hov = mouseX >= leftX && mouseX <= leftX + SIDE_W && mouseY >= sy && mouseY <= sy + SIDE_ROW_H;
                    if (hov) {
                        hoveredLeft = idxL;
                        tooltipEntry = e;
                    }
                    context.fill(leftX, sy, leftX + SIDE_W, sy + SIDE_ROW_H, hov ? 0xDD4B4B4B : 0xCC262626);
                    drawBorder(context, leftX, sy, SIDE_W, SIDE_ROW_H, hov ? 0xFFFFFFFF : 0xFF000000);
                    context.drawItem(getIconStack(e.iconItem), leftX + 2, sy + 2);
                    String txt = this.textRenderer.trimToWidth(e.label.isEmpty() ? e.command : e.label, SIDE_W - 24);
                    context.drawTextWithShadow(this.textRenderer, txt, leftX + 21, sy + 6, 0xFFFFFFFF);
                }

                int idxR = sideScrollRight + i;
                if (idxR < all.size()) {
                    ConfigManager.ShortcutEntry e = all.get(idxR);
                    int sy = sideStartY + i * (SIDE_ROW_H + 2);
                    boolean hov = mouseX >= rightX && mouseX <= rightX + SIDE_W && mouseY >= sy && mouseY <= sy + SIDE_ROW_H;
                    if (hov) {
                        hoveredRight = idxR;
                        tooltipEntry = e;
                    }
                    context.fill(rightX, sy, rightX + SIDE_W, sy + SIDE_ROW_H, hov ? 0xDD4B4B4B : 0xCC262626);
                    drawBorder(context, rightX, sy, SIDE_W, SIDE_ROW_H, hov ? 0xFFFFFFFF : 0xFF000000);
                    context.drawItem(getIconStack(e.iconItem), rightX + 2, sy + 2);
                    String txt = this.textRenderer.trimToWidth(e.command, SIDE_W - 24);
                    context.drawTextWithShadow(this.textRenderer, txt, rightX + 21, sy + 6, 0xFFDDDDDD);
                }
            }
        }

        int hoverKey = (hoveredCenter * 1000) + (hoveredLeft * 10) + hoveredRight;
        if (hoverKey != lastHoverKey && tooltipEntry != null) {
            playClickSound();
        }
        lastHoverKey = hoverKey;

        // Draw bottom Login & Settings buttons
        super.render(context, mouseX, mouseY, delta);

        // Draw center hotkey badges ON TOP so they are never hidden
        if (!centerItems.isEmpty()) {
            int gridW = COLS * SLOT_SIZE + (COLS - 1) * GAP;
            int gridH = ROWS * SLOT_SIZE + (ROWS - 1) * GAP;
            int startX = (this.width - gridW) / 2;
            int startY = (this.height - gridH) / 2;

            for (int i = 0; i < centerItems.size(); i++) {
                ConfigManager.ShortcutEntry e = centerItems.get(i);
                if (e.hotkey != null && !e.hotkey.trim().isEmpty()) {
                    int col = i % COLS;
                    int row = i / COLS;
                    int sx = startX + col * (SLOT_SIZE + GAP);
                    int sy = startY + row * (SLOT_SIZE + GAP);
                    String k = e.hotkey.trim().toUpperCase();
                    int kw = this.textRenderer.getWidth(k);
                    context.drawTextWithShadow(this.textRenderer, k, sx + SLOT_SIZE - kw - 2, sy + SLOT_SIZE - 9, 0xFFFFD54F);
                }
            }
        }

        if (tooltipEntry != null) {
            List<Text> tip = new ArrayList<>();
            tip.add(Text.literal(tooltipEntry.label.isEmpty() ? "Command" : tooltipEntry.label).formatted(Formatting.WHITE, Formatting.BOLD));
            tip.add(Text.literal(tooltipEntry.command).formatted(Formatting.GRAY));
            if (tooltipEntry.hotkey != null && !tooltipEntry.hotkey.trim().isEmpty()) {
                tip.add(Text.literal("Key: " + tooltipEntry.hotkey.trim().toUpperCase()).formatted(Formatting.YELLOW));
            }
            tip.add(Text.literal("Left: Run | Right: Settings | Shift+Right: Chat").formatted(Formatting.DARK_GRAY));
            context.drawTooltip(this.textRenderer, tip, mouseX, mouseY);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
