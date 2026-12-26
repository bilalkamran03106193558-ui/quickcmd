@Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;

        double mouseX = click.x();
        double mouseY = click.y();

        int rightX = 24 + 190 + 24;
        int startY = 92;
        if (mouseX >= rightX && mouseX <= rightX + PICK_COLS * PICK_SIZE && mouseY >= startY && mouseY <= this.height - 42) {
            for (int i = 0; i < filteredItems.size(); i++) {
                int col = i % PICK_COLS;
                int row = i / PICK_COLS;
                int x = rightX + col * PICK_SIZE;
                int y = (int) (startY + row * PICK_SIZE - itemScroll);
                if (mouseX >= x && mouseX <= x + PICK_SIZE && mouseY >= y && mouseY <= y + PICK_SIZE) {
                    ConfigManager.shortcuts.get(selectedIndex).iconItem = Registries.ITEM.getId(filteredItems.get(i)).toString();
                    ConfigManager.save();
                    return true;
                }
            }
        }
        return false;
    }
