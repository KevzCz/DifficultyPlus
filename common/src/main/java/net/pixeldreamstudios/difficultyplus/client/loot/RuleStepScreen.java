package net.pixeldreamstudios.difficultyplus.client.loot;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.pixeldreamstudios.difficultyplus.client.gui.Action;
import net.pixeldreamstudios.difficultyplus.client.gui.Editable;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorRow;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorScreen;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorText;
import net.pixeldreamstudios.difficultyplus.client.gui.MenuOption;
import net.pixeldreamstudios.difficultyplus.client.gui.NumberBox;
import net.pixeldreamstudios.difficultyplus.client.gui.PickerOption;
import net.pixeldreamstudios.difficultyplus.client.gui.PickerScreen;
import net.pixeldreamstudios.difficultyplus.client.gui.RowList;
import net.pixeldreamstudios.difficultyplus.loot.LootRule;
import net.pixeldreamstudios.difficultyplus.loot.OddsPoint;
import net.pixeldreamstudios.difficultyplus.loot.Patterns;
import net.pixeldreamstudios.difficultyplus.loot.Replacement;
import net.pixeldreamstudios.difficultyplus.loot.ReplacementType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RuleStepScreen extends EditorScreen {

    private static final int INFO_LEAST = 2;
    private static final int LEVEL_STEP = 20;
    private static final Pattern RANGE = Pattern.compile("\\s*(\\d{1,4})\\s*(?:[-–~]\\s*(\\d{1,4}))?\\s*");
    private static final String RANGE_JOIN = "-";
    private static final String COUNT_KEY = "count.";
    private static final String WEIGHT_KEY = "weight.";
    private static final String LEVEL_KEY = "level.";
    private static final String TIMES_KEY = "times.";
    private static final PickerScreen.Typed TYPED =
            new PickerScreen.Typed(LootText.t("picker.hint"), LootText.t("picker.patterns"),
                    EditorText.t("loading"), Patterns::valid);

    public enum Step {
        ITEMS,
        PLACES,
        SWAP_ALWAYS,
        SWAP_BELOW,
        SWAP_ABOVE,
        ODDS;

        private boolean swaps() {
            return this == SWAP_ALWAYS || this == SWAP_BELOW || this == SWAP_ABOVE;
        }
    }

    private final RuleDraft draft;
    private final Step step;
    private final OutcomeDraft outcome;
    private RowList list;
    private int infoShown;

    public RuleStepScreen(RuleScreen parent, RuleDraft draft, Step step, OutcomeDraft outcome) {
        super(parent, title(step));
        this.draft = draft;
        this.step = step;
        this.outcome = outcome;
    }

    private static Component title(Step step) {
        return LootText.t("step." + (step.swaps() ? "swap" : step.name().toLowerCase(Locale.ROOT)));
    }

    @Override
    protected List<Action> actions() {
        List<Action> actions = new ArrayList<>();
        switch (step) {
            case ITEMS -> {
                actions.add(picker("rule.add_items", PickerOptions::items, true, draft.items, draft.items::addAll));
                actions.add(picker("rule.add_tags", PickerOptions::itemTags, true, draft.items, draft.items::addAll));
            }
            case PLACES -> {
                actions.add(picker("rule.add_tables", PickerOptions::lootTables, true, draft.lootTables, draft.lootTables::addAll));
                actions.add(picker("rule.add_dungeons", PickerOptions::structures, true, draft.structures, draft.structures::addAll));
                actions.add(picker("rule.add_dimensions", PickerOptions::dimensions, true, draft.dimensions, draft.dimensions::addAll));
            }
            case SWAP_ALWAYS, SWAP_BELOW, SWAP_ABOVE -> {
                actions.add(swapPicker("rule.add_items", PickerOptions::items, ReplacementType.ITEM));
                actions.add(swapPicker("rule.add_tags", PickerOptions::itemTags, ReplacementType.TAG));
                actions.add(swapPicker("rule.add_tables", PickerOptions::lootTables, ReplacementType.LOOT_TABLE));
            }
            case ODDS -> actions.add(Action.of(LootText.t("odds.add"), this::addPoint).start());
        }
        actions.add(Action.of(LootText.t("step.done"), this::onClose).primary());
        return actions;
    }

    private Action picker(String key, Supplier<List<PickerOption>> options, boolean patterns, Collection<String> already,
                          Consumer<Collection<String>> picked) {
        return Action.of(LootText.t(key), () -> minecraft.setScreen(new PickerScreen(this, LootText.t(key), options, true,
                patterns ? TYPED : null, already, values -> {
            picked.accept(values);
            changed();
        }))).start();
    }

    private Action swapPicker(String key, Supplier<List<PickerOption>> options, ReplacementType type) {
        return picker(key, options, false, List.of(),
                values -> values.forEach(value -> outcome.with.add(RuleDraft.replacement(type, value))));
    }

    @Override
    protected void build() {
        int top = firstRow();
        infoShown = infoFor(rows(), INFO_LEAST);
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
        return LootText.t("step." + (step.swaps() ? "swap" : step.name().toLowerCase(Locale.ROOT)) + ".hint");
    }

    @Override
    protected int infoLines() {
        return infoShown;
    }

    @Override
    protected boolean outgrown() {
        return super.outgrown() || infoFor(rows(), INFO_LEAST) != infoShown;
    }

    private void changed() {
        if (parent instanceof RuleScreen screen) {
            screen.changed();
        }
        refresh();
    }

    private List<EditorRow> rows() {
        return switch (step) {
            case ITEMS -> itemRows();
            case PLACES -> placeRows();
            case SWAP_ALWAYS, SWAP_BELOW, SWAP_ABOVE -> swapRows();
            case ODDS -> oddsRows();
        };
    }

    private List<EditorRow> itemRows() {
        if (draft.items.isEmpty()) {
            return List.of(EditorRow.note(LootText.t("rule.items.empty"), LootText.t("rule.items.empty.hint")));
        }
        return patternRows(draft.items, LootText::itemName, LootText::itemIcon);
    }

    private List<EditorRow> patternRows(List<String> patterns, Function<String, Component> naming,
                                        Function<String, ItemStack> icon) {
        return patterns.stream().map(pattern -> EditorRow.of(icon.apply(pattern), naming.apply(pattern), null)
                .withHelp(Component.literal(pattern))
                .withButtons(removal(() -> patterns.remove(pattern)))).toList();
    }

    private EditorRow.RowButton removal(Runnable remove) {
        return new EditorRow.RowButton(LootText.t("remove"), () -> {
            stopEditing();
            remove.run();
            changed();
        }).onHover();
    }

    private List<EditorRow> placeRows() {
        List<EditorRow> rows = new ArrayList<>();
        rows.add(EditorRow.heading(LootText.t("rule.tables")));
        if (draft.lootTables.isEmpty()) {
            rows.add(EditorRow.note(LootText.t("rule.tables.any"), LootText.t("rule.tables.any.hint")));
        } else {
            rows.addAll(patternRows(draft.lootTables, LootText::tableName, pattern -> new ItemStack(Items.CHEST)));
        }
        rows.add(EditorRow.heading(LootText.t("rule.only_in")));
        if (draft.structures.isEmpty() && draft.dimensions.isEmpty()) {
            rows.add(EditorRow.note(LootText.t("rule.only_in.any"), LootText.t("rule.only_in.any.hint")));
            return rows;
        }
        rows.addAll(patternRows(draft.structures, LootText::placeName, pattern -> new ItemStack(Items.FILLED_MAP)));
        rows.addAll(patternRows(draft.dimensions, LootText::placeName, pattern -> new ItemStack(Items.ENDER_PEARL)));
        rows.add(EditorRow.note(LootText.t("rule.places.mobs"), LootText.t("rule.places.mobs.hint")));
        return rows;
    }

    private List<EditorRow> swapRows() {
        List<EditorRow> rows = new ArrayList<>();
        boolean several = outcome.with.size() > 1;
        if (several) {
            rows.add(EditorRow.of(ItemStack.EMPTY, LootText.t("rule.give"), null)
                    .withSide(LootText.t(outcome.all ? "rule.give_all" : "rule.give_one"))
                    .withHelp(LootText.t(outcome.all ? "rule.give_all.hint" : "rule.give_one.hint"))
                    .withMenu(List.of(give(false), give(true))));
        }
        if (outcome.with.isEmpty()) {
            rows.add(EditorRow.note(LootText.t("rule.swap.empty"), LootText.t("rule.swap.empty.hint")));
            return rows;
        }
        int total = outcome.with.stream().mapToInt(Replacement::weight).sum();
        for (int index = 0; index < outcome.with.size(); index++) {
            Replacement replacement = outcome.with.get(index);
            int at = index;
            rows.add(EditorRow.of(LootText.replacementIcon(replacement), LootText.replacementTarget(replacement), null)
                    .withSide(LootText.t("rule.count", LootText.countText(replacement)))
                    .withHelp(LootText.t(replacement.type() == ReplacementType.LOOT_TABLE ? "rule.count.table_hint"
                            : "rule.count.hint", replacement.id().toString()))
                    .withEdit(countEdit(at))
                    .withButtons(removal(() -> outcome.with.remove(at))));
            if (several && !outcome.all) {
                rows.add(EditorRow.of(ItemStack.EMPTY, LootText.t("rule.weight"), null).withIndent()
                        .withSide(LootText.t("rule.weight.value", replacement.weight(),
                                LootText.chance(replacement.weight() / (float) total)))
                        .withHelp(LootText.t("rule.weight.hint"))
                        .withEdit(weightEdit(at)));
            }
        }
        return rows;
    }

    private MenuOption give(boolean all) {
        return new MenuOption(LootText.t(all ? "rule.give_all" : "rule.give_one"),
                LootText.t(all ? "rule.give_all.hint" : "rule.give_one.hint"), outcome.all == all, () -> {
            outcome.all = all;
            changed();
        });
    }

    private Editable countEdit(int index) {
        return new StepEdit(COUNT_KEY + index, LootText.t("rule.count.edit"), Editable.Kind.TEXT) {
            @Override
            public String text() {
                Replacement replacement = outcome.with.get(index);
                if (!replacement.counted()) {
                    return "";
                }
                int low = Math.max(1, replacement.minCount());
                int high = replacement.highest();
                return low >= high ? Integer.toString(low) : low + RANGE_JOIN + high;
            }

            @Override
            public boolean accept(String text) {
                if (index >= outcome.with.size()) {
                    return false;
                }
                Replacement old = outcome.with.get(index);
                if (text.isBlank()) {
                    outcome.with.set(index, new Replacement(old.type(), old.id(), old.weight(),
                            Replacement.SAME_COUNT, Replacement.SAME_COUNT));
                    return true;
                }
                Matcher matcher = RANGE.matcher(text);
                if (!matcher.matches()) {
                    return false;
                }
                int low = Integer.parseInt(matcher.group(1));
                int high = matcher.group(2) == null ? low : Integer.parseInt(matcher.group(2));
                if (low < 1 || high < low || high > Replacement.MAX_COUNT) {
                    return false;
                }
                outcome.with.set(index, new Replacement(old.type(), old.id(), old.weight(), low, high));
                return true;
            }
        };
    }

    private Editable weightEdit(int index) {
        return new StepEdit(WEIGHT_KEY + index, LootText.t("rule.weight.edit", Replacement.MAX_WEIGHT), Editable.Kind.WHOLE) {
            @Override
            public String text() {
                return Integer.toString(outcome.with.get(index).weight());
            }

            @Override
            public boolean accept(String text) {
                Double value = NumberBox.read(text);
                if (value == null || index >= outcome.with.size() || value < 1 || value > Replacement.MAX_WEIGHT) {
                    return false;
                }
                Replacement old = outcome.with.get(index);
                outcome.with.set(index, new Replacement(old.type(), old.id(), (int) Math.round(value),
                        old.minCount(), old.maxCount()));
                return true;
            }
        };
    }

    private List<EditorRow> oddsRows() {
        if (draft.odds.isEmpty()) {
            return List.of(EditorRow.note(LootText.t("odds.empty"), LootText.t("odds.empty.hint")));
        }
        List<EditorRow> rows = new ArrayList<>();
        for (int index = 0; index < draft.odds.size(); index++) {
            OddsPoint point = draft.odds.get(index);
            int at = index;
            rows.add(EditorRow.of(new ItemStack(Items.EXPERIENCE_BOTTLE), LootText.t("odds.level"), null)
                    .withSide(Component.literal(Integer.toString(point.level())))
                    .withHelp(LootText.t("odds.level.hint"))
                    .withEdit(levelEdit(at))
                    .withButtons(removal(() -> draft.odds.remove(at))));
            rows.add(EditorRow.of(ItemStack.EMPTY, LootText.t("odds.times"), null).withIndent()
                    .withSide(LootText.t("odds.times.value", LootText.multiplier(point.multiplier())))
                    .withHelp(LootText.t("odds.times.hint"))
                    .withEdit(timesEdit(at)));
        }
        return rows;
    }

    private Editable levelEdit(int index) {
        return new StepEdit(LEVEL_KEY + index, LootText.t("rule.level.edit", LootRule.HIGHEST_LEVEL), Editable.Kind.WHOLE) {
            @Override
            public String text() {
                return Integer.toString(draft.odds.get(index).level());
            }

            @Override
            public boolean accept(String text) {
                Double value = NumberBox.read(text);
                if (value == null || index >= draft.odds.size() || value > LootRule.HIGHEST_LEVEL) {
                    return false;
                }
                draft.odds.set(index, new OddsPoint((int) Math.round(value), draft.odds.get(index).multiplier()));
                return true;
            }
        };
    }

    private Editable timesEdit(int index) {
        return new StepEdit(TIMES_KEY + index, LootText.t("odds.times.edit", LootText.multiplier(OddsPoint.HIGHEST).substring(1)),
                Editable.Kind.DECIMAL) {
            @Override
            public String text() {
                return LootText.multiplier(draft.odds.get(index).multiplier()).substring(1);
            }

            @Override
            public boolean accept(String text) {
                Double value = NumberBox.read(text);
                if (value == null || index >= draft.odds.size() || value > OddsPoint.HIGHEST) {
                    return false;
                }
                draft.odds.set(index, new OddsPoint(draft.odds.get(index).level(),
                        (float) Mth.clamp(value, 0, OddsPoint.HIGHEST)));
                return true;
            }
        };
    }

    private void addPoint() {
        stopEditing();
        int level = draft.odds.isEmpty() ? Math.max(1, draft.when().usesBelow() ? draft.minLevel : 1)
                : Math.min(LootRule.HIGHEST_LEVEL, draft.odds.getLast().level() + LEVEL_STEP);
        float multiplier = draft.odds.isEmpty() ? OddsPoint.UNCHANGED
                : Math.min(OddsPoint.HIGHEST, draft.odds.getLast().multiplier() + 1);
        draft.odds.add(new OddsPoint(level, multiplier));
        changed();
        startEdit(LEVEL_KEY + (draft.odds.size() - 1));
    }

    private abstract class StepEdit implements Editable {

        private final String key;
        private final Component hint;
        private final Kind kind;

        private StepEdit(String key, Component hint, Kind kind) {
            this.key = key;
            this.hint = hint;
            this.kind = kind;
        }

        @Override
        public String key() {
            return key;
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
    }
}
