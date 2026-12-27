package net.pixeldreamstudios.difficultyplus.client.loot;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.pixeldreamstudios.difficultyplus.client.gui.Action;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorRow;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorScreen;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorStyle;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorText;
import net.pixeldreamstudios.difficultyplus.client.gui.MenuOption;
import net.pixeldreamstudios.difficultyplus.client.gui.NumberBox;
import net.pixeldreamstudios.difficultyplus.client.gui.PickerScreen;
import net.pixeldreamstudios.difficultyplus.client.gui.RowList;
import net.pixeldreamstudios.difficultyplus.client.gui.SearchText;
import net.pixeldreamstudios.difficultyplus.loot.LootRule;
import net.pixeldreamstudios.difficultyplus.loot.Patterns;
import net.pixeldreamstudios.difficultyplus.loot.RuleOutcome;
import net.pixeldreamstudios.difficultyplus.loot.editor.TableRow;
import net.pixeldreamstudios.difficultyplus.network.TableContentsPayload;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

public final class LootTableScreen extends EditorScreen {

    private static final int SEARCH_LENGTH = 128;
    private static final int LEVEL_WIDTH = 48;
    private static final int INFO_LINES = 2;
    private static final PickerScreen.Typed TYPED =
            new PickerScreen.Typed(LootText.t("picker.hint"), LootText.t("picker.patterns"),
                    EditorText.t("loading"), Patterns::valid);

    private final ResourceLocation table;
    private final ResourceLocation structure;
    private final Set<ResourceLocation> selected = new LinkedHashSet<>();
    private String search = "";
    private Filter filter = Filter.ALL;
    private int preview;
    private int asked = -1;
    private RowList list;
    private RuleDraft pending;

    private enum Filter {
        ALL,
        RULED,
        FREE;

        private Component label() {
            return LootText.t("table.filter." + name().toLowerCase(Locale.ROOT));
        }
    }

    public LootTableScreen(Screen parent, ResourceLocation table, ResourceLocation structure) {
        super(parent, Component.literal(LootText.pretty(table)));
        this.table = table;
        this.structure = structure;
        if (ClientLoot.here() != null) {
            preview = ClientLoot.here().level().orElse(0);
        }
    }

    @Override
    protected List<Action> actions() {
        return List.of(
                Action.of(() -> LootText.t(allShownTicked() ? "table.untick_shown" : "table.tick_shown"), this::tickShown)
                        .start(),
                Action.of(CommonComponents.GUI_BACK, this::onClose),
                Action.of(LootText.t("table.remove"), () -> open(draft(selected).removing())).when(() -> !selected.isEmpty()),
                Action.of(LootText.t("table.replace"), this::replace).when(() -> !selected.isEmpty()),
                Action.of(() -> selected.isEmpty() ? LootText.t("table.rule_whole")
                        : LootText.t("table.rule_selected", selected.size()), () -> open(draft(selected))).primary());
    }

    @Override
    protected void build() {
        int y = firstRow();
        Component levelName = LootText.t("table.preview");
        int filterWidth = dropdownWidth(Stream.of(Filter.values())
                .map(value -> (Component) LootText.t("table.filter.button", value.label())).toList());
        int levelStart = width - LEFT - LEVEL_WIDTH;
        int filterStart = levelStart - 2 * EditorStyle.GAP - font.width(levelName) - EditorStyle.GAP - filterWidth;
        EditBox box = new EditBox(font, LEFT + 1, y + 1, filterStart - LEFT - EditorStyle.GAP - 2,
                EditorStyle.BUTTON_HEIGHT - 2, EditorText.t("search"));
        box.setMaxLength(SEARCH_LENGTH);
        box.setHint(EditorText.t("search"));
        box.setValue(search);
        box.setResponder(text -> {
            search = text;
            list.setScrollAmount(0);
            refresh();
        });
        addRenderableWidget(box);
        dropdown(filterStart, y, filterWidth, LootText.t("table.filter.button", filter.label()),
                () -> Stream.of(Filter.values()).map(value -> new MenuOption(value.label(), value == filter, () -> {
                    filter = value;
                    list.setScrollAmount(0);
                    relayout();
                })).toList());
        NumberBox level = NumberBox.whole(font, levelStart, y + 2, LEVEL_WIDTH, levelName, preview, value -> {
            preview = (int) Math.min(value, LootRule.HIGHEST_LEVEL);
            refresh();
        });
        level.setTooltip(Tooltip.create(LootText.t("table.preview.hint")));
        addRenderableWidget(level);
        int top = y + EditorStyle.BUTTON_HEIGHT + EditorStyle.GAP;
        list = rowList(LEFT, top, innerWidth(), contentBottom() - top);
    }

    @Override
    protected void drawText(GuiGraphics graphics) {
        Component levelName = LootText.t("table.preview");
        graphics.drawString(font, levelName, width - LEFT - LEVEL_WIDTH - EditorStyle.GAP - font.width(levelName),
                firstRow() + (EditorStyle.BUTTON_HEIGHT - EditorStyle.LINE) / 2 + 1, EditorStyle.MUTED, false);
    }

    @Override
    protected Component summary() {
        TableContentsPayload contents = ClientLoot.table(table);
        Component info = Component.literal(table.toString());
        if (contents != null) {
            info = contents.unread() > 0
                    ? LootText.t("table.info_unread", table.toString(), contents.rows().size(), contents.unread())
                    : LootText.t("table.info", table.toString(), contents.rows().size());
        }
        return LootRows.lines(LootText.t("table.hint"), info);
    }

    @Override
    protected int infoLines() {
        return infoLinesFor(summary(), INFO_LINES, infoRoom(INFO_LINES));
    }

    private RuleDraft draft(Set<ResourceLocation> items) {
        RuleDraft draft = RuleDraft.empty().inTable(table).withItems(items);
        if (structure != null) {
            draft.inStructure(structure);
        }
        return draft;
    }

    private void open(RuleDraft draft) {
        minecraft.setScreen(new RuleScreen(this, draft));
    }

    private void replace() {
        minecraft.setScreen(new PickerScreen(this, LootText.t("table.replace"), PickerOptions::items, true, TYPED, List.of(),
                values -> pending = draft(selected).replacing(values)));
    }

    @Override
    public void tick() {
        super.tick();
        if (pending != null && minecraft.screen == this) {
            RuleDraft opened = pending;
            pending = null;
            open(opened);
        }
    }

    private boolean allShownTicked() {
        List<ResourceLocation> shown = shownRows().stream().map(TableRow::item).toList();
        return !shown.isEmpty() && selected.containsAll(shown);
    }

    private void tickShown() {
        List<ResourceLocation> shown = shownRows().stream().map(TableRow::item).toList();
        if (selected.containsAll(shown)) {
            shown.forEach(selected::remove);
        } else {
            selected.addAll(shown);
        }
        refresh();
    }

    @Override
    public void refresh() {
        if (list == null) {
            return;
        }
        if (asked != ClientLoot.revision()) {
            asked = ClientLoot.revision();
            ClientLoot.askTable(table);
        }
        if (ClientLoot.table(table) == null) {
            list.show(List.of(EditorRow.note(EditorText.t("loading"), Component.empty())));
            return;
        }
        List<EditorRow> rows = shownRows().stream().map(this::row).toList();
        list.show(rows.isEmpty() ? List.of(EditorRow.note(LootText.t("table.empty"), Component.empty())) : rows);
    }

    private List<TableRow> shownRows() {
        TableContentsPayload contents = ClientLoot.table(table);
        if (contents == null) {
            return List.of();
        }
        return contents.rows().stream().filter(row -> {
            Item item = BuiltInRegistries.ITEM.get(row.item());
            if (!SearchText.matches(search, row.item().toString(), item.getDescription().getString())) {
                return false;
            }
            return filter == Filter.ALL || (filter == Filter.RULED) != rulesFor(item).isEmpty();
        }).toList();
    }

    private List<ClientLoot.ClientRule> rulesFor(Item item) {
        return ClientLoot.rulesFor(table, item).stream()
                .filter(rule -> structure == null || rule.rule().structures().isEmpty()
                        || rule.rule().structures().contains(structure.toString())).toList();
    }

    private EditorRow row(TableRow row) {
        Item item = BuiltInRegistries.ITEM.get(row.item());
        List<ClientLoot.ClientRule> rules = rulesFor(item);
        Component odds = row.via().isEmpty()
                ? LootText.t("table.row", LootText.chance(row.chance()), LootText.range(row.minCount(), row.maxCount()))
                : LootText.t("table.row_via", LootText.chance(row.chance()),
                LootText.range(row.minCount(), row.maxCount()), LootText.placeName(row.via()));
        List<Component> help = new ArrayList<>();
        help.add(odds);
        help.add(Component.literal(row.item().toString()));
        rules.forEach(rule -> help.add(LootText.sentence(rule.rule())));
        boolean chosen = selected.contains(row.item());
        EditorRow shown = EditorRow.of(new ItemStack(item), item.getDescription(), () -> toggle(row.item()))
                .withCheck(chosen).withChosen(chosen).withHelp(LootRows.lines(help.toArray(Component[]::new)));
        if (rules.isEmpty()) {
            return shown.withSide(Component.literal(LootText.chance(row.chance())), EditorStyle.FAINT);
        }
        return shown.withSide(verdict(rules), colour(rules)).withButtons(new EditorRow.RowButton(
                rules.size() == 1 ? LootText.t("table.edit_rule") : LootText.t("rule_count", rules.size()),
                () -> openRules(row.item(), rules)).onHover());
    }

    private void openRules(ResourceLocation item, List<ClientLoot.ClientRule> rules) {
        minecraft.setScreen(rules.size() == 1
                ? new RuleScreen(this, RuleDraft.of(rules.getFirst().named()))
                : LootHomeScreen.rules(this, item.toString()));
    }

    private Component verdict(List<ClientLoot.ClientRule> rules) {
        if (preview <= 0) {
            return LootText.brief(rules.getFirst().rule());
        }
        for (ClientLoot.ClientRule rule : rules) {
            RuleOutcome outcome = rule.rule().outcomeAt(preview);
            if (outcome != null) {
                return LootText.outcome(outcome);
            }
        }
        float odds = oddsAt(rules);
        return odds == 1 ? LootText.t("verdict.drops") : LootText.t("verdict.odds", LootText.multiplier(odds));
    }

    private float oddsAt(List<ClientLoot.ClientRule> rules) {
        float odds = 1;
        for (ClientLoot.ClientRule rule : rules) {
            odds *= rule.rule().oddsAt(preview);
        }
        return odds;
    }

    private int colour(List<ClientLoot.ClientRule> rules) {
        if (preview <= 0) {
            return EditorStyle.VALUE;
        }
        boolean changed = rules.stream().anyMatch(rule -> rule.rule().outcomeAt(preview) != null);
        return changed ? EditorStyle.WARN : oddsAt(rules) == 1 ? EditorStyle.MUTED : EditorStyle.VALUE;
    }

    private void toggle(ResourceLocation item) {
        if (!selected.remove(item)) {
            selected.add(item);
        }
        refresh();
    }
}
