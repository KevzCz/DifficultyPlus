package net.pixeldreamstudios.difficultyplus.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;

final class ChoiceMenu {

    private static final int ROW = 16;
    private static final int PADDING = 6;
    private static final int MARK = 3;

    private final List<MenuOption> options;
    private final int x;
    private final int y;
    private final int width;
    private final int shown;
    private int first;
    private int focus;
    private boolean keyed;
    private MenuOption hovered;

    ChoiceMenu(Font font, List<MenuOption> options, int anchorX, int anchorTop, int anchorBottom, int anchorWidth,
               int screenWidth, int screenHeight) {
        this.options = options;
        int widest = options.stream().mapToInt(option -> font.width(option.label())).max().orElse(0) + 2 * PADDING + MARK * 2;
        int room = screenWidth - 2 * EditorStyle.MARGIN;
        width = Mth.clamp(Math.max(anchorWidth, widest), 1, room);
        int below = screenHeight - EditorStyle.MARGIN - anchorBottom;
        int above = anchorTop - EditorStyle.MARGIN;
        int fitsBelow = Math.max(1, (below - 2) / ROW);
        int fitsAbove = Math.max(1, (above - 2) / ROW);
        boolean down = fitsBelow >= options.size() || fitsBelow >= fitsAbove;
        shown = Math.min(options.size(), down ? fitsBelow : fitsAbove);
        int tall = shown * ROW + 2;
        x = Mth.clamp(anchorX + anchorWidth - width, EditorStyle.MARGIN, screenWidth - EditorStyle.MARGIN - width);
        y = down ? anchorBottom : anchorTop - tall;
        for (int index = 0; index < options.size(); index++) {
            if (options.get(index).current()) {
                first = Mth.clamp(index - shown / 2, 0, options.size() - shown);
                focus = index;
            }
        }
    }

    void render(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, EditorStyle.OVERLAY_Z);
        int tall = shown * ROW + 2;
        EditorStyle.frame(graphics, x, y, x + width, y + tall, EditorStyle.MENU, EditorStyle.MENU_EDGE);
        hovered = null;
        for (int index = 0; index < shown; index++) {
            MenuOption option = options.get(first + index);
            int top = y + 1 + index * ROW;
            boolean over = mouseX >= x && mouseX < x + width && mouseY >= top && mouseY < top + ROW;
            if (over) {
                hovered = option;
            }
            if (over || keyed && first + index == focus) {
                graphics.fill(x + 1, top, x + width - 1, top + ROW, EditorStyle.ROW_HOVER);
            }
            if (option.current()) {
                graphics.fill(x + 1, top, x + 1 + MARK, top + ROW, EditorStyle.ACCENT);
            }
            graphics.drawString(font, option.label(), x + PADDING + MARK, top + (ROW - EditorStyle.LINE) / 2 + 1,
                    option.current() || over ? EditorStyle.TEXT : EditorStyle.MUTED, false);
        }
        graphics.pose().popPose();
    }

    Component hoveredHelp() {
        if (hovered != null) {
            return hovered.help();
        }
        return keyed ? options.get(focus).help() : Component.empty();
    }

    void move(int step) {
        keyed = true;
        focus = Mth.clamp(focus + step, 0, options.size() - 1);
        if (focus < first) {
            first = focus;
        } else if (focus >= first + shown) {
            first = focus - shown + 1;
        }
    }

    void pickFocused() {
        options.get(focus).pick().run();
    }

    boolean inside(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + shown * ROW + 2;
    }

    void click(double mouseX, double mouseY) {
        if (!inside(mouseX, mouseY)) {
            return;
        }
        int index = first + (int) ((mouseY - y - 1) / ROW);
        if (index >= 0 && index < options.size()) {
            options.get(index).pick().run();
        }
    }

    void scroll(double amount) {
        first = Mth.clamp(first - (int) Math.signum(amount), 0, Math.max(0, options.size() - shown));
    }
}
