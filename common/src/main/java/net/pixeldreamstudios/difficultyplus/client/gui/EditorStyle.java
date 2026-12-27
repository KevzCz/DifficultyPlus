package net.pixeldreamstudios.difficultyplus.client.gui;

import net.minecraft.client.gui.GuiGraphics;

public final class EditorStyle {

    public static final String MENU_MARK = "▼";

    public static final int SCREEN_SHADE = 0xA0000000;
    public static final int PANEL = 0xF01B1D24;
    public static final int PANEL_EDGE = 0xFF3A3F4D;
    public static final int LIST = 0xFF14161B;
    public static final int ROW = 0xFF1C1F26;
    public static final int ROW_HOVER = 0xFF262B35;
    public static final int ROW_CHOSEN = 0xFF24324A;
    public static final int DIVIDER = 0xFF2A2F3A;
    public static final int BUTTON = 0xFF2A2F3A;
    public static final int BUTTON_HOVER = 0xFF384050;
    public static final int BUTTON_EDGE = 0xFF3A4252;
    public static final int PRIMARY = 0xFF2F5C9C;
    public static final int PRIMARY_HOVER = 0xFF3B6DB5;
    public static final int PRIMARY_EDGE = 0xFF4B80CC;
    public static final int DANGER = 0xFF5A2A28;
    public static final int DANGER_HOVER = 0xFF73332F;
    public static final int FOCUS = 0xFF7DB4FF;
    public static final int CHECK = 0xFF7DB4FF;
    public static final int ACCENT = 0xFF7DB4FF;
    public static final int TEXT = 0xFFF2F4F8;
    public static final int MUTED = 0xFFA3ABBB;
    public static final int FAINT = 0xFF6E7687;
    public static final int VALUE = 0xFFB9D4F5;
    public static final int GOOD = 0xFF8FDC9A;
    public static final int WARN = 0xFFFFC46B;
    public static final int BAD = 0xFFFF8A80;
    public static final int SWITCH_ON = 0xFF3E7BC9;
    public static final int SWITCH_OFF = 0xFF3A404D;
    public static final int KNOB = 0xFFF2F4F8;
    public static final int INFO = 0xFF181B22;
    public static final int NOTICE_GOOD = 0xFF1F3A29;
    public static final int NOTICE_BAD = 0xFF47221F;
    public static final int MENU = 0xFF20242D;
    public static final int MENU_EDGE = 0xFF4A5367;
    public static final int MARGIN = 8;
    public static final int GAP = 4;
    public static final int LINE = 10;
    public static final int BUTTON_HEIGHT = 20;
    public static final int BOX_HEIGHT = 16;
    public static final int BUTTON_TEXT_ROOM = 16;
    public static final int MIN_BUTTON = 64;
    public static final int OVERLAY_Z = 400;

    private EditorStyle() {}

    public static void panel(GuiGraphics graphics, int width, int height) {
        graphics.fill(0, 0, width, height, SCREEN_SHADE);
        graphics.fill(MARGIN - 1, MARGIN - 1, width - MARGIN + 1, height - MARGIN + 1, PANEL_EDGE);
        graphics.fill(MARGIN, MARGIN, width - MARGIN, height - MARGIN, PANEL);
    }

    public static void frame(GuiGraphics graphics, int left, int top, int right, int bottom, int fill, int edge) {
        graphics.fill(left, top, right, bottom, edge);
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1, fill);
    }
}
