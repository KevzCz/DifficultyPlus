package net.pixeldreamstudios.difficultyplus.client.settings;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.pixeldreamstudios.difficultyplus.client.gui.Action;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorRow;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorStyle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

final class ListPage<T> implements Page {

    private final Supplier<List<T>> get;
    private final Consumer<List<T>> set;
    private final Supplier<T> create;
    private final boolean ordered;
    private final Function<T, Component> label;
    private final Function<T, Component> detail;
    private final Function<T, ItemStack> icon;
    private final Function<T, Page> page;

    ListPage(Supplier<List<T>> get, Consumer<List<T>> set, Supplier<T> create, boolean ordered,
             Function<T, Component> label, Function<T, Component> detail, Function<T, ItemStack> icon,
             Function<T, Page> page) {
        this.get = get;
        this.set = set;
        this.create = create;
        this.ordered = ordered;
        this.label = label;
        this.detail = detail;
        this.icon = icon;
        this.page = page;
    }

    private List<T> items() {
        List<T> current = get.get();
        return current == null ? new ArrayList<>() : new ArrayList<>(current);
    }

    int size() {
        return items().size();
    }

    @Override
    public List<EditorRow> rows(SettingsScreen screen) {
        List<T> items = items();
        if (items.isEmpty()) {
            return List.of(EditorRow.note(SettingsText.t("empty"), SettingsText.t("empty.hint")));
        }
        List<EditorRow> rows = new ArrayList<>();
        for (int index = 0; index < items.size(); index++) {
            rows.add(row(screen, items.get(index), index, items.size()));
        }
        return rows;
    }

    private EditorRow row(SettingsScreen screen, T item, int index, int size) {
        List<EditorRow.RowButton> buttons = new ArrayList<>();
        if (ordered) {
            buttons.add(new EditorRow.RowButton(SettingsText.t("up"), () -> move(screen, index, index - 1), index > 0).onHover());
            buttons.add(new EditorRow.RowButton(SettingsText.t("down"), () -> move(screen, index, index + 1), index < size - 1).onHover());
        }
        boolean asking = screen.removing(item);
        EditorRow.RowButton remove = new EditorRow.RowButton(SettingsText.t(asking ? "sure" : "remove"), () -> remove(screen, item));
        buttons.add(asking ? remove : remove.onHover());
        Component summary = detail.apply(item);
        return EditorRow.of(icon.apply(item), label.apply(item), () -> screen.open(() -> label.apply(item), page.apply(item)))
                .withSideIfRoom(summary, EditorStyle.MUTED).withHelp(summary).withButtons(buttons).withChevron();
    }

    private void move(SettingsScreen screen, int from, int to) {
        List<T> items = items();
        Collections.swap(items, from, to);
        set.accept(items);
        screen.changed();
    }

    private void remove(SettingsScreen screen, T item) {
        if (!screen.removing(item)) {
            screen.askRemove(item);
            return;
        }
        List<T> items = items();
        items.removeIf(other -> other == item);
        set.accept(items);
        screen.askRemove(null);
        screen.changed();
    }

    @Override
    public List<Action> buttons(SettingsScreen screen) {
        return List.of(Action.of(SettingsText.t("add"), () -> {
            T item = create.get();
            List<T> items = items();
            items.add(item);
            set.accept(items);
            screen.open(() -> label.apply(item), page.apply(item));
        }).start());
    }
}
