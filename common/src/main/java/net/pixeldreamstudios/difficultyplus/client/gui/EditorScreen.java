package net.pixeldreamstudios.difficultyplus.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

public abstract class EditorScreen extends Screen implements RowList.Host {

    protected static final int LEFT = 2 * EditorStyle.MARGIN;
    protected static final int TAB_HEIGHT = 18;

    private static final int TITLE_Y = 15;
    private static final int HEADER_GAP = 7;
    private static final long NOTICE_TIME = 6000L;
    private static final int INFO_PADDING = 4;
    private static final int INFO_BAR = 2;
    private static final int NOTICE_ROOM = EditorStyle.LINE + 2 * EditorStyle.GAP;
    private static final int EDIT_LENGTH = 512;
    private static final int INFO_SHARE = 3;
    private static final String CRUMB_JOIN = " › ";
    private static final String DROPDOWN_GAP = " ";

    protected final Screen parent;
    private final List<Placed> placed = new ArrayList<>();
    private final List<CrumbArea> crumbAreas = new ArrayList<>();
    private Component notice;
    private boolean goodNotice;
    private long noticeUntil;
    private int footerTop;
    private int headerBottom;
    private int tabsLine = -1;
    private int crumbLines;
    private boolean jumpWarned;
    private RowList editList;
    private Editable editing;
    private EditBox editBox;
    private FlatButton clearButton;
    private String typed;
    private ChoiceMenu menu;

    protected record ButtonRows(List<FlatButton> buttons, int top, int bottom) {}

    public record Crumb(Component label, Screen screen) {}

    private record Placed(FlatButton button, Action action) {}

    private record CrumbArea(Crumb crumb, int x, int y, int width, boolean last) {}

    protected EditorScreen(Screen parent, Component title) {
        super(title);
        this.parent = parent;
    }

    @Override
    protected final void init() {
        placed.clear();
        tabsLine = -1;
        editBox = null;
        clearButton = null;
        menu = null;
        layoutCrumbs();
        addRenderableOnly((graphics, mouseX, mouseY, delta) -> EditorStyle.panel(graphics, width, height));
        footerTop = placeFooter(actions());
        build();
        refresh();
        restoreEdit();
    }

    protected abstract List<Action> actions();

    protected abstract void build();

    public abstract void refresh();

    protected Component crumb() {
        return getTitle();
    }

    protected List<Crumb> trail() {
        List<Crumb> trail = parent instanceof EditorScreen screen ? new ArrayList<>(screen.trail()) : new ArrayList<>();
        trail.add(new Crumb(crumb(), this));
        return trail;
    }

    protected boolean holdsChanges() {
        return false;
    }

    protected Component summary() {
        return Component.empty();
    }

    protected int infoLines() {
        return 0;
    }

    public void notice(boolean good, Component text) {
        notice = text;
        goodNotice = good;
        noticeUntil = System.currentTimeMillis() + NOTICE_TIME;
    }

    protected int innerWidth() {
        return width - 2 * LEFT;
    }

    protected int firstRow() {
        return headerBottom;
    }

    protected int footerY() {
        return footerTop;
    }

    protected int contentBottom() {
        int lines = infoLines();
        return footerTop - EditorStyle.GAP - (lines > 0 ? infoHeight(lines) + EditorStyle.GAP : NOTICE_ROOM);
    }

    private static int infoHeight(int lines) {
        return lines * EditorStyle.LINE + 2 * INFO_PADDING;
    }

    protected RowList rowList(int x, int y, int width, int height) {
        return addRenderableWidget(new RowList(minecraft, this, x, y, width, Math.max(1, height)));
    }

    protected int natural(Component label) {
        return Math.max(EditorStyle.MIN_BUTTON, font.width(label) + EditorStyle.BUTTON_TEXT_ROOM);
    }

    private int buttonWidth(Component label) {
        return Math.min(innerWidth(), natural(label));
    }

    private FlatButton place(Action action, int x, int y, int width) {
        FlatButton button = new FlatButton(x, y, width, EditorStyle.BUTTON_HEIGHT, action.label().get(),
                pressed -> action.run().run(), action.kind());
        button.active = action.enabled().getAsBoolean();
        placed.add(new Placed(button, action));
        return addRenderableWidget(button);
    }

    private List<List<Action>> wrap(List<Action> actions) {
        List<List<Action>> rows = new ArrayList<>();
        List<Action> row = new ArrayList<>();
        int used = 0;
        for (Action action : actions) {
            int wide = buttonWidth(action.label().get());
            if (!row.isEmpty() && used + EditorStyle.GAP + wide > innerWidth()) {
                rows.add(row);
                row = new ArrayList<>();
                used = 0;
            }
            used += (row.isEmpty() ? 0 : EditorStyle.GAP) + wide;
            row.add(action);
        }
        if (!row.isEmpty()) {
            rows.add(row);
        }
        return rows;
    }

    private int rowWidth(List<Action> row) {
        return row.stream().mapToInt(action -> buttonWidth(action.label().get())).sum() + (row.size() - 1) * EditorStyle.GAP;
    }

    private int placeFooter(List<Action> actions) {
        List<Action> start = actions.stream().filter(action -> action.side() == Action.Side.START).toList();
        List<Action> end = actions.stream().filter(action -> action.side() == Action.Side.END).toList();
        int bottom = height - EditorStyle.MARGIN - EditorStyle.GAP;
        int step = EditorStyle.BUTTON_HEIGHT + EditorStyle.GAP;
        boolean together = start.isEmpty() || end.isEmpty()
                || rowWidth(start) + rowWidth(end) + 2 * EditorStyle.GAP <= innerWidth();
        List<List<Action>> endRows = end.isEmpty() ? List.of() : wrap(end);
        List<List<Action>> startRows = start.isEmpty() ? List.of() : wrap(start);
        int rows = together ? Math.max(endRows.size(), startRows.size()) : endRows.size() + startRows.size();
        int top = bottom - rows * step + EditorStyle.GAP;
        int y = bottom - EditorStyle.BUTTON_HEIGHT;
        for (List<Action> row : endRows.reversed()) {
            int x = width - LEFT - rowWidth(row);
            for (Action action : row) {
                int wide = buttonWidth(action.label().get());
                place(action, x, y, wide);
                x += wide + EditorStyle.GAP;
            }
            y -= step;
        }
        y = together ? bottom - EditorStyle.BUTTON_HEIGHT : y;
        for (List<Action> row : startRows.reversed()) {
            int x = LEFT;
            for (Action action : row) {
                int wide = buttonWidth(action.label().get());
                place(action, x, y, wide);
                x += wide + EditorStyle.GAP;
            }
            y -= step;
        }
        return rows == 0 ? bottom : top;
    }

    protected FlatButton dropdown(int x, int y, int width, Component label, Supplier<List<MenuOption>> options) {
        return addRenderableWidget(new FlatButton(x, y, width, EditorStyle.BUTTON_HEIGHT,
                label.copy().append(DROPDOWN_GAP + EditorStyle.MENU_MARK), pressed -> openMenu(new RowList.Area(pressed.getX(),
                pressed.getY(), pressed.getWidth(), pressed.getHeight()), options.get()), FlatButton.Kind.NORMAL));
    }

    protected int dropdownWidth(List<Component> labels) {
        int widest = labels.stream().mapToInt(font::width).max().orElse(0);
        return widest + font.width(DROPDOWN_GAP + EditorStyle.MENU_MARK) + EditorStyle.BUTTON_TEXT_ROOM;
    }

    protected ButtonRows tabs(int top, List<Component> names, int active, IntConsumer choose) {
        List<FlatButton> buttons = new ArrayList<>();
        int x = LEFT;
        int y = top;
        for (int index = 0; index < names.size(); index++) {
            Component name = names.get(index);
            int wide = font.width(name) + EditorStyle.BUTTON_TEXT_ROOM;
            if (x > LEFT && x + wide > width - LEFT) {
                x = LEFT;
                y += TAB_HEIGHT;
            }
            int chosen = index;
            FlatButton tab = new FlatButton(x, y, wide, TAB_HEIGHT, name, pressed -> choose.accept(chosen), FlatButton.Kind.TAB);
            tab.setSelected(index == active);
            buttons.add(addRenderableWidget(tab));
            x += wide;
        }
        tabsLine = y + TAB_HEIGHT;
        return new ButtonRows(buttons, top, tabsLine);
    }

    private void layoutCrumbs() {
        crumbAreas.clear();
        List<Crumb> trail = trail();
        int x = LEFT;
        int y = TITLE_Y;
        int join = font.width(CRUMB_JOIN);
        for (int index = 0; index < trail.size(); index++) {
            Crumb crumb = trail.get(index);
            int wide = Math.min(font.width(crumb.label()), innerWidth());
            if (x > LEFT && x + wide > width - LEFT) {
                x = LEFT;
                y += EditorStyle.LINE;
            }
            crumbAreas.add(new CrumbArea(crumb, x, y, wide, index == trail.size() - 1));
            x += wide + join;
        }
        crumbLines = (y - TITLE_Y) / EditorStyle.LINE + 1;
        headerBottom = y + EditorStyle.LINE + HEADER_GAP;
    }

    @Override
    public void tick() {
        super.tick();
        boolean grown = false;
        for (Placed entry : placed) {
            Component label = entry.action().label().get();
            if (!label.equals(entry.button().getMessage())) {
                entry.button().setMessage(label);
                grown |= entry.button().getWidth() < buttonWidth(label) && entry.button().kind() != FlatButton.Kind.TAB;
            }
            entry.button().active = entry.action().enabled().getAsBoolean();
        }
        int lines = crumbLines;
        if (grown || outgrown()) {
            relayout();
            return;
        }
        layoutCrumbs();
        if (lines != crumbLines) {
            relayout();
        }
    }

    protected boolean outgrown() {
        return false;
    }

    protected void relayout() {
        String focused = getFocused() instanceof EditBox box && box != editBox ? box.getValue() : null;
        List<Double> scrolls = lists().stream().map(RowList::getScrollAmount).toList();
        rebuildWidgets();
        List<RowList> lists = lists();
        for (int index = 0; index < Math.min(scrolls.size(), lists.size()); index++) {
            lists.get(index).setScrollAmount(scrolls.get(index));
        }
        placeEdit();
        if (focused == null || editBox != null) {
            return;
        }
        for (GuiEventListener child : children()) {
            if (child instanceof EditBox box && box.getValue().equals(focused)) {
                setFocused(box);
                box.moveCursorToEnd(false);
                return;
            }
        }
    }

    protected List<RowList> lists() {
        return children().stream().filter(RowList.class::isInstance).map(RowList.class::cast).toList();
    }

    @Override
    public void startEdit(RowList list, EditorRow row) {
        Editable wanted = row.edit();
        if (editing != null && editing.key().equals(wanted.key())) {
            if (editBox != null) {
                setFocused(editBox);
            }
            return;
        }
        finishEdit();
        editing = wanted;
        editList = list;
        typed = null;
        refresh();
        addEditWidgets();
    }

    protected void startEdit(String key) {
        for (RowList list : lists()) {
            for (int index = 0; index < list.rowCount(); index++) {
                EditorRow row = list.row(index);
                if (row.edit() != null && row.edit().key().equals(key)) {
                    list.reveal(index);
                    startEdit(list, row);
                    return;
                }
            }
        }
    }

    protected int infoFor(List<EditorRow> rows, int least) {
        int most = infoRoom(least);
        int lines = infoLinesFor(summary(), least, most);
        for (EditorRow row : rows) {
            lines = Math.max(lines, infoLinesFor(row.help(), least, most));
        }
        return lines;
    }

    protected int infoRoom(int least) {
        return Math.max(least, (footerY() - firstRow()) / INFO_SHARE / EditorStyle.LINE);
    }

    @Override
    public boolean editing(String key) {
        return editing != null && editing.key().equals(key);
    }

    @Override
    public void scrolled(RowList list) {
        if (list == editList) {
            placeEdit();
        }
        menu = null;
    }

    @Override
    public void openMenu(RowList.Area anchor, List<MenuOption> options) {
        finishEdit();
        menu = new ChoiceMenu(font, options.stream().map(option -> new MenuOption(option.label(), option.help(),
                option.current(), () -> {
            menu = null;
            option.pick().run();
        })).toList(), anchor.x(), anchor.y(), anchor.y() + anchor.height(), anchor.width(), width, height);
    }

    public void stopEditing() {
        finishEdit();
    }

    protected void finishEdit() {
        if (editing == null) {
            return;
        }
        Editable finished = editing;
        editing = null;
        typed = null;
        editList = null;
        if (editBox != null) {
            removeWidget(editBox);
            editBox = null;
        }
        if (clearButton != null) {
            removeWidget(clearButton);
            clearButton = null;
        }
        finished.finished();
        refresh();
    }

    private void restoreEdit() {
        if (editing == null) {
            return;
        }
        String key = editing.key();
        editList = lists().stream().filter(list -> list.hasRow(key)).findFirst().orElse(null);
        if (editList == null) {
            editing = null;
            typed = null;
            return;
        }
        addEditWidgets();
    }

    private void addEditWidgets() {
        String text = typed != null ? typed : editing.text();
        editBox = switch (editing.kind()) {
            case WHOLE, DECIMAL, SIGNED_WHOLE, SIGNED_DECIMAL -> NumberBox.typed(font, 0, 0, 1, editing.hint(), editing.kind(),
                    text, this::typed);
            case TEXT -> {
                EditBox box = new EditBox(font, 0, 0, 1, EditorStyle.BOX_HEIGHT, editing.hint());
                box.setMaxLength(EDIT_LENGTH);
                box.setValue(text);
                box.setResponder(this::typed);
                yield box;
            }
        };
        addRenderableWidget(editBox);
        if (editing.clearable()) {
            Component clear = EditorText.t("clear");
            clearButton = addRenderableWidget(new FlatButton(0, 0, font.width(clear) + EditorStyle.BUTTON_TEXT_ROOM,
                    EditorStyle.BOX_HEIGHT, clear, pressed -> {
                Editable cleared = editing;
                cleared.clear();
                finishEdit();
            }, FlatButton.Kind.QUIET));
        }
        setFocused(editBox);
        placeEdit();
        if (editBox != null) {
            editBox.moveCursorToStart(false);
            editBox.moveCursorToEnd(false);
        }
    }

    private void typed(String text) {
        if (editing == null) {
            return;
        }
        typed = text;
        boolean fits = editing.accept(text);
        if (editBox != null) {
            editBox.setTextColor(fits ? EditorStyle.TEXT : EditorStyle.BAD);
        }
        refresh();
    }

    private void placeEdit() {
        if (editing == null || editList == null || editBox == null) {
            return;
        }
        RowList.Area area = editList.editArea(editing.key());
        if (area == null) {
            Editable lost = editing;
            editing = null;
            removeWidget(editBox);
            editBox = null;
            if (clearButton != null) {
                removeWidget(clearButton);
                clearButton = null;
            }
            lost.finished();
            return;
        }
        boolean shown = editList.shows(area);
        editBox.visible = shown;
        editBox.setX(area.x());
        editBox.setY(area.y());
        editBox.setWidth(area.width());
        if (clearButton != null) {
            clearButton.visible = shown;
            clearButton.setX(area.x() - EditorStyle.GAP - clearButton.getWidth());
            clearButton.setY(area.y());
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (menu != null) {
            ChoiceMenu open = menu;
            menu = null;
            if (open.inside(mouseX, mouseY)) {
                open.click(mouseX, mouseY);
                return true;
            }
            return true;
        }
        for (CrumbArea area : crumbAreas) {
            if (!area.last() && mouseX >= area.x() && mouseX < area.x() + area.width()
                    && mouseY >= area.y() - 1 && mouseY < area.y() + EditorStyle.LINE) {
                jumpTo(area.crumb().screen());
                return true;
            }
        }
        if (editing != null && !insideEdit(mouseX, mouseY)) {
            finishEdit();
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (editBox != null && getFocused() != editBox && !insideEdit(mouseX, mouseY)) {
            setFocused(editBox);
        }
        return handled;
    }

    private boolean insideEdit(double mouseX, double mouseY) {
        return editBox != null && editBox.isMouseOver(mouseX, mouseY)
                || clearButton != null && clearButton.isMouseOver(mouseX, mouseY);
    }

    private void jumpTo(Screen target) {
        finishEdit();
        Screen at = this;
        boolean held = false;
        while (at instanceof EditorScreen screen && at != target) {
            held |= screen.holdsChanges();
            at = screen.parent;
        }
        if (held && !jumpWarned) {
            jumpWarned = true;
            notice(false, EditorText.t("unsaved_jump"));
            return;
        }
        minecraft.setScreen(target);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (menu != null) {
            if (menu.inside(mouseX, mouseY)) {
                menu.scroll(scrollY);
                return true;
            }
            menu = null;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (menu != null) {
            ChoiceMenu open = menu;
            switch (key) {
                case InputConstants.KEY_ESCAPE -> menu = null;
                case InputConstants.KEY_UP -> open.move(-1);
                case InputConstants.KEY_DOWN -> open.move(1);
                case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER, InputConstants.KEY_SPACE -> {
                    menu = null;
                    open.pickFocused();
                }
                default -> {
                    return super.keyPressed(key, scan, modifiers);
                }
            }
            return true;
        }
        if (editing != null && (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER
                || key == InputConstants.KEY_ESCAPE)) {
            finishEdit();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    private Component infoText() {
        if (menu != null && !menu.hoveredHelp().getString().isEmpty()) {
            return menu.hoveredHelp();
        }
        if (editing != null) {
            return editing.hint();
        }
        for (RowList list : lists()) {
            Component help = list.hoveredHelp();
            if (!help.getString().isEmpty()) {
                return help;
            }
        }
        Component summary = summary();
        return summary.getString().isEmpty() ? EditorText.t("point_hint") : summary;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        drawCrumbs(graphics, mouseX, mouseY);
        if (tabsLine >= 0) {
            graphics.fill(LEFT, tabsLine, width - LEFT, tabsLine + 1, EditorStyle.DIVIDER);
        }
        drawText(graphics);
        int lines = infoLines();
        boolean noticeShown = notice != null && System.currentTimeMillis() < noticeUntil;
        if (lines > 0) {
            drawPanel(graphics, lines, noticeShown);
        } else if (noticeShown) {
            int bottom = footerY() - EditorStyle.GAP;
            int top = bottom - EditorStyle.LINE - 2 * EditorStyle.GAP;
            graphics.fill(LEFT, top, width - LEFT, bottom, goodNotice ? EditorStyle.NOTICE_GOOD : EditorStyle.NOTICE_BAD);
            graphics.drawCenteredString(font, notice, width / 2, top + EditorStyle.GAP, goodNotice ? EditorStyle.GOOD : EditorStyle.BAD);
        }
        if (menu != null) {
            menu.render(graphics, font, mouseX, mouseY);
        }
    }

    private void drawCrumbs(GuiGraphics graphics, int mouseX, int mouseY) {
        for (CrumbArea area : crumbAreas) {
            boolean over = !area.last() && mouseX >= area.x() && mouseX < area.x() + area.width()
                    && mouseY >= area.y() - 1 && mouseY < area.y() + EditorStyle.LINE;
            int colour = area.last() || over ? EditorStyle.TEXT : EditorStyle.MUTED;
            drawScrolling(graphics, area.crumb().label(), area.x(), area.x() + area.width(), area.y(), colour);
            if (over) {
                graphics.fill(area.x(), area.y() + EditorStyle.LINE - 1, area.x() + area.width(), area.y() + EditorStyle.LINE, EditorStyle.MUTED);
            }
            if (!area.last()) {
                graphics.drawString(font, CRUMB_JOIN, area.x() + area.width(), area.y(), EditorStyle.FAINT, false);
            }
        }
        if (crumbAreas.isEmpty()) {
            graphics.drawString(font, getTitle(), LEFT, TITLE_Y, EditorStyle.TEXT, false);
        }
    }

    private void drawPanel(GuiGraphics graphics, int lines, boolean noticeShown) {
        int top = contentBottom() + EditorStyle.GAP;
        int bottom = top + infoHeight(lines);
        int back = !noticeShown ? EditorStyle.INFO : goodNotice ? EditorStyle.NOTICE_GOOD : EditorStyle.NOTICE_BAD;
        int bar = !noticeShown ? EditorStyle.ACCENT : goodNotice ? EditorStyle.GOOD : EditorStyle.BAD;
        int colour = !noticeShown ? EditorStyle.MUTED : goodNotice ? EditorStyle.GOOD : EditorStyle.BAD;
        graphics.fill(LEFT, top, width - LEFT, bottom, back);
        graphics.fill(LEFT, top, LEFT + INFO_BAR, bottom, bar);
        List<FormattedCharSequence> wrapped = font.split(noticeShown ? notice : infoText(),
                innerWidth() - 2 * INFO_PADDING - INFO_BAR);
        int y = top + INFO_PADDING;
        for (int index = 0; index < Math.min(lines, wrapped.size()); index++) {
            graphics.drawString(font, wrapped.get(index), LEFT + INFO_BAR + INFO_PADDING, y, colour, false);
            y += EditorStyle.LINE;
        }
    }

    protected int infoLinesFor(Component text, int least, int most) {
        int needed = font.split(text, innerWidth() - 2 * INFO_PADDING - INFO_BAR).size();
        return Math.max(least, Math.min(most, needed));
    }

    protected boolean infoFits(Component text, int most) {
        return font.split(text, innerWidth() - 2 * INFO_PADDING - INFO_BAR).size() <= most;
    }

    protected void drawText(GuiGraphics graphics) {
    }

    protected void drawScrolling(GuiGraphics graphics, Component text, int from, int to, int y, int colour) {
        ScrollingText.draw(graphics, font, text, from, to, y, colour);
    }

    @Override
    public void onClose() {
        finishEdit();
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private abstract static class ScrollingText extends AbstractWidget {

        private ScrollingText() {
            super(0, 0, 0, 0, Component.empty());
        }

        private static void draw(GuiGraphics graphics, Font font, Component text,
                                 int from, int to, int y, int colour) {
            renderScrollingString(graphics, font, text, from, from, y, to, y + EditorStyle.LINE, colour);
        }
    }
}
