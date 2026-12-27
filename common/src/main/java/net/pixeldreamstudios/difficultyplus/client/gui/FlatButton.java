package net.pixeldreamstudios.difficultyplus.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class FlatButton extends Button {

    private static final int TEXT_INSET = 2;
    private static final int UNDERLINE = 2;

    public enum Kind {
        NORMAL,
        PRIMARY,
        QUIET,
        DANGER,
        TAB
    }

    private final Kind kind;
    private boolean selected;

    public FlatButton(int x, int y, int width, int height, Component message, OnPress press, Kind kind) {
        super(x, y, width, height, message, press, DEFAULT_NARRATION);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    public void setSelected(boolean value) {
        selected = value;
    }

    public boolean selected() {
        return selected;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        boolean lit = active && isHoveredOrFocused();
        int left = getX();
        int top = getY();
        int right = left + getWidth();
        int bottom = top + getHeight();
        int text = !active ? EditorStyle.FAINT : EditorStyle.TEXT;
        switch (kind) {
            case TAB -> {
                if (lit && !selected) {
                    graphics.fill(left, top, right, bottom, EditorStyle.ROW_HOVER);
                }
                if (selected) {
                    graphics.fill(left, bottom - UNDERLINE, right, bottom, EditorStyle.ACCENT);
                }
                text = selected ? EditorStyle.TEXT : lit ? EditorStyle.TEXT : EditorStyle.MUTED;
            }
            case QUIET -> {
                if (lit) {
                    EditorStyle.frame(graphics, left, top, right, bottom, EditorStyle.BUTTON, EditorStyle.BUTTON_EDGE);
                }
                text = !active ? EditorStyle.FAINT : lit ? EditorStyle.TEXT : EditorStyle.MUTED;
            }
            case PRIMARY -> EditorStyle.frame(graphics, left, top, right, bottom,
                    !active ? EditorStyle.BUTTON : lit ? EditorStyle.PRIMARY_HOVER : EditorStyle.PRIMARY,
                    active ? EditorStyle.PRIMARY_EDGE : EditorStyle.BUTTON_EDGE);
            case DANGER -> EditorStyle.frame(graphics, left, top, right, bottom,
                    lit ? EditorStyle.DANGER_HOVER : EditorStyle.DANGER, active ? EditorStyle.BAD : EditorStyle.BUTTON_EDGE);
            case NORMAL -> EditorStyle.frame(graphics, left, top, right, bottom,
                    lit ? EditorStyle.BUTTON_HOVER : EditorStyle.BUTTON, EditorStyle.BUTTON_EDGE);
        }
        if (isFocused() && kind != Kind.TAB) {
            graphics.renderOutline(left, top, getWidth(), getHeight(), EditorStyle.FOCUS);
        }
        renderScrollingString(graphics, Minecraft.getInstance().font, TEXT_INSET, text);
    }
}
