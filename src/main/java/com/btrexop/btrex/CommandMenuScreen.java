package com.btrexop.btrex;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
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

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CommandMenuScreen extends Screen {
    private static final int PER_PAGE = 10;
    private static final int DEADZONE_RADIUS = 38;

    private static final Identifier WHEEL_BASE = Identifier.of("btrex", "textures/gui/wheel_base.png");
    private static final Identifier WHEEL_CENTER = Identifier.of("btrex", "textures/gui/wheel_center.png");
    private static final Identifier WHEEL_GLOW = Identifier.of("btrex", "textures/gui/wheel_glow.png");

    private final boolean openedByHold;
    private int page = 0;
    private int hoveredIndex = -1;
    private int lastHoveredIndex = -1;
    private long openTime = System.currentTimeMillis();
    private boolean savedHudHidden = false;

    private ConfigManager.ShortcutEntry activeParent = null;
    private final Map<Integer, Float> hoverTrail = new HashMap<>();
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
        openTime = System.currentTimeMillis();

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && ConfigManager.config.hideHudWhileOpen) {
            savedHudHidden = mc.options.hudHidden;
            mc.options.hudHidden = true;
        }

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
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.player != null && mc.getWindow() != null) {
            KeyBinding[] moveKeys = {
                    mc.options.forwardKey, mc.options.backKey, mc.options.leftKey,
                    mc.options.rightKey, mc.options.jumpKey, mc.options.sprintKey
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
        if (activeParent != null && activeParent.hasSubCommands()) return activeParent.subCommands;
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
            triggerSlice(items.get(hoveredIndex), shift);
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

    private int getAccentColor(double timeSec) {
        if (ConfigManager.config.rgbBreathingBorder) {
            float hue = (float) ((timeSec * 0.22) % 1.0);
            int rgb = Color.HSBtoRGB(hue, 0.85f, 1.0f) & 0x00FFFFFF;
            return 0xFF000000 | rgb;
        }
        return 0xFF00E5FF;
    }

    private boolean hasResource(Identifier id) {
        return this.client != null && this.client.getResourceManager().getResource(id).isPresent();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int dimAlpha = (int) (Math.max(0f, Math.min(1f, ConfigManager.config.dimOpacity)) * 255);
        context.fill(0, 0, this.width, this.height, (dimAlpha << 24) | 0x050810);

        double timeSec = System.currentTimeMillis() / 1000.0;
        float openAnim = Math.min(1.0f, (System.currentTimeMillis() - openTime) / 80.0f);
        int wheelSize = (int) ((ConfigManager.config.wheelRadius * 2 + 88) * (0.9f + 0.1f * openAnim));
        int cx = this.width / 2;
        int cy = this.height / 2;
        int accent = getAccentColor(timeSec);

        int wx = cx - wheelSize / 2;
        int wy = cy - wheelSize / 2;

        if (hasResource(WHEEL_BASE)) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, WHEEL_BASE, wx, wy, 0f, 0f, wheelSize, wheelSize, wheelSize, wheelSize);
        } else {
            context.fill(wx + 16, wy + 16, wx + wheelSize - 16, wy + wheelSize - 16, 0xCC0A1320);
        }

        List<ConfigManager.ShortcutEntry> items = getPageItems();
        int count = Math.max(1, items.size());
        double step = (Math.PI * 2.0) / count;

        double dx = mouseX - cx;
        double dy = mouseY - cy;
        double dist = Math.sqrt(dx * dx + dy * dy);
        hoveredIndex = -1;
        if (dist > DEADZONE_RADIUS && !items.isEmpty()) {
            double angle = Math.atan2(dy, dx) + Math.PI / 2.0;
            if (angle < 0) angle += Math.PI * 2.0;
            hoveredIndex = (int) (angle / step) % count;
        }

        if (hoveredIndex != lastHoveredIndex && hoveredIndex != -1) {
            playClickSound();
        }
        lastHoveredIndex = hoveredIndex;

        if (ConfigManager.config.hoverTrail) {
            for (int i = 0; i < items.size(); i++) {
                float cur = hoverTrail.getOrDefault(i, 0f);
                hoverTrail.put(i, i == hoveredIndex ? 1.0f : Math.max(0f, cur - delta * 0.08f));
            }
        }

        if (hoveredIndex >= 0 && hasResource(WHEEL_GLOW)) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, WHEEL_GLOW, wx, wy, 0f, 0f, wheelSize, wheelSize, wheelSize, wheelSize);
        }

        int iconR = (int) (wheelSize * 0.34f);
        int badgeR = (int) (wheelSize * 0.46f);
        for (int i = 0; i < items.size(); i++) {
            ConfigManager.ShortcutEntry entry = items.get(i);
            double angle = i * step - Math.PI / 2.0;
            int ix = cx + (int) (Math.cos(angle) * iconR);
            int iy = cy + (int) (Math.sin(angle) * iconR);

            if (i == hoveredIndex) {
                context.fill(ix - 12, iy - 12, ix + 12, iy + 12, 0x4400E5FF);
            }
            context.drawItem(getIconStack(entry.iconItem), ix - 8, iy - 8);

            if (entry.hotkey != null && !entry.hotkey.trim().isEmpty()) {
                String k = entry.hotkey.trim().toUpperCase();
                int bx = cx + (int) (Math.cos(angle) * badgeR);
                int by = cy + (int) (Math.sin(angle) * badgeR);
                int bw = Math.max(12, this.textRenderer.getWidth(k) + 6);
                context.fill(bx - bw / 2, by - 6, bx + bw / 2, by + 6, 0xE60B1320);
                context.drawCenteredTextWithShadow(this.textRenderer, k, bx, by - 4, 0xFFD54F);
            }
        }

        int centerSize = (int) (wheelSize * 0.28f);
        if (hasResource(WHEEL_CENTER)) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, WHEEL_CENTER,
                    cx - centerSize / 2, cy - centerSize / 2, 0f, 0f, centerSize, centerSize, centerSize, centerSize);
        } else {
            context.fill(cx - DEADZONE_RADIUS, cy - DEADZONE_RADIUS, cx + DEADZONE_RADIUS, cy + DEADZONE_RADIUS, 0xEE070E18);
        }

        if (activeParent != null) {
            context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("BACK").formatted(Formatting.AQUA, Formatting.BOLD), cx, cy + 16, accent);
        }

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
