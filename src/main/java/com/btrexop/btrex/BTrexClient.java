package com.btrexop.btrex;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

public class BTrexClient implements ClientModInitializer {
    public static KeyBinding openWheelKey;
    public static String lastCommand = "";
    private static final Set<Integer> PRESSED_KEYS = new HashSet<>();
    private static boolean wheelKeyWasDown = false;

    @Override
    public void onInitializeClient() {
        ConfigManager.load();

        openWheelKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Open BT Command Macro",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_LEFT_CONTROL,
                KeyBinding.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.getWindow() == null) {
                PRESSED_KEYS.clear();
                wheelKeyWasDown = false;
                return;
            }

            Window window = client.getWindow();
            boolean shiftDown = InputUtil.isKeyPressed(window, GLFW.GLFW_KEY_LEFT_SHIFT)
                    || InputUtil.isKeyPressed(window, GLFW.GLFW_KEY_RIGHT_SHIFT);

            // Handle Hold / Toggle wheel opening
            if (ConfigManager.config.holdMode) {
                boolean isDown = openWheelKey.isPressed();
                if (isDown && !wheelKeyWasDown && client.currentScreen == null) {
                    client.setScreen(new CommandMenuScreen());
                } else if (!isDown && wheelKeyWasDown && client.currentScreen instanceof CommandMenuScreen wheel) {
                    wheel.onHoldKeyReleased(shiftDown);
                }
                wheelKeyWasDown = isDown;
            } else {
                while (openWheelKey.wasPressed()) {
                    if (client.currentScreen == null) {
                        client.setScreen(new CommandMenuScreen());
                    } else if (client.currentScreen instanceof CommandMenuScreen) {
                        client.setScreen(null);
                    }
                }
            }

            // Global direct hotkeys when no screen is open
            if (client.currentScreen == null) {
                for (ConfigManager.ShortcutEntry entry : ConfigManager.shortcuts) {
                    if (entry.isEmpty() || entry.hotkey == null || entry.hotkey.trim().isEmpty()) continue;
                    int keyCode = parseKeyCode(entry.hotkey.trim());
                    if (keyCode == -1) continue;

                    boolean isDown = InputUtil.isKeyPressed(window, keyCode);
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
            if (c >= 'A' && c <= 'Z') return GLFW.GLFW_KEY_A + (c - 'A');
            if (c >= '0' && c <= '9') return GLFW.GLFW_KEY_0 + (c - '0');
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
            default -> -1;
        };
    }

    public static void executeCommand(String rawCmd) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.player.networkHandler == null || rawCmd == null) return;
        String cmd = rawCmd.trim();
        if (cmd.isEmpty()) return;
        lastCommand = cmd.startsWith("/") ? cmd : "/" + cmd;
        if (cmd.startsWith("/")) cmd = cmd.substring(1);
        mc.player.networkHandler.sendChatCommand(cmd);
    }

    public static void openChatWithCommand(String rawCmd) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || rawCmd == null) return;
        String cmd = rawCmd.trim();
        if (cmd.isEmpty()) return;
        if (!cmd.startsWith("/")) cmd = "/" + cmd;
        mc.setScreen(new ChatScreen(cmd, false));
    }
}
