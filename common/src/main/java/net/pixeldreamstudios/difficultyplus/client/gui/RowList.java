package net.pixeldreamstudios.difficultyplus.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

public final class RowList extends AbstractWidget {

    public static final int TOP_PADDING = 4;
    public static final int SIDE = 6;
    public static final int PADDING = 5;
    public static final int BUTTON_PADDING = 5;
    public static final int BUTTON_TALL = 14;
    public static final int EDIT_WIDTH = 150;

    private static final int MIN_ROW = 22;
    private static final int HEADING_ROW = 18;
    private static final int HEADING_SPACE = 6;
    private static final int ICON = 16;
    private static final int CHECK = 9;
    private static final int DOT_INSET = 3;
    private static final int SWITCH_WIDTH = 20;
    private static final int SWITCH_HEIGHT = 10;
    private static final int KNOB_INSET = 2;
    private static final int TOOLTIP_WIDTH = 220;
    private static final int LINE_STEP = EditorStyle.LINE + 1;
    private static final int ROW_SPARE = 6;
    private static final int ROW_GAP = 2;
    private static final int SCROLLBAR_WIDTH = 4;
    private static final int MIN_THUMB = 16;
    private static final double SCROLL_STEP = MIN_ROW;
    private static final String CHEVRON = "›";
    private static final int CHEVRON_ROOM = 8;

    public interface Host {

        void startEdit(RowList list, EditorRow row);

        void openMenu(Area anchor, List<MenuOption> options);

        void scrolled(RowList list);

        boolean editing(String key);
    }

    public record Area(int x, int y, int width, int height) {}

    private final Minecraft minecraft;
    private final Host host;
    private List<Entry> entries = List.of();
    private double scroll;
    private boolean draggingBar;
    private Entry hovered;

    public RowList(Minecraft minecraft, Host host, int x, int y, int width, int height) {
        super(x, y, width, height, Component.empty());
        this.minecraft = minecraft;
        this.host = host;
    }

    public void show(List<EditorRow> rows) {
        List<Entry> built = new ArrayList<>();
        int top = TOP_PADDING;
        for (int index = 0; index < rows.size(); index++) {
            EditorRow row = rows.get(index);
            if (row.style() == EditorRow.Style.HEADING && index > 0) {
                top += HEADING_SPACE;
            }
            Entry entry = new Entry(row, top);
            built.add(entry);
            top += entry.height;
        }
        entries = built;
        hovered = null;
        setScrollAmount(scroll);
    }

    public int rowCount() {
        return entries.size();
    }

    public EditorRow row(int index) {
        return entries.get(index).row;
    }

    public Component title(int index) {
        return entries.get(index).row.title();
    }

    public int rowTop(int index) {
        return getY() + entries.get(index).offset - (int) scroll;
    }

    public int rowHeight(int index) {
        return entries.get(index).height - ROW_GAP;
    }

    public int rowLeft() {
        return getX() + SIDE;
    }

    public int rowRight() {
        return getRight() - SIDE - SCROLLBAR_WIDTH;
    }

    public void reveal(int index) {
        Entry entry = entries.get(index);
        int top = entry.offset;
        int bottom = entry.offset + entry.height;
        if (top < scroll || bottom - top > height) {
            setScrollAmount(top - TOP_PADDING);
        } else if (bottom > scroll + height) {
            setScrollAmount(bottom - height + TOP_PADDING);
        }
    }

    public void revealChosen() {
        for (int index = 0; index < entries.size(); index++) {
            if (entries.get(index).row.chosen()) {
                reveal(index);
                return;
            }
        }
    }

    public Area editArea(String key) {
        for (Entry entry : entries) {
            if (entry.row.edit() != null && entry.row.edit().key().equals(key)) {
                int top = getY() + entry.offset - (int) scroll;
                int right = entry.buttonsEdge();
                int width = Math.min(EDIT_WIDTH, (rowRight() - rowLeft()) / 2);
                return new Area(right - width, top + (MIN_ROW - ROW_GAP - EditorStyle.BOX_HEIGHT) / 2, width,
                        EditorStyle.BOX_HEIGHT);
            }
        }
        return null;
    }

    public boolean shows(Area area) {
        return area.y() >= getY() && area.y() + area.height() <= getBottom();
    }

    public boolean hasRow(String key) {
        return entries.stream().anyMatch(entry -> entry.row.edit() != null && entry.row.edit().key().equals(key));
    }

    public Component hoveredHelp() {
        return hovered == null ? Component.empty() : hovered.row.help();
    }

    public double getScrollAmount() {
        return scroll;
    }

    public void setScrollAmount(double amount) {
        double before = scroll;
        scroll = Mth.clamp(amount, 0, maxScroll());
        if (before != scroll) {
            host.scrolled(this);
        }
    }

    private int contentHeight() {
        return entries.isEmpty() ? 0 : entries.getLast().offset + entries.getLast().height + TOP_PADDING;
    }

    private int maxScroll() {
        return Math.max(0, contentHeight() - height);
    }

    private boolean scrollbarVisible() {
        return maxScroll() > 0;
    }

    private int thumbHeight() {
        return Mth.clamp(height * height / Math.max(1, contentHeight()), MIN_THUMB, height);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(getX(), getY(), getRight(), getBottom(), EditorStyle.LIST);
        hovered = entryAt(mouseX, mouseY);
        graphics.enableScissor(getX(), getY(), getRight(), getBottom());
        for (Entry entry : entries) {
            int top = getY() + entry.offset - (int) scroll;
            if (top + entry.height >= getY() && top <= getBottom()) {
                entry.render(graphics, top, mouseX, mouseY, entry == hovered);
            }
        }
        graphics.disableScissor();
        if (scrollbarVisible()) {
            int thumb = thumbHeight();
            int thumbTop = getY() + (int) (scroll * (height - thumb) / maxScroll());
            int left = getRight() - SCROLLBAR_WIDTH;
            graphics.fill(left, thumbTop, getRight(), thumbTop + thumb,
                    draggingBar ? EditorStyle.BUTTON_HOVER : EditorStyle.PANEL_EDGE);
        }
        if (hovered != null && !hovered.row.tooltip().isEmpty()) {
            tooltip(hovered.row.tooltip());
        }
    }

    private Entry entryAt(double mouseX, double mouseY) {
        if (!isMouseOver(mouseX, mouseY) || mouseX < rowLeft() || mouseX >= rowRight()) {
            return null;
        }
        for (Entry entry : entries) {
            int top = getY() + entry.offset - (int) scroll;
            if (mouseY >= top && mouseY < top + entry.height - ROW_GAP) {
                return entry.row.style() == EditorRow.Style.HEADING ? null : entry;
            }
        }
        return null;
    }

    private void tooltip(List<Component> lines) {
        if (minecraft.screen == null) {
            return;
        }
        List<FormattedCharSequence> wrapped = new ArrayList<>();
        lines.forEach(line -> wrapped.addAll(minecraft.font.split(line, TOOLTIP_WIDTH)));
        minecraft.screen.setTooltipForNextRenderPass(wrapped);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!active || !visible || button != 0 || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        if (scrollbarVisible() && mouseX >= getRight() - SCROLLBAR_WIDTH - SIDE) {
            draggingBar = true;
            dragTo(mouseY);
            return true;
        }
        Entry entry = entryAt(mouseX, mouseY);
        return entry != null && entry.click(mouseX, mouseY, getY() + entry.offset - (int) scroll);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!draggingBar) {
            return false;
        }
        dragTo(mouseY);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean was = draggingBar;
        draggingBar = false;
        return was;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        setScrollAmount(scroll - scrollY * SCROLL_STEP);
        return true;
    }

    private void dragTo(double mouseY) {
        int thumb = thumbHeight();
        double share = (mouseY - getY() - thumb / 2.0) / Math.max(1, height - thumb);
        setScrollAmount(share * maxScroll());
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        if (hovered != null) {
            output.add(NarratedElementType.TITLE, hovered.row.title());
        }
    }

    private record Line(FormattedCharSequence text, int colour) {}

    private record Placed(EditorRow.RowButton button, int start, int end) {}

    private final class Entry {

        private final EditorRow row;
        private final int offset;
        private final int textLeft;
        private final int textRight;
        private final List<Line> lines = new ArrayList<>();
        private final FormattedCharSequence inlineSide;
        private final int height;

        private Entry(EditorRow row, int offset) {
            this.row = row;
            this.offset = offset;
            Font font = minecraft.font;
            int left = rowLeft() + PADDING;
            if (row.mark() != EditorRow.Mark.NONE) {
                left += CHECK + PADDING;
            }
            if (!row.icon().isEmpty() || row.indent()) {
                left += ICON + PADDING;
            }
            textLeft = left;
            textRight = valueEdge() - PADDING;
            int width = Math.max(1, textRight - textLeft);
            if (row.style() == EditorRow.Style.HEADING) {
                lines.add(new Line(row.title().getVisualOrderText(), EditorStyle.MUTED));
                inlineSide = null;
                height = HEADING_ROW;
                return;
            }
            boolean note = row.style() == EditorRow.Style.NOTE;
            List<FormattedCharSequence> title = font.split(row.title(), width);
            title.forEach(text -> lines.add(new Line(text, note ? EditorStyle.MUTED : EditorStyle.TEXT)));
            boolean hasSide = !row.side().getString().isEmpty();
            boolean sideFits = hasSide && title.size() == 1
                    && font.width(row.title()) + 2 * PADDING + font.width(row.side()) <= width;
            inlineSide = sideFits ? row.side().getVisualOrderText() : null;
            if (hasSide && !sideFits && !row.sideIfRoom()) {
                font.split(row.side(), width).forEach(text -> lines.add(new Line(text, row.sideColour())));
            }
            if (!row.detail().getString().isEmpty()) {
                font.split(row.detail(), width).forEach(text -> lines.add(new Line(text, note ? EditorStyle.FAINT : EditorStyle.MUTED)));
            }
            height = Math.max(MIN_ROW, lines.size() * LINE_STEP + ROW_SPARE);
        }

        private int buttonsEdge() {
            int edge = rowRight() - PADDING;
            for (EditorRow.RowButton button : row.buttons()) {
                if (!button.hoverOnly()) {
                    edge -= buttonWidth(button) + PADDING;
                }
            }
            return edge;
        }

        private List<Placed> placed() {
            List<Placed> found = new ArrayList<>();
            int edge = rowRight() - PADDING;
            for (EditorRow.RowButton button : row.buttons().reversed()) {
                if (!button.hoverOnly()) {
                    int start = edge - buttonWidth(button);
                    found.add(new Placed(button, start, edge));
                    edge = start - PADDING;
                }
            }
            edge = valueEdge();
            for (EditorRow.RowButton button : row.buttons().reversed()) {
                if (button.hoverOnly()) {
                    int start = edge - buttonWidth(button);
                    found.add(new Placed(button, start, edge));
                    edge = start - PADDING;
                }
            }
            return found;
        }

        private int valueEdge() {
            int edge = buttonsEdge();
            if (row.chevron() || row.menu() != null) {
                edge -= CHEVRON_ROOM;
            }
            if (row.toggle() != null) {
                edge -= SWITCH_WIDTH + PADDING;
            }
            return edge;
        }

        private int switchLeft() {
            int right = buttonsEdge();
            if (row.chevron() || row.menu() != null) {
                right -= CHEVRON_ROOM;
            }
            return right - SWITCH_WIDTH;
        }

        private boolean showsButtons(boolean over) {
            return over || row.chosen();
        }

        private void render(GuiGraphics graphics, int top, int mouseX, int mouseY, boolean over) {
            Font font = minecraft.font;
            if (row.style() == EditorRow.Style.HEADING) {
                int y = top + (HEADING_ROW - EditorStyle.LINE) / 2;
                graphics.drawString(font, lines.getFirst().text(), rowLeft() + PADDING, y, EditorStyle.MUTED, false);
                int lineStart = rowLeft() + 2 * PADDING + font.width(lines.getFirst().text());
                int lineY = y + EditorStyle.LINE / 2 - 1;
                if (lineStart < rowRight()) {
                    graphics.fill(lineStart, lineY, rowRight(), lineY + 1, EditorStyle.DIVIDER);
                }
                return;
            }
            int bottom = top + height - ROW_GAP;
            int back = row.chosen() ? EditorStyle.ROW_CHOSEN
                    : over && row.clickable() ? EditorStyle.ROW_HOVER : EditorStyle.ROW;
            if (row.style() == EditorRow.Style.ROW) {
                graphics.fill(rowLeft(), top, rowRight(), bottom, back);
            }
            int firstLine = top + (MIN_ROW - ROW_GAP - EditorStyle.LINE) / 2 + 1;
            int x = rowLeft() + PADDING;
            if (row.mark() != EditorRow.Mark.NONE) {
                mark(graphics, x, top + (MIN_ROW - ROW_GAP - CHECK) / 2);
                x += CHECK + PADDING;
            }
            if (!row.icon().isEmpty()) {
                graphics.renderItem(row.icon(), x, top + (MIN_ROW - ROW_GAP - ICON) / 2);
            }
            int right = buttonsEdge();
            if (row.chevron() || row.menu() != null) {
                String mark = row.chevron() ? CHEVRON : EditorStyle.MENU_MARK;
                graphics.drawString(font, mark, right - font.width(mark), firstLine, over ? EditorStyle.MUTED : EditorStyle.FAINT, false);
                right -= CHEVRON_ROOM;
            }
            if (row.toggle() != null) {
                toggle(graphics, right - SWITCH_WIDTH, top + (MIN_ROW - ROW_GAP - SWITCH_HEIGHT) / 2, row.toggle());
            }
            boolean editing = row.edit() != null && host.editing(row.edit().key());
            int y = lines.size() == 1 ? firstLine : top + ROW_SPARE / 2;
            if (inlineSide != null && !editing) {
                graphics.drawString(font, inlineSide, textRight - font.width(inlineSide), y, row.sideColour(), false);
            }
            for (Line line : lines) {
                graphics.drawString(font, line.text(), textLeft, y, line.colour(), false);
                y += LINE_STEP;
            }
            buttons(graphics, top, mouseX, mouseY, over, back);
        }

        private void mark(GuiGraphics graphics, int x, int y) {
            if (row.mark() == EditorRow.Mark.DOT) {
                graphics.fill(x + 1, y, x + CHECK - 1, y + CHECK, EditorStyle.PANEL_EDGE);
                graphics.fill(x, y + 1, x + CHECK, y + CHECK - 1, EditorStyle.PANEL_EDGE);
                graphics.fill(x + 1, y + 1, x + CHECK - 1, y + CHECK - 1, EditorStyle.LIST);
                if (row.on()) {
                    graphics.fill(x + DOT_INSET, y + DOT_INSET - 1, x + CHECK - DOT_INSET, y + CHECK - DOT_INSET + 1, EditorStyle.CHECK);
                    graphics.fill(x + DOT_INSET - 1, y + DOT_INSET, x + CHECK - DOT_INSET + 1, y + CHECK - DOT_INSET, EditorStyle.CHECK);
                }
                return;
            }
            graphics.fill(x, y, x + CHECK, y + CHECK, EditorStyle.PANEL_EDGE);
            graphics.fill(x + 1, y + 1, x + CHECK - 1, y + CHECK - 1, EditorStyle.LIST);
            if (row.on()) {
                graphics.fill(x + 2, y + 2, x + CHECK - 2, y + CHECK - 2, EditorStyle.CHECK);
            }
        }

        private void toggle(GuiGraphics graphics, int x, int y, boolean value) {
            graphics.fill(x, y, x + SWITCH_WIDTH, y + SWITCH_HEIGHT, value ? EditorStyle.SWITCH_ON : EditorStyle.SWITCH_OFF);
            int knob = SWITCH_HEIGHT - 2 * KNOB_INSET;
            int knobX = value ? x + SWITCH_WIDTH - KNOB_INSET - knob : x + KNOB_INSET;
            graphics.fill(knobX, y + KNOB_INSET, knobX + knob, y + KNOB_INSET + knob, value ? EditorStyle.KNOB : EditorStyle.MUTED);
        }

        private void buttons(GuiGraphics graphics, int top, int mouseX, int mouseY, boolean over, int back) {
            int y = buttonTop(top);
            boolean shown = showsButtons(over);
            List<Placed> placed = placed();
            int cover = placed.stream().filter(button -> button.button().hoverOnly()).mapToInt(Placed::start).min().orElse(-1);
            if (shown && cover >= 0) {
                graphics.fill(cover - PADDING, top, valueEdge(), top + MIN_ROW - ROW_GAP, back);
            }
            for (Placed button : placed) {
                if (button.button().hoverOnly() && !shown) {
                    continue;
                }
                boolean inside = button.button().active() && over && inside(mouseX, mouseY, button.start(), button.end(), y);
                if (inside) {
                    EditorStyle.frame(graphics, button.start(), y, button.end(), y + BUTTON_TALL, EditorStyle.BUTTON_HOVER,
                            EditorStyle.BUTTON_EDGE);
                }
                graphics.drawString(minecraft.font, button.button().label(), button.start() + BUTTON_PADDING, y + 3,
                        !button.button().active() ? EditorStyle.FAINT : inside ? EditorStyle.TEXT : EditorStyle.MUTED, false);
            }
        }

        private boolean click(double mouseX, double mouseY, int top) {
            for (Placed placed : placed()) {
                if ((!placed.button().hoverOnly() || showsButtons(true))
                        && inside(mouseX, mouseY, placed.start(), placed.end(), buttonTop(top))) {
                    if (placed.button().active()) {
                        press(placed.button().action());
                    }
                    return true;
                }
            }
            if (row.style() != EditorRow.Style.ROW) {
                return false;
            }
            if (row.flip() != null && mouseX >= switchLeft() - PADDING && mouseX < switchLeft() + SWITCH_WIDTH + PADDING) {
                press(row.flip());
                return true;
            }
            if (row.edit() != null) {
                playDownSound(minecraft.getSoundManager());
                host.startEdit(RowList.this, row);
                return true;
            }
            if (row.menu() != null) {
                playDownSound(minecraft.getSoundManager());
                int width = Math.min(EDIT_WIDTH, (rowRight() - rowLeft()) / 2);
                host.openMenu(new Area(buttonsEdge() - width, top, width, height - ROW_GAP), row.menu());
                return true;
            }
            if (row.open() == null) {
                return false;
            }
            press(row.open());
            return true;
        }

        private void press(Runnable action) {
            playDownSound(minecraft.getSoundManager());
            action.run();
        }
    }

    private int buttonWidth(EditorRow.RowButton button) {
        return minecraft.font.width(button.label()) + 2 * BUTTON_PADDING;
    }

    private static int buttonTop(int top) {
        return top + (MIN_ROW - ROW_GAP - BUTTON_TALL) / 2;
    }

    private static boolean inside(double mouseX, double mouseY, int start, int end, int y) {
        return mouseX >= start && mouseX < end && mouseY >= y && mouseY < y + BUTTON_TALL;
    }
}
