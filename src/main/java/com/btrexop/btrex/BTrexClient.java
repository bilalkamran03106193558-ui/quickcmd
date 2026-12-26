package com.btrexop.btrex;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

public class BTrexClient implements ClientModInitializer {
    private static KeyBinding openGuiKey;
    private static final Set<Integer> PRESSED_KEYS = new HashSet<>();

    @Override
    public void onInitializeClient() {
        ConfigManager.load();

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Open BTrex Menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                KeyBinding.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Open GUI menu when menu key is pressed
            while (openGuiKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreen(new CommandMenuScreen());
                }
            }

            // Direct global hotkeys:
            //   Key alone       -> runs command immediately
            //   Shift + Key     -> opens chat with the command pre-filled (no Enter) so you can edit it
            if (client.player != null && client.currentScreen == null && client.getWindow() != null) {
                long handle = client.getWindow().getHandle();
                boolean shiftDown = InputUtil.isKeyPressed(handle, GLFW.GLFW_KEY_LEFT_SHIFT)
                        || InputUtil.isKeyPressed(handle, GLFW.GLFW_KEY_RIGHT_SHIFT);

                for (ConfigManager.ShortcutEntry entry : ConfigManager.shortcuts) {
                    if (entry.isEmpty() || entry.hotkey == null || entry.hotkey.trim().isEmpty()) {
                        continue;
                    }
                    int keyCode = parseKeyCode(entry.hotkey.trim());
                    if (keyCode == -1) continue;

                    boolean isDown = InputUtil.isKeyPressed(handle, keyCode);
                    if (isDown && !PRESSED_KEYS.contains(keyCode)) {
                        PRESSED_KEYS.add(keyCode);
                        if (shiftDown) {
                            openChatWithCommand(entry.command);
                        } else {
                            executeCommand(entry.command);
                        }
                    } else if (!isDown) {
                        PRESSED_KEYS.remove(keyCode);
                    }
                }
            } else {
                PRESSED_KEYS.clear();
            }
        });
    }

    public static int parseKeyCode(String key) {
        String k = key.toUpperCase();
        if (k.length() == 1) {
            char c = k.charAt(0);
            if (c >= 'A' && c <= 'Z') {
                return GLFW.GLFW_KEY_A + (c - 'A');
            }
            if (c >= '0' && c <= '9') {
                return GLFW.GLFW_KEY_0 + (c - '0');
            }
        }
        return switch (k) {
            case "F1" -> GLFW.GLFW_KEY_F1;
            case "F2" -> GLFW.GLFW_KEY_F2;
            case "F3" -> GLFW.GLFW_KEY_F3;
            case "F4" -> GLFW.GLFW_KEY_F4;
            case "F5" -> GLFW.GLFW_KEY_F5;
            case "F6" -> GLFW.GLFW_KEY_F6;
            case "F7" -> GLFW.GLFW_KEY_F7;
            case "F8" -> GLFW.GLFW_KEY_F8;
            case "F9" -> GLFW.GLFW_KEY_F9;
            case "F10" -> GLFW.GLFW_KEY_F10;
            case "F11" -> GLFW.GLFW_KEY_F11;
            case "F12" -> GLFW.GLFW_KEY_F12;
            case "TAB" -> GLFW.GLFW_KEY_TAB;
            case "GRAVE", "`" -> GLFW.GLFW_KEY_GRAVE_ACCENT;
            case "-" -> GLFW.GLFW_KEY_MINUS;
            case "=" -> GLFW.GLFW_KEY_EQUAL;
            case "[" -> GLFW.GLFW_KEY_LEFT_BRACKET;
            case "]" -> GLFW.GLFW_KEY_RIGHT_BRACKET;
            case ";" -> GLFW.GLFW_KEY_SEMICOLON;
            case "'" -> GLFW.GLFW_KEY_APOSTROPHE;
            case "," -> GLFW.GLFW_KEY_COMMA;
            case "." -> GLFW.GLFW_KEY_PERIOD;
            case "/" -> GLFW.GLFW_KEY_SLASH;
            default -> -1;
        };
    }

    public static void executeCommand(String rawCmd) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.player.networkHandler == null || rawCmd == null) return;
        String cmd = rawCmd.trim();
        if (cmd.isEmpty()) return;
        if (cmd.startsWith("/")) {
            cmd = cmd.substring(1);
        }
        mc.player.networkHandler.sendChatCommand(cmd);
    }

    public static void openChatWithCommand(String rawCmd) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || rawCmd == null) return;
        String cmd = rawCmd.trim();
        if (cmd.isEmpty()) return;
        if (!cmd.startsWith("/")) {
            cmd = "/" + cmd;
        }
        mc.setScreen(new ChatScreen(cmd));
    }
}
