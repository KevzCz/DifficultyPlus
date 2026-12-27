package net.pixeldreamstudios.difficultyplus.client.settings;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.pixeldreamstudios.difficultyplus.client.gui.Action;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorRow;
import net.pixeldreamstudios.difficultyplus.client.gui.PickerOption;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

final class TextsPage implements Page {

    private static final String ENTRY = "entry";

    private final Supplier<List<String>> get;
    private final Consumer<List<String>> set;
    private final Supplier<List<PickerOption>> options;
    private final Function<String, Component> naming;
    private final Accepts accepts;

    TextsPage(Supplier<List<String>> get, Consumer<List<String>> set, Supplier<List<PickerOption>> options,
              Function<String, Component> naming, Accepts accepts) {
        this.get = get;
        this.set = set;
        this.options = options;
        this.naming = naming;
        this.accepts = accepts;
    }

    private List<String> items() {
        List<String> current = get.get();
        return current == null ? new ArrayList<>() : new ArrayList<>(current);
    }

    int size() {
        return items().size();
    }

    @Override
    public List<EditorRow> rows(SettingsScreen screen) {
        List<String> items = items();
        if (items.isEmpty()) {
            return List.of(EditorRow.note(SettingsText.t("empty"), SettingsText.t("empty.hint")));
        }
        List<EditorRow> rows = new ArrayList<>();
        for (int index = 0; index < items.size(); index++) {
            String value = items.get(index);
            Entry entry = new Entry(index);
            rows.add(EditorRow.of(ItemStack.EMPTY, value.isBlank() ? SettingsText.t("new_entry") : naming.apply(value), null)
                    .withHelp(Component.literal(value))
                    .withEdit(entry.editable(screen))
                    .withButtons(new EditorRow.RowButton(SettingsText.t("remove"), () -> {
                        screen.stopEditing();
                        change(entry.index, null);
                        screen.changed();
                    }).onHover()));
        }
        return rows;
    }

    private void change(int index, String value) {
        List<String> items = items();
        if (index >= items.size()) {
            return;
        }
        if (value == null) {
            items.remove(index);
        } else {
            items.set(index, value);
        }
        set.accept(items);
    }

    @Override
    public List<Action> buttons(SettingsScreen screen) {
        return List.of(Action.of(SettingsText.t("add"), () -> {
            if (options == null) {
                add(List.of(""));
                screen.changed();
                screen.edit(ENTRY + (items().size() - 1));
                return;
            }
            screen.pickMany(options, accepts, items(), added -> add(List.copyOf(added)));
        }).start());
    }

    private void add(List<String> added) {
        List<String> items = items();
        items.addAll(added);
        set.accept(items);
    }

    private final class Entry extends Setting.Strip {

        private final int index;

        private Entry(int index) {
            super(ENTRY, null);
            this.index = index;
        }

        @Override
        String key() {
            return ENTRY + index;
        }

        @Override
        String text() {
            List<String> items = items();
            return index < items.size() ? items.get(index) : "";
        }

        @Override
        boolean accept(String text) {
            if (text.isBlank()) {
                return false;
            }
            change(index, text.trim());
            return true;
        }

        @Override
        void finished() {
            if (text().isBlank()) {
                change(index, null);
            }
        }
    }
}
