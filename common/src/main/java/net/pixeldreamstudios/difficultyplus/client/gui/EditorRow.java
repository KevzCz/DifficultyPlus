package net.pixeldreamstudios.difficultyplus.client.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class EditorRow {

    public enum Style {
        ROW,
        NOTE,
        HEADING
    }

    public enum Mark {
        NONE,
        BOX,
        DOT
    }

    public record RowButton(Component label, Runnable action, boolean active, boolean hoverOnly) {

        public RowButton(Component label, Runnable action) {
            this(label, action, true, false);
        }

        public RowButton(Component label, Runnable action, boolean active) {
            this(label, action, active, false);
        }

        public RowButton onHover() {
            return new RowButton(label, action, active, true);
        }
    }

    private final Style style;
    private final ItemStack icon;
    private final Component title;
    private final Component detail;
    private final Runnable open;
    private Component side = Component.empty();
    private int sideColour = EditorStyle.VALUE;
    private boolean sideIfRoom;
    private Mark mark = Mark.NONE;
    private boolean on;
    private Boolean toggle;
    private boolean chevron;
    private boolean indent;
    private Runnable flip;
    private boolean chosen;
    private List<RowButton> buttons = List.of();
    private List<Component> tooltip = List.of();
    private Component help = Component.empty();
    private Editable edit;
    private List<MenuOption> menu;

    private EditorRow(Style style, ItemStack icon, Component title, Component detail, Runnable open) {
        this.style = style;
        this.icon = icon;
        this.title = title;
        this.detail = detail;
        this.open = open;
    }

    public static EditorRow of(ItemStack icon, Component title, Component detail, Runnable open) {
        return new EditorRow(Style.ROW, icon, title, detail, open);
    }

    public static EditorRow of(ItemStack icon, Component title, Runnable open) {
        return new EditorRow(Style.ROW, icon, title, Component.empty(), open);
    }

    public static EditorRow note(Component title, Component detail) {
        return new EditorRow(Style.NOTE, ItemStack.EMPTY, title, detail, null);
    }

    public static EditorRow heading(Component title) {
        return new EditorRow(Style.HEADING, ItemStack.EMPTY, title, Component.empty(), null);
    }

    public EditorRow withSide(Component text, int colour) {
        side = text;
        sideColour = colour;
        return this;
    }

    public EditorRow withSide(Component text) {
        return withSide(text, EditorStyle.VALUE);
    }

    public EditorRow withSideIfRoom(Component text, int colour) {
        sideIfRoom = true;
        return withSide(text, colour);
    }

    public EditorRow withCheck(boolean value) {
        mark = Mark.BOX;
        on = value;
        return this;
    }

    public EditorRow withDot(boolean value) {
        mark = Mark.DOT;
        on = value;
        chosen = value;
        return this;
    }

    public EditorRow withSwitch(boolean value) {
        toggle = value;
        return this;
    }

    public EditorRow withSwitch(boolean value, Runnable flipped) {
        toggle = value;
        flip = flipped;
        return this;
    }

    public EditorRow withIndent() {
        indent = true;
        return this;
    }

    public EditorRow withChevron() {
        chevron = true;
        return this;
    }

    public EditorRow withChosen(boolean value) {
        chosen = value;
        return this;
    }

    public EditorRow withButtons(RowButton... added) {
        buttons = List.of(added);
        return this;
    }

    public EditorRow withButtons(List<RowButton> added) {
        buttons = List.copyOf(added);
        return this;
    }

    public EditorRow withTooltip(List<Component> lines) {
        tooltip = List.copyOf(lines);
        return this;
    }

    public EditorRow withHelp(Component text) {
        help = text;
        return this;
    }

    public EditorRow withEdit(Editable editable) {
        edit = editable;
        return this;
    }

    public EditorRow withMenu(List<MenuOption> options) {
        menu = List.copyOf(options);
        return this;
    }

    public Style style() {
        return style;
    }

    public ItemStack icon() {
        return icon;
    }

    public Component title() {
        return title;
    }

    public Component detail() {
        return detail;
    }

    public Runnable open() {
        return open;
    }

    public Component side() {
        return side;
    }

    public boolean sideIfRoom() {
        return sideIfRoom;
    }

    public int sideColour() {
        return sideColour;
    }

    public Mark mark() {
        return mark;
    }

    public boolean on() {
        return on;
    }

    public Boolean toggle() {
        return toggle;
    }

    public boolean chevron() {
        return chevron;
    }

    public boolean indent() {
        return indent;
    }

    public Runnable flip() {
        return flip;
    }

    public boolean chosen() {
        return chosen;
    }

    public List<RowButton> buttons() {
        return buttons;
    }

    public List<Component> tooltip() {
        return tooltip;
    }

    public Component help() {
        return help;
    }

    public Editable edit() {
        return edit;
    }

    public List<MenuOption> menu() {
        return menu;
    }

    public boolean clickable() {
        return style == Style.ROW && (open != null || edit != null || menu != null);
    }
}
