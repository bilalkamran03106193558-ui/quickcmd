@Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;

        double mouseX = click.x();
        double mouseY = click.y();

        List<ConfigManager.ShortcutEntry> active = getActiveCommands();
        int totalW = COLS * SLOT_SIZE + (COLS - 1) * GAP;
        int startX = (this.width - totalW) / 2;
        int startY = 52;

        if (mouseY >= startY && mouseY <= this.height - 45) {
            for (int i = 0; i < active.size(); i++) {
                int col = i % COLS;
                int row = i / COLS;
                int x = startX + col * (SLOT_SIZE + GAP);
                int y = (int) (startY + row * (SLOT_SIZE + GAP) - scrollOffset);

                if (mouseX >= x && mouseX <= x + SLOT_SIZE && mouseY >= y && mouseY <= y + SLOT_SIZE) {
                    BTrexClient.executeCommand(active.get(i).command);
                    this.close();
                    return true;
                }
            }
        }
        return false;
    }
