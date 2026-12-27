package net.pixeldreamstudios.difficultyplus.client.gui;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class PickerScreen extends EditorScreen {

    private static final int SEARCH_LENGTH = 256;
    private static final int MOST_INFO = 3;
    private static final String TAG_MARK = "#";
    private static final String SPACE_MARK = ":";

    public record Typed(Component hint, Component rules, Component none, Predicate<String> valid) {}

    private final Supplier<List<PickerOption>> source;
    private final Consumer<Collection<String>> picked;
    private final boolean many;
    private final Typed typed;
    private final Set<String> chosen = new LinkedHashSet<>();
    private final Set<String> already;
    private List<PickerOption> options = List.of();
    private String search = "";
    private boolean searched;
    private boolean revealed;
    private RowList list;

    public PickerScreen(Screen parent, Component title, Supplier<List<PickerOption>> source, boolean many, Typed typed,
                        Collection<String> already, Consumer<Collection<String>> picked) {
        super(parent, title);
        this.source = source;
        this.many = many;
        this.typed = typed;
        this.already = Set.copyOf(already);
        this.picked = picked;
        if (!many && typed != null) {
            List<PickerOption> known = source.get();
            this.already.stream().filter(value -> known.stream().noneMatch(option -> option.value().equals(value)))
                    .findFirst().ifPresent(value -> search = value);
        }
    }

    @Override
    protected List<Action> actions() {
        List<Action> actions = new ArrayList<>();
        if (typed != null) {
            actions.add(Action.of(EditorText.t(many ? "picker.typed" : "picker.use_typed"),
                    () -> finish(List.of(search.trim()))).when(() -> !search.isBlank() && typed.valid().test(search.trim())));
        }
        actions.add(Action.of(CommonComponents.GUI_CANCEL, this::onClose));
        if (many) {
            actions.add(Action.of(() -> EditorText.t("picker.add", chosen.size()), () -> finish(chosen)).primary()
                    .when(() -> !chosen.isEmpty()));
        }
        return actions;
    }

    @Override
    protected void build() {
        EditBox box = new EditBox(font, LEFT + 1, firstRow() + 1, innerWidth() - 2, EditorStyle.BUTTON_HEIGHT - 2,
                EditorText.t("search"));
        box.setMaxLength(SEARCH_LENGTH);
        box.setHint(typed == null ? EditorText.t("search") : typed.hint());
        box.setValue(search);
        box.setResponder(text -> {
            search = text;
            searched = true;
            list.setScrollAmount(0);
            showRows();
        });
        addRenderableWidget(box);
        setInitialFocus(box);
        int top = firstRow() + EditorStyle.BUTTON_HEIGHT + EditorStyle.GAP;
        list = rowList(LEFT, top, innerWidth(), contentBottom() - top);
        revealed = false;
    }

    private void finish(Collection<String> values) {
        picked.accept(List.copyOf(values));
        onClose();
    }

    @Override
    public void refresh() {
        options = source.get();
        showRows();
    }

    @Override
    protected Component summary() {
        if (typed != null) {
            return typed.rules();
        }
        return EditorText.t(many ? "picker.help_many" : "picker.help_one");
    }

    @Override
    protected int infoLines() {
        return infoLinesFor(summary(), 1, MOST_INFO);
    }

    private void showRows() {
        List<EditorRow> rows = options.stream()
                .filter(option -> !many || !already.contains(option.value()))
                .filter(option -> !searched || SearchText.matches(search, option.value(), option.name().getString()))
                .map(this::row).toList();
        list.show(rows.isEmpty() ? List.of(EditorRow.note(nothing(), Component.empty())) : rows);
        if (!many && !searched && !revealed) {
            showCurrent(rows);
        }
    }

    private void showCurrent(List<EditorRow> rows) {
        for (int index = 0; index < rows.size(); index++) {
            if (rows.get(index).chosen()) {
                list.reveal(index);
                revealed = true;
                return;
            }
        }
    }

    private Component nothing() {
        if (!options.isEmpty()) {
            return EditorText.t("nothing_found");
        }
        return typed == null ? EditorText.t("loading") : typed.none();
    }

    private static Component source(String value) {
        String bare = value.startsWith(TAG_MARK) ? value.substring(TAG_MARK.length()) : value;
        int split = bare.indexOf(SPACE_MARK);
        return split > 0 ? Component.literal(bare.substring(0, split)) : Component.empty();
    }

    private EditorRow row(PickerOption option) {
        Component id = Component.literal(option.value());
        if (!many) {
            boolean current = already.contains(option.value());
            return EditorRow.of(option.icon(), option.name(), () -> finish(List.of(option.value())))
                    .withSide(source(option.value()), EditorStyle.FAINT).withHelp(id).withDot(current);
        }
        boolean marked = chosen.contains(option.value());
        return EditorRow.of(option.icon(), option.name(), () -> {
            if (!chosen.remove(option.value())) {
                chosen.add(option.value());
            }
            showRows();
        }).withSide(source(option.value()), EditorStyle.FAINT).withHelp(id).withCheck(marked).withChosen(marked);
    }
}
