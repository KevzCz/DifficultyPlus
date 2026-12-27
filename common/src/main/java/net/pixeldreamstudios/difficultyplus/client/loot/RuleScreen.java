package net.pixeldreamstudios.difficultyplus.client.loot;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.pixeldreamstudios.difficultyplus.client.gui.Action;
import net.pixeldreamstudios.difficultyplus.client.gui.Editable;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorRow;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorScreen;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorStyle;
import net.pixeldreamstudios.difficultyplus.client.gui.MenuOption;
import net.pixeldreamstudios.difficultyplus.client.gui.NumberBox;
import net.pixeldreamstudios.difficultyplus.client.gui.RowList;
import net.pixeldreamstudios.difficultyplus.loot.LootRule;
import net.pixeldreamstudios.difficultyplus.loot.NamedRule;
import net.pixeldreamstudios.difficultyplus.loot.RuleAction;
import net.pixeldreamstudios.difficultyplus.loot.RuleOutcome;
import net.pixeldreamstudios.difficultyplus.loot.RuleSource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.stream.Stream;

public final class RuleScreen extends EditorScreen {

    private static final int INFO_LEAST = 2;
    private static final float PERCENT = 100.0F;
    private static final int NAME_LENGTH = 64;
    private static final String NAME_KEY = "name";
    private static final String PRIORITY_KEY = "priority";
    private static final String BELOW_KEY = "below_level";
    private static final String ABOVE_KEY = "above_level";
    private static final String CHANCE_KEY = "chance.";

    private final RuleDraft draft;
    private RowList list;
    private boolean leaving;
    private boolean removing;
    private boolean waiting;
    private int infoShown;

    public RuleScreen(Screen parent, RuleDraft draft) {
        super(parent, LootText.t(draft.original == null ? "rule.new" : "rule.edit"));
        this.draft = draft;
    }

    @Override
    protected Component crumb() {
        if (draft.original == null) {
            return getTitle();
        }
        return Component.literal(LootText.pretty(draft.original.id()));
    }

    @Override
    protected boolean holdsChanges() {
        return draft.changed();
    }

    @Override
    protected List<Action> actions() {
        List<Action> actions = new ArrayList<>();
        NamedRule original = draft.original;
        if (original != null && original.source() != RuleSource.DATAPACK) {
            String key = original.source() == RuleSource.OVERRIDE ? "restore" : "delete";
            actions.add(Action.of(() -> LootText.t(removing ? "sure" : key), this::remove).danger().start());
        }
        actions.add(Action.of(CommonComponents.GUI_BACK, this::onClose));
        actions.add(Action.of(LootText.t("rule.save"), this::save).primary()
                .when(() -> !waiting && (draft.original == null || draft.changed())));
        return actions;
    }

    @Override
    protected void build() {
        int top = firstRow();
        infoShown = neededInfo();
        list = rowList(LEFT, top, innerWidth(), contentBottom() - top);
    }

    @Override
    public void refresh() {
        if (list != null) {
            list.show(rows());
        }
    }

    @Override
    protected Component summary() {
        Component problem = draft.problem();
        Component sentence = LootText.sentence(draft.build());
        return problem == null ? sentence : LootText.t("rule.problem", sentence, problem);
    }

    @Override
    protected int infoLines() {
        return infoShown;
    }

    private int neededInfo() {
        return infoFor(rows(), INFO_LEAST);
    }

    @Override
    protected boolean outgrown() {
        return super.outgrown() || neededInfo() != infoShown;
    }

    private List<EditorRow> rows() {
        LootRule rule = draft.build();
        List<EditorRow> rows = new ArrayList<>();
        rows.add(EditorRow.heading(LootText.t("rule.part.which")));
        rows.add(step(LootText.t("rule.items"), draft.items.isEmpty() ? LootText.t("rule.items.empty") : LootText.items(rule),
                draft.items.isEmpty(), LootText.t("rule.items.hint"), RuleStepScreen.Step.ITEMS, null));
        rows.add(step(LootText.t("rule.tables"), draft.lootTables.isEmpty() ? LootText.t("rule.tables.any") : tables(),
                draft.lootTables.isEmpty(), LootText.t("rule.tables.hint"), RuleStepScreen.Step.PLACES, null));
        rows.add(step(LootText.t("rule.only_in"), onlyIn().getString().isEmpty() ? LootText.t("rule.only_in.any") : onlyIn(),
                onlyIn().getString().isEmpty(), LootText.t("rule.only_in.hint"), RuleStepScreen.Step.PLACES, null));
        rows.add(EditorRow.heading(LootText.t("rule.part.when")));
        rows.add(EditorRow.of(ItemStack.EMPTY, LootText.t("rule.when"), null)
                .withSide(LootText.when(draft.when())).withHelp(LootText.whenHint(draft.when()))
                .withMenu(Stream.of(RuleDraft.When.values()).map(when -> new MenuOption(LootText.when(when),
                        LootText.whenHint(when), when == draft.when(), () -> {
                    draft.when(when);
                    changed();
                })).toList()));
        if (draft.when().usesBelow()) {
            rows.add(level(BELOW_KEY, LootText.t("rule.below_level"), LootText.t("rule.below_level.hint"),
                    () -> draft.minLevel, value -> draft.minLevel = value));
        }
        if (draft.when().usesAbove()) {
            rows.add(level(ABOVE_KEY, LootText.t("rule.above_level"), LootText.t("rule.above_level.hint"),
                    () -> draft.maxLevel, value -> draft.maxLevel = value));
        }
        switch (draft.when()) {
            case EVERY -> outcome(rows, LootText.t("rule.part.what"), draft.always, RuleStepScreen.Step.SWAP_ALWAYS);
            case BELOW -> outcome(rows, LootText.t("rule.part.what"), draft.below, RuleStepScreen.Step.SWAP_BELOW);
            case ABOVE -> outcome(rows, LootText.t("rule.part.what"), draft.above, RuleStepScreen.Step.SWAP_ABOVE);
            case OUTSIDE -> {
                outcome(rows, LootText.t("rule.part.below", levelText(draft.minLevel)), draft.below, RuleStepScreen.Step.SWAP_BELOW);
                outcome(rows, LootText.t("rule.part.above", levelText(draft.maxLevel)), draft.above, RuleStepScreen.Step.SWAP_ABOVE);
            }
            case CHANCE -> {
            }
        }
        if (draft.when() != RuleDraft.When.EVERY) {
            rows.add(EditorRow.heading(LootText.t("rule.part.chance")));
            rows.add(step(LootText.t("rule.odds"), draft.odds.isEmpty() ? LootText.t("rule.odds.normal")
                            : LootText.odds(rule.odds()), draft.odds.isEmpty(), LootText.t("rule.odds.hint"),
                    RuleStepScreen.Step.ODDS, null));
        }
        rows.add(EditorRow.heading(LootText.t("rule.part.details")));
        rows.add(nameRow());
        rows.add(EditorRow.of(ItemStack.EMPTY, LootText.t("rule.priority"), null)
                .withSide(Component.literal(Integer.toString(draft.priority))).withHelp(LootText.t("rule.priority.hint"))
                .withEdit(number(PRIORITY_KEY, LootText.t("rule.priority.edit"), Editable.Kind.SIGNED_WHOLE,
                        () -> draft.priority, value -> draft.priority = value, Integer.MIN_VALUE, Integer.MAX_VALUE)));
        rows.add(EditorRow.of(ItemStack.EMPTY, LootText.t("rule.enabled"), () -> {
            draft.enabled = !draft.enabled;
            changed();
        }).withSwitch(draft.enabled).withHelp(LootText.t("rule.enabled.hint")));
        return rows;
    }

    private Component tables() {
        return LootText.list(draft.lootTables.stream().map(LootText::tableName).toList());
    }

    private Component onlyIn() {
        List<Component> places = new ArrayList<>();
        draft.structures.forEach(pattern -> places.add(LootText.placeName(pattern)));
        draft.dimensions.forEach(pattern -> places.add(LootText.placeName(pattern)));
        return places.isEmpty() ? Component.empty() : LootText.list(places);
    }

    private static Component levelText(int level) {
        return level > 0 ? Component.literal(Integer.toString(level)) : LootText.t("rule.level_unset");
    }

    private EditorRow step(Component title, Component value, boolean empty, Component help, RuleStepScreen.Step step,
                           OutcomeDraft outcome) {
        return EditorRow.of(ItemStack.EMPTY, title, () -> minecraft.setScreen(new RuleStepScreen(this, draft, step, outcome)))
                .withSide(value, empty ? EditorStyle.MUTED : EditorStyle.VALUE).withHelp(help).withChevron();
    }

    private void outcome(List<EditorRow> rows, Component heading, OutcomeDraft outcome, RuleStepScreen.Step swap) {
        rows.add(EditorRow.heading(heading));
        rows.add(EditorRow.of(ItemStack.EMPTY, LootText.t("rule.action"), null)
                .withSide(LootText.action(outcome.action)).withHelp(LootText.actionHint(outcome.action))
                .withMenu(Stream.of(RuleAction.values()).map(action -> new MenuOption(LootText.action(action),
                        LootText.actionHint(action), action == outcome.action, () -> {
                    outcome.action = action;
                    changed();
                })).toList()));
        if (outcome.swaps()) {
            rows.add(step(LootText.t("rule.with"), outcome.with.isEmpty() ? LootText.t("rule.with.none")
                            : LootText.replacementList(outcome.build()), outcome.with.isEmpty(), LootText.t("rule.with.hint"),
                    swap, outcome));
        }
        rows.add(EditorRow.of(ItemStack.EMPTY, LootText.t("rule.how_often"), null)
                .withSide(outcome.chance >= RuleOutcome.ALWAYS ? LootText.t("rule.how_often.always")
                        : LootText.t("rule.how_often.share", LootText.chance(outcome.chance)))
                .withHelp(LootText.t("rule.how_often.hint"))
                .withEdit(number(CHANCE_KEY + swap.name(), LootText.t("rule.how_often.edit"), Editable.Kind.WHOLE,
                        () -> Math.round(outcome.chance * PERCENT),
                        value -> outcome.chance = value / PERCENT, 0, Math.round(PERCENT))));
    }

    private EditorRow level(String key, Component title, Component help, IntSupplier get, IntConsumer set) {
        int value = get.getAsInt();
        return EditorRow.of(ItemStack.EMPTY, title, null)
                .withSide(levelText(value), value > 0 ? EditorStyle.VALUE : EditorStyle.WARN).withHelp(help)
                .withEdit(number(key, LootText.t("rule.level.edit", LootRule.HIGHEST_LEVEL), Editable.Kind.WHOLE,
                        get, set, 1, LootRule.HIGHEST_LEVEL));
    }

    private EditorRow nameRow() {
        String shown = draft.name.isBlank() ? draft.suggestedName() : draft.name;
        EditorRow row = EditorRow.of(ItemStack.EMPTY, LootText.t("rule.name"), null)
                .withSide(Component.literal(shown), draft.name.isBlank() ? EditorStyle.MUTED : EditorStyle.VALUE);
        if (draft.nameLocked()) {
            return row.withHelp(LootText.t("rule.name.locked", draft.original.id().toString()));
        }
        return row.withHelp(LootText.t("rule.name.hint")).withEdit(new Editable() {
            @Override
            public String key() {
                return NAME_KEY;
            }

            @Override
            public String text() {
                return draft.name;
            }

            @Override
            public boolean accept(String text) {
                draft.name = text.length() > NAME_LENGTH ? text.substring(0, NAME_LENGTH) : text;
                return true;
            }

            @Override
            public Component hint() {
                return LootText.t("rule.name.edit");
            }

            @Override
            public void finished() {
                changed();
            }
        });
    }

    private Editable number(String key, Component hint, Editable.Kind kind, IntSupplier get, IntConsumer set,
                            int lowest, int highest) {
        return new Editable() {
            @Override
            public String key() {
                return key;
            }

            @Override
            public String text() {
                int value = get.getAsInt();
                return kind == Editable.Kind.SIGNED_WHOLE || value > 0 ? Integer.toString(value) : "";
            }

            @Override
            public boolean accept(String text) {
                Double value = NumberBox.read(text);
                if (value == null) {
                    return false;
                }
                boolean fits = value >= lowest && value <= highest;
                if (fits) {
                    set.accept((int) Math.round(value));
                }
                return fits;
            }

            @Override
            public Component hint() {
                return hint;
            }

            @Override
            public Kind kind() {
                return kind;
            }

            @Override
            public void finished() {
                changed();
            }
        };
    }

    void changed() {
        leaving = false;
        removing = false;
        refresh();
    }

    private void save() {
        stopEditing();
        Component problem = draft.problem();
        if (problem != null) {
            notice(false, problem);
            return;
        }
        NamedRule named = draft.named();
        waiting = true;
        ClientLoot.save(named);
        if (draft.renamed(named)) {
            ClientLoot.remove(draft.original.id());
        }
    }

    private void remove() {
        if (!removing) {
            removing = true;
            return;
        }
        removing = false;
        waiting = true;
        ClientLoot.remove(draft.original.id());
    }

    @Override
    public void notice(boolean good, Component text) {
        if (waiting) {
            waiting = false;
            if (good) {
                minecraft.setScreen(parent);
                if (parent instanceof EditorScreen screen) {
                    screen.notice(true, text);
                }
                return;
            }
        }
        super.notice(good, text);
    }

    @Override
    public void onClose() {
        stopEditing();
        if (draft.changed() && !leaving) {
            leaving = true;
            notice(false, LootText.t("notice.unsaved"));
            return;
        }
        super.onClose();
    }
}
