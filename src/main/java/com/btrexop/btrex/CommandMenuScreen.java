package com.btrexop.btrex;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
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

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CommandMenuScreen extends Screen {
    private static final int PER_PAGE = 8;
    private static final int DEADZONE_RADIUS = 32;

    private int page = 0;
    private int hoveredIndex = -1;
    private int lastHoveredIndex = -1;
    private long openTime = System.currentTimeMillis();
    private boolean savedHudHidden = false;

    // For sub-command wheel
    private ConfigManager.ShortcutEntry activeParent = null;

    // Animated glowing hover trail: sliceIndex -> glow alpha (0..1)
    private final Map<Integer, Float> hoverTrail = new HashMap<>();

    public CommandMenuScreen() {
        super(Text.literal("BT Command Macro"));
    }

    @Override
    protected void init() {
        openTime = System.currentTimeMillis();

        // Quick Toggle Hide HUD while open
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && ConfigManager.config.hideHudWhileOpen) {
            savedHudHidden = mc.options.hudHidden;
            mc.options.hudHidden = true;
        }

        // Small sleek bottom bar buttons
        int by = this.height - 26;
        int cx = this.width / 2;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Settings").formatted(Formatting.AQUA), b -> {
            if (this.client != null) this.client.setScreen(new CommandSettingsScreen(this, 0));
        }).dimensions(cx - 104, by, 64, 18).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal(ConfigManager.config.hideHudWhileOpen ? "HUD: OFF" : "HUD: ON")
                        .formatted(ConfigManager.config.hideHudWhileOpen ? Formatting.RED : Formatting.GREEN),
                b -> {
                    ConfigManager.config.hideHudWhileOpen = !ConfigManager.config.hideHudWhileOpen;
                    ConfigManager.save();
                    if (this.client != null) this.client.options.hudHidden = ConfigManager.config.hideHudWhileOpen;
                    b.setMessage(Text.literal(ConfigManager.config.hideHudWhileOpen ? "HUD: OFF" : "HUD: ON")
                            .formatted(ConfigManager.config.hideHudWhileOpen ? Formatting.RED : Formatting.GREEN));
                }).dimensions(cx - 32, by, 64, 18).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal(ConfigManager.config.soundEnabled ? "SFX: ON" : "SFX: OFF")
                        .formatted(ConfigManager.config.soundEnabled ? Formatting.YELLOW : Formatting.GRAY),
                b -> {
                    ConfigManager.config.soundEnabled = !ConfigManager.config.soundEnabled;
                    ConfigManager.save();
                    b.setMessage(Text.literal(ConfigManager.config.soundEnabled ? "SFX: ON" : "SFX: OFF")
                            .formatted(ConfigManager.config.soundEnabled ? Formatting.YELLOW : Formatting.GRAY));
                }).dimensions(cx + 40, by, 64, 18).build());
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
        // InvMove support: keep player walking/jumping while wheel is open
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.player != null && mc.getWindow() != null) {
            KeyBinding[] moveKeys = {
                    mc.options.forwardKey,
                    mc.options.backKey,
                    mc.options.leftKey,
                    mc.options.rightKey,
                    mc.options.jumpKey,
                    mc.options.sprintKey
            };
            for (KeyBinding kb : moveKeys) {
                int code = InputUtil.fromTranslationKey(kb.getBoundKeyTranslationKey()).getCode();
                if (code > 0) {
                    kb.setPressed(InputUtil.isKeyPressed(mc.getWindow(), code));
                }
            }
        }
    }

    private List<ConfigManager.ShortcutEntry> getCurrentList() {
        if (activeParent != null && activeParent.hasSubCommands()) {
            return activeParent.subCommands;
        }
        List<ConfigManager.ShortcutEntry> list = new ArrayList<>();
        for (ConfigManager.ShortcutEntry e : ConfigManager.shortcuts) {
            if (!e.isEmpty()) list.add(e);
        }
        return list;
    }

    private List<ConfigManager.ShortcutEntry> getPageItems() {
        List<ConfigManager.ShortcutEntry> all = getCurrentList();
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
            triggerSlice(items.get(hoveredIndex), shiftDown);
        } else {
            this.close();
        }
    }

    private void triggerSlice(ConfigManager.ShortcutEntry entry, boolean shiftDown) {
        if (entry == null) return;
        if (shiftDown && entry.hasSubCommands()) {
            activeParent = entry;
            page = 0;
            hoverTrail.clear();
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
            hoverTrail.clear();
            playClickSound();
        }
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;

        int cx = this.width / 2;
        int cy = this.height / 2;
        double dx = click.x() - cx;
        double dy = click.y() - cy;
        double dist = Math.sqrt(dx * dx + dy * dy);

        // Clicking center returns from sub-wheel or repeats last command
        if (dist <= DEADZONE_RADIUS) {
            if (activeParent != null) {
                activeParent = null;
                page = 0;
                playClickSound();
            } else if (!BTrexClient.lastCommand.isEmpty()) {
                this.close();
                BTrexClient.executeCommand(BTrexClient.lastCommand);
            }
            return true;
        }

        List<ConfigManager.ShortcutEntry> items = getPageItems();
        if (hoveredIndex >= 0 && hoveredIndex < items.size()) {
            if (click.button() == 1) { // Right-click opens settings for this slot
                int realIdx = ConfigManager.shortcuts.indexOf(items.get(hoveredIndex));
                if (this.client != null) {
                    this.client.setScreen(new CommandSettingsScreen(this, Math.max(0, realIdx)));
                }
                return true;
            }
            boolean shift = this.client != null && this.client.getWindow() != null &&
                    (InputUtil.isKeyPressed(this.client.getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT)
                            || InputUtil.isKeyPressed(this.client.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT));
            triggerSlice(items.get(hoveredIndex), shift);
            return true;
        }
        return false;
    }

    private void playClickSound() {
        if (ConfigManager.config.soundEnabled && this.client != null) {
            this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1.4f, 0.35f));
        }
    }

    private ItemStack getIconStack(String itemId) {
        if (itemId == null || itemId.isEmpty()) return new ItemStack(Items.PAPER);
        Identifier id = Identifier.tryParse(itemId.trim());
        if (id == null) return new ItemStack(Items.PAPER);
        Item item = Registries.ITEM.get(id);
        return item == Items.AIR ? new ItemStack(Items.PAPER) : new ItemStack(item);
    }

    private int getAccentColor(double timeSec) {
        if (ConfigManager.config.rgbBreathingBorder) {
            float hue = (float) ((timeSec * 0.25) % 1.0);
            int rgb = Color.HSBtoRGB(hue, 0.85f, 1.0f) & 0x00FFFFFF;
            return 0xFF000000 | rgb;
        }
        return 0xFF00E5FF;
    }

    private void drawBoxBorder(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int dimAlpha = (int) (Math.max(0f, Math.min(1f, ConfigManager.config.dimOpacity)) * 255);
        context.fill(0, 0, this.width, this.height, (dimAlpha << 24) | 0x050810);

        double timeSec = System.currentTimeMillis() / 1000.0;
        float openAnim = Math.min(1.0f, (System.currentTimeMillis() - openTime) / 110.0f);
        int radius = (int) (ConfigManager.config.wheelRadius * (0.75f + 0.25f * openAnim));
        int accent = getAccentColor(timeSec);

        int cx = this.width / 2;
        int cy = this.height / 2;

        // Breathing outer ring dots
        int ringDots = 36;
        for (int i = 0; i < ringDots; i++) {
            double a = (i / (double) ringDots) * Math.PI * 2;
            int rx = cx + (int) (Math.cos(a) * (radius + 26));
            int ry = cy + (int) (Math.sin(a) * (radius + 26));
            int dotCol = ConfigManager.config.rgbBreathingBorder
                    ? (0xAA000000 | (Color.HSBtoRGB((float) (((timeSec * 0.3) + i / (double) ringDots) % 1.0), 0.9f, 1.0f) & 0x00FFFFFF))
                    : 0xAA00E5FF;
            context.fill(rx - 1, ry - 1, rx + 1, ry + 1, dotCol);
        }

        // Calculate hovered slice from mouse angle
        List<ConfigManager.ShortcutEntry> items = getPageItems();
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        double dist = Math.sqrt(dx * dx + dy * dy);

        hoveredIndex = -1;
        if (dist > DEADZONE_RADIUS && !items.isEmpty()) {
            double angle = Math.atan2(dy, dx) + Math.PI / 2.0;
            if (angle < 0) angle += Math.PI * 2.0;
            double step = (Math.PI * 2.0) / items.size();
            hoveredIndex = (int) (angle / step) % items.size();
        }

        if (hoveredIndex != lastHoveredIndex && hoveredIndex != -1) {
            playClickSound();
        }
        lastHoveredIndex = hoveredIndex;

        // Update animated glowing hover trail
        if (ConfigManager.config.hoverTrail) {
            for (int i = 0; i < items.size(); i++) {
                float cur = hoverTrail.getOrDefault(i, 0f);
                if (i == hoveredIndex) {
                    hoverTrail.put(i, 1.0f);
                } else {
                    hoverTrail.put(i, Math.max(0f, cur - delta * 0.08f));
                }
            }
        }

        // Render wheel nodes
        for (int i = 0; i < items.size(); i++) {
            ConfigManager.ShortcutEntry entry = items.get(i);
            double angle = (i / (double) items.size()) * Math.PI * 2.0 - Math.PI / 2.0;
            int sx = cx + (int) (Math.cos(angle) * radius);
            int sy = cy + (int) (Math.sin(angle) * radius);

            float trail = ConfigManager.config.hoverTrail ? hoverTrail.getOrDefault(i, 0f) : (i == hoveredIndex ? 1f : 0f);
            int boxSize = (i == hoveredIndex) ? 34 : 30;
            int bx = sx - boxSize / 2;
            int by = sy - boxSize / 2;

            // Background with glowing trail fade
            int trailAlpha = (int) (0x99 + trail * 0x55);
            int bg = (i == hoveredIndex) ? 0xEE103A5C : ((trailAlpha << 24) | 0x0A1220);
            context.fill(bx, by, bx + boxSize, by + boxSize, bg);

            // Border glows bright with trail / RGB
            int borderCol = (i == hoveredIndex || trail > 0.2f) ? accent : 0xFF284266;
            drawBoxBorder(context, bx, by, boxSize, boxSize, borderCol);

            // Item icon
            context.drawItem(getIconStack(entry.iconItem), sx - 8, sy - 8);

            // Small hotkey badge
            if (entry.hotkey != null && !entry.hotkey.trim().isEmpty()) {
                String k = entry.hotkey.trim().toUpperCase();
                context.drawTextWithShadow(this.textRenderer, k, bx + 2, by + 2, 0xFFFFD54F);
            }

            // Sub-command indicator dot
            if (entry.hasSubCommands()) {
                context.drawTextWithShadow(this.textRenderer, "+", bx + boxSize - 7, by + 2, 0xFF00E5FF);
            }
        }

        // Center circle (BTREX / Custom label / Back indicator)
        int centerBox = 56;
        context.fill(cx - centerBox / 2, cy - centerBox / 2, cx + centerBox / 2, cy + centerBox / 2, 0xEE080D16);
        drawBoxBorder(context, cx - centerBox / 2, cy - centerBox / 2, centerBox, centerBox, accent);

        String centerText = activeParent != null ? "BACK" : ConfigManager.config.centerLabel;
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal(centerText).formatted(Formatting.AQUA, Formatting.BOLD), cx, cy - 4, accent);

        // Tooltip for hovered command
        if (hoveredIndex >= 0 && hoveredIndex < items.size()) {
            ConfigManager.ShortcutEntry h = items.get(hoveredIndex);
            List<Text> tip = new ArrayList<>();
            tip.add(Text.literal(h.label.isEmpty() ? "Command" : h.label).formatted(Formatting.AQUA, Formatting.BOLD));
            tip.add(Text.literal(h.command).formatted(Formatting.WHITE));
            if (h.hasSubCommands()) {
                tip.add(Text.literal("Shift + Select: Open Sub-Wheel").formatted(Formatting.YELLOW));
            } else {
                tip.add(Text.literal("Shift + Select: Edit in Chat").formatted(Formatting.GREEN));
            }
            tip.add(Text.literal("Right-Click: Edit Slot").formatted(Formatting.DARK_GRAY));
            context.drawTooltip(this.textRenderer, tip, mouseX, mouseY);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
