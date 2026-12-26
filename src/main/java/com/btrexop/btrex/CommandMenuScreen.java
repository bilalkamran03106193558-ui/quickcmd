package com.btrexop.btrex;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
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

    private static final int SIDE_W = 104;
    private static final int SIDE_ROW_H = 20;
    private static final int SIDE_VISIBLE = 7;

    private final boolean openedByHold;
    private int page = 0;
    private int sideScrollLeft = 0;
    private int sideScrollRight = 0;
    private int hoveredCenter = -1;
    private int hoveredLeft = -1;
    private int hoveredRight = -1;
    private int lastHoverKey = -1;
    private boolean savedHudHidden = false;

    // Move Mode state (toggle with M or the Move button)
    private boolean moveMode = false;
    private boolean moveKeyWasDown = false;
    private ConfigManager.ShortcutEntry movingEntry = null;
    private String movingTargetSection = null;

    private boolean loginModalOpen = false;
    private TextFieldWidget loginPassField;
    private TextFieldWidget loginKeyField;

    private final Map<String, ItemStack> iconCache = new HashMap<>();

    public CommandMenuScreen() {
        this(false);
    }

    public CommandMenuScreen(boolean openedByHold) {
        super(Text.literal("BT Command Macro"));
        this.openedByHold = openedByHold;
    }

    private void addCommandInSection(String section) {
        ConfigManager.ShortcutEntry entry = new ConfigManager.ShortcutEntry("New", "/spawn", "minecraft:emerald", "", section);
        ConfigManager.shortcuts.add(entry);
        ConfigManager.save();
        int idx = ConfigManager.shortcuts.size() - 1;
        if (this.client != null) {
            this.client.setScreen(new CommandSettingsScreen(this, idx));
        }
    }

    private void toggleMoveMode() {
        moveMode = !moveMode;
        if (!moveMode) {
            movingEntry = null;
            movingTargetSection = null;
        }
        playClickSound();
    }

    private void moveEntryTo(ConfigManager.ShortcutEntry dragged, ConfigManager.ShortcutEntry target, String targetSection) {
        if (dragged == null || !ConfigManager.shortcuts.contains(dragged)) return;
        dragged.section = targetSection;
        ConfigManager.shortcuts.remove(dragged);

        if (target != null && ConfigManager.shortcuts.contains(target)) {
            int destIdx = ConfigManager.shortcuts.indexOf(target);
            ConfigManager.shortcuts.add(destIdx, dragged);
        } else {
            ConfigManager.shortcuts.add(dragged);
        }
        ConfigManager.save();
        playClickSound();
    }

    private void openLoginModal() {
        loginModalOpen = true;
        int px = (this.width - 220) / 2;
        int py = (this.height - 130) / 2;

        if (loginPassField != null) this.remove(loginPassField);
        if (loginKeyField != null) this.remove(loginKeyField);

        loginPassField = new TextFieldWidget(this.textRenderer, px + 14, py + 36, 192, 18, Text.literal("Password"));
        loginPassField.setMaxLength(64);
        loginPassField.setText(ConfigManager.config.loginPassword != null ? ConfigManager.config.loginPassword : "");
        this.addDrawableChild(loginPassField);

        loginKeyField = new TextFieldWidget(this.textRenderer, px + 14, py + 72, 192, 18, Text.literal("Hotkey"));
        loginKeyField.setMaxLength(8);
        loginKeyField.setText(ConfigManager.config.loginHotkey != null ? ConfigManager.config.loginHotkey : ".");
        this.addDrawableChild(loginKeyField);
    }

    private void closeLoginModal() {
        loginModalOpen = false;
        if (loginPassField != null) {
            this.remove(loginPassField);
            loginPassField = null;
        }
        if (loginKeyField != null) {
            this.remove(loginKeyField);
            loginKeyField = null;
        }
    }

    @Override
    protected void init() {
        closeLoginModal();

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && ConfigManager.config.hideHudWhileOpen) {
            savedHudHidden = mc.options.hudHidden;
            mc.options.hudHidden = true;
        }

        int cx = this.width / 2;
        int by = this.height - 28;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Login"), b -> {
            String pass = ConfigManager.config.loginPassword;
            if (pass != null && !pass.trim().isEmpty()) {
                this.close();
                BTrexClient.executeCommand("/login " + pass.trim());
            } else {
                openLoginModal();
            }
        }).dimensions(cx - 156, by, 68, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Add"), b -> addCommandInSection("center"))
                .dimensions(cx - 84, by, 64, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Move"), b -> toggleMoveMode())
                .dimensions(cx - 16, by, 64, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Settings"), b -> {
            if (this.client != null) this.client.setScreen(new CommandSettingsScreen(this, 0));
        }).dimensions(cx + 52, by, 76, 20).build());

        if (this.width >= 480) {
            int sideStartY = Math.max(16, (this.height - (SIDE_VISIBLE * (SIDE_ROW_H + 2) + 22)) / 2);
            int sideAddY = sideStartY + SIDE_VISIBLE * (SIDE_ROW_H + 2) + 2;

            this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Add Left"), b -> addCommandInSection("left"))
                    .dimensions(10, sideAddY, SIDE_W, 18).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Add Right"), b -> addCommandInSection("right"))
                    .dimensions(this.width - SIDE_W - 10, sideAddY, SIDE_W, 18).build());
        }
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

            if (!loginModalOpen) {
                boolean mDown = InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_M);
                if (mDown && !moveKeyWasDown) {
                    toggleMoveMode();
                }
                moveKeyWasDown = mDown;

                if (moveMode && movingEntry != null && InputUtil.isKeyPressed(mc.getWindow(), GLFW.GLFW_KEY_ESCAPE)) {
                    movingEntry = null;
                    movingTargetSection = null;
                }
            }
        }
    }

    private List<ConfigManager.ShortcutEntry> getBySection(String section) {
        List<ConfigManager.ShortcutEntry> list = new ArrayList<>();
        for (ConfigManager.ShortcutEntry e : ConfigManager.shortcuts) {
            if (e == null || e.isEmpty()) continue;
            String sec = (e.section == null || e.section.isEmpty()) ? "center" : e.section.toLowerCase();
            if (sec.equals(section)) list.add(e);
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
        if (loginModalOpen || moveMode) return;
        List<ConfigManager.ShortcutEntry> items = getPageItems(getBySection("center"));
        if (hoveredCenter >= 0 && hoveredCenter < items.size()) {
            triggerSlot(items.get(hoveredCenter), shiftDown);
        } else {
            this.close();
        }
    }

    private void triggerSlot(ConfigManager.ShortcutEntry entry, boolean typeInChatOnly) {
        if (entry == null || entry.command == null) return;
        String cmd = entry.command.trim();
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
        if (loginModalOpen) return true;
        int dir = verticalAmount > 0 ? -1 : 1;
        int leftX = 10;
        int rightX = this.width - SIDE_W - 10;

        if (mouseX >= leftX && mouseX <= leftX + SIDE_W) {
            List<ConfigManager.ShortcutEntry> leftList = getBySection("left");
            int max = Math.max(0, leftList.size() - SIDE_VISIBLE);
            sideScrollLeft = Math.max(0, Math.min(max, sideScrollLeft + dir));
            playClickSound();
            return true;
        } else if (mouseX >= rightX && mouseX <= rightX + SIDE_W) {
            List<ConfigManager.ShortcutEntry> rightList = getBySection("right");
            int max = Math.max(0, rightList.size() - SIDE_VISIBLE);
            sideScrollRight = Math.max(0, Math.min(max, sideScrollRight + dir));
            playClickSound();
            return true;
        }

        List<ConfigManager.ShortcutEntry> centerList = getBySection("center");
        int totalPages = Math.max(1, (int) Math.ceil(centerList.size() / (double) PER_PAGE));
        if (totalPages > 1) {
            page = (page + dir + totalPages) % totalPages;
            playClickSound();
        }
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int cx = this.width / 2;
        int by = this.height - 28;

        if (loginModalOpen) {
            int px = (this.width - 220) / 2;
            int py = (this.height - 130) / 2;
            double mx = click.x();
            double my = click.y();

            if (click.button() == 0 && my >= py + 100 && my <= py + 120) {
                if (mx >= px + 14 && mx <= px + 108) {
                    String p = loginPassField != null ? loginPassField.getText().trim() : "";
                    String k = loginKeyField != null ? loginKeyField.getText().trim() : ".";
                    ConfigManager.config.loginPassword = p;
                    ConfigManager.config.loginHotkey = k.isEmpty() ? "." : k;
                    ConfigManager.save();
                    closeLoginModal();
                    this.close();
                    if (!p.isEmpty()) BTrexClient.executeCommand("/login " + p);
                    return true;
                } else if (mx >= px + 112 && mx <= px + 206) {
                    closeLoginModal();
                    return true;
                }
            }
            return super.mouseClicked(click, doubled);
        }

        if (click.button() == 1 && click.x() >= cx - 156 && click.x() <= cx - 88 && click.y() >= by && click.y() <= by + 20) {
            openLoginModal();
            return true;
        }

        if (super.mouseClicked(click, doubled)) return true;

        List<ConfigManager.ShortcutEntry> centerItems = getPageItems(getBySection("center"));
        List<ConfigManager.ShortcutEntry> leftItems = getBySection("left");
        List<ConfigManager.ShortcutEntry> rightItems = getBySection("right");

        ConfigManager.ShortcutEntry clicked = null;
        String clickedSection = null;
        if (hoveredCenter >= 0 && hoveredCenter < centerItems.size()) {
            clicked = centerItems.get(hoveredCenter);
            clickedSection = "center";
        } else if (hoveredLeft >= 0 && hoveredLeft < leftItems.size()) {
            clicked = leftItems.get(hoveredLeft);
            clickedSection = "left";
        } else if (hoveredRight >= 0 && hoveredRight < rightItems.size()) {
            clicked = rightItems.get(hoveredRight);
            clickedSection = "right";
        }

        if (moveMode && click.button() == 0) {
            if (movingEntry == null) {
                if (clicked != null) {
                    movingEntry = clicked;
                    movingTargetSection = clickedSection;
                    playClickSound();
                }
                return true;
            } else {
                moveEntryTo(movingEntry, clicked, clickedSection != null ? clickedSection : movingTargetSection);
                movingEntry = null;
                movingTargetSection = null;
                return true;
            }
        }

        if (clicked != null) {
            boolean rightClick = click.button() == 1;
            boolean shiftDown = this.client != null && this.client.getWindow() != null &&
                    (InputUtil.isKeyPressed(this.client.getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT)
                            || InputUtil.isKeyPressed(this.client.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT));

            if (rightClick && shiftDown) {
                this.close();
                BTrexClient.openChatWithCommand(clicked.command);
            } else if (rightClick) {
                int realIdx = ConfigManager.shortcuts.indexOf(clicked);
                if (this.client != null) {
                    this.client.setScreen(new CommandSettingsScreen(this, Math.max(0, realIdx)));
                }
            } else {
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

        List<ConfigManager.ShortcutEntry> centerAll = getBySection("center");
        List<ConfigManager.ShortcutEntry> centerItems = getPageItems(centerAll);
        List<ConfigManager.ShortcutEntry> leftItems = getBySection("left");
        List<ConfigManager.ShortcutEntry> rightItems = getBySection("right");

        hoveredCenter = -1;
        hoveredLeft = -1;
        hoveredRight = -1;
        ConfigManager.ShortcutEntry tooltipEntry = null;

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
                ConfigManager.ShortcutEntry entry = centerItems.get(i);
                int col = i % COLS;
                int row = i / COLS;
                int sx = startX + col * (SLOT_SIZE + GAP);
                int sy = startY + row * (SLOT_SIZE + GAP);

                boolean hovered = !loginModalOpen && mouseX >= sx && mouseX <= sx + SLOT_SIZE && mouseY >= sy && mouseY <= sy + SLOT_SIZE;
                if (hovered) {
                    hoveredCenter = i;
                    tooltipEntry = entry;
                }

                boolean isMoving = entry == movingEntry;
                int bg = isMoving ? 0xDD2E6F95 : (hovered ? 0xDD555555 : 0xCC2B2B2B);
                int border = isMoving ? 0xFF00E5FF : (hovered ? 0xFFFFFFFF : 0xFF000000);
                context.fill(sx, sy, sx + SLOT_SIZE, sy + SLOT_SIZE, bg);
                drawBorder(context, sx, sy, SLOT_SIZE, SLOT_SIZE, border);
                context.drawItem(getIconStack(entry.iconItem), sx + 4, sy + 4);
            }
        }

        if (this.width >= 480) {
            int sideStartY = Math.max(16, (this.height - (SIDE_VISIBLE * (SIDE_ROW_H + 2) + 22)) / 2);
            int leftX = 10;
            int rightX = this.width - SIDE_W - 10;

            for (int i = 0; i < SIDE_VISIBLE; i++) {
                int idxL = sideScrollLeft + i;
                if (idxL < leftItems.size()) {
                    ConfigManager.ShortcutEntry e = leftItems.get(idxL);
                    int sy = sideStartY + i * (SIDE_ROW_H + 2);
                    boolean hov = !loginModalOpen && mouseX >= leftX && mouseX <= leftX + SIDE_W && mouseY >= sy && mouseY <= sy + SIDE_ROW_H;
                    if (hov) {
                        hoveredLeft = idxL;
                        tooltipEntry = e;
                    }
                    boolean isMoving = e == movingEntry;
                    context.fill(leftX, sy, leftX + SIDE_W, sy + SIDE_ROW_H, isMoving ? 0xDD2E6F95 : (hov ? 0xDD4B4B4B : 0xCC262626));
                    drawBorder(context, leftX, sy, SIDE_W, SIDE_ROW_H, isMoving ? 0xFF00E5FF : (hov ? 0xFFFFFFFF : 0xFF000000));
                    context.drawItem(getIconStack(e.iconItem), leftX + 2, sy + 2);
                    String txt = this.textRenderer.trimToWidth(e.label.isEmpty() ? e.command : e.label, SIDE_W - 24);
                    context.drawTextWithShadow(this.textRenderer, txt, leftX + 21, sy + 6, 0xFFFFFFFF);
                }

                int idxR = sideScrollRight + i;
                if (idxR < rightItems.size()) {
                    ConfigManager.ShortcutEntry e = rightItems.get(idxR);
                    int sy = sideStartY + i * (SIDE_ROW_H + 2);
                    boolean hov = !loginModalOpen && mouseX >= rightX && mouseX <= rightX + SIDE_W && mouseY >= sy && mouseY <= sy + SIDE_ROW_H;
                    if (hov) {
                        hoveredRight = idxR;
                        tooltipEntry = e;
                    }
                    boolean isMoving = e == movingEntry;
                    context.fill(rightX, sy, rightX + SIDE_W, sy + SIDE_ROW_H, isMoving ? 0xDD2E6F95 : (hov ? 0xDD4B4B4B : 0xCC262626));
                    drawBorder(context, rightX, sy, SIDE_W, SIDE_ROW_H, isMoving ? 0xFF00E5FF : (hov ? 0xFFFFFFFF : 0xFF000000));
                    context.drawItem(getIconStack(e.iconItem), rightX + 2, sy + 2);
                    String txt = this.textRenderer.trimToWidth(e.label.isEmpty() ? e.command : e.label, SIDE_W - 24);
                    context.drawTextWithShadow(this.textRenderer, txt, rightX + 21, sy + 6, 0xFFDDDDDD);
                }
            }
        }

        int hoverKey = (hoveredCenter * 1000) + (hoveredLeft * 10) + hoveredRight;
        if (hoverKey != lastHoverKey && tooltipEntry != null) {
            playClickSound();
        }
        lastHoverKey = hoverKey;

        super.render(context, mouseX, mouseY, delta);

        if (moveMode) {
            String status = movingEntry != null
                    ? "Moving: " + (movingEntry.label.isEmpty() ? movingEntry.command : movingEntry.label) + " (click target, Esc cancels)"
                    : "MOVE MODE ON (M to exit) - click a command to move";
            context.drawCenteredTextWithShadow(this.textRenderer, status, this.width / 2, 10, 0xFF00E5FF);
        }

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

        if (loginModalOpen) {
            int px = (this.width - 220) / 2;
            int py = (this.height - 130) / 2;
            context.fill(0, 0, this.width, this.height, 0x88000000);
            context.fill(px, py, px + 220, py + 130, 0xFF373737);
            drawBorder(context, px, py, 220, 130, 0xFF000000);

            context.fill(px + 14, py + 100, px + 108, py + 120, 0xFF5A5A5A);
            drawBorder(context, px + 14, py + 100, 94, 20, 0xFF000000);
            context.fill(px + 112, py + 100, px + 206, py + 120, 0xFF454545);
            drawBorder(context, px + 112, py + 100, 94, 20, 0xFF000000);

            if (loginPassField != null) loginPassField.render(context, mouseX, mouseY, delta);
            if (loginKeyField != null) loginKeyField.render(context, mouseX, mouseY, delta);

            context.drawCenteredTextWithShadow(this.textRenderer, "Auto-Login Setup", this.width / 2, py + 10, 0xFFFFFFFF);
            context.drawTextWithShadow(this.textRenderer, "Login Password", px + 14, py + 25, 0xFFE0E0E0);
            context.drawTextWithShadow(this.textRenderer, "Key (default .)", px + 14, py + 61, 0xFFE0E0E0);
            context.drawCenteredTextWithShadow(this.textRenderer, "Save & Login", px + 61, py + 106, 0xFFFFFFFF);
            context.drawCenteredTextWithShadow(this.textRenderer, "Cancel", px + 159, py + 106, 0xFFFFFFFF);
            return;
        }

        if (tooltipEntry != null) {
            List<Text> tip = new ArrayList<>();
            tip.add(Text.literal(tooltipEntry.label.isEmpty() ? "Command" : tooltipEntry.label).formatted(Formatting.WHITE, Formatting.BOLD));
            tip.add(Text.literal(tooltipEntry.command).formatted(Formatting.GRAY));
            if (tooltipEntry.hotkey != null && !tooltipEntry.hotkey.trim().isEmpty()) {
                tip.add(Text.literal("Key: " + tooltipEntry.hotkey.trim().toUpperCase()).formatted(Formatting.YELLOW));
            }
            tip.add(Text.literal(moveMode ? "Click to pick up / place" : "Left: Run | Right: Settings | Shift+Right: Chat").formatted(Formatting.DARK_GRAY));
            context.drawTooltip(this.textRenderer, tip, mouseX, mouseY);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
