package net.pixeldreamstudios.difficultyplus.client.loot;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.pixeldreamstudios.difficultyplus.client.gui.Action;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorRow;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorScreen;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorStyle;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorText;
import net.pixeldreamstudios.difficultyplus.client.gui.MenuOption;
import net.pixeldreamstudios.difficultyplus.client.gui.RowList;
import net.pixeldreamstudios.difficultyplus.client.gui.SearchText;
import net.pixeldreamstudios.difficultyplus.loot.LootRule;
import net.pixeldreamstudios.difficultyplus.loot.NamedRule;
import net.pixeldreamstudios.difficultyplus.loot.editor.FoundTable;
import net.pixeldreamstudios.difficultyplus.loot.editor.IndexEntry;
import net.pixeldreamstudios.difficultyplus.loot.editor.IndexKind;
import net.pixeldreamstudios.difficultyplus.loot.editor.TableKind;
import net.pixeldreamstudios.difficultyplus.network.EditorHerePayload;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

public final class LootHomeScreen extends EditorScreen {

    private static final int SEARCH_LENGTH = 128;
    private static final int INFO_LINES = 2;

    private Tab tab = Tab.HERE;
    private String search = "";
    private TableFilter filter = TableFilter.ALL;
    private ResourceLocation askedStructure;
    private int shownRules;
    private int asked = -1;
    private RowList list;

    public enum Tab {
        HERE,
        DUNGEONS,
        TABLES,
        RULES
    }

    private enum TableFilter {
        ALL,
        CHEST(TableKind.CHEST, TableKind.VAULT),
        MOB(TableKind.MOB),
        BLOCK(TableKind.BLOCK),
        ARCHAEOLOGY(TableKind.ARCHAEOLOGY),
        FISHING(TableKind.FISHING),
        OTHER(TableKind.OTHER);

        private final Set<TableKind> kinds;

        TableFilter(TableKind... kinds) {
            this.kinds = Set.of(kinds);
        }

        private boolean allows(TableKind kind) {
            return this == ALL || kinds.contains(kind);
        }

        private Component label() {
            return LootText.t("tables." + name().toLowerCase(Locale.ROOT));
        }

        private static TableFilter of(TableKind kind) {
            return Stream.of(values()).filter(filter -> filter != ALL && filter.kinds.contains(kind)).findFirst().orElse(OTHER);
        }
    }

    public LootHomeScreen(Screen parent) {
        super(parent, LootText.t("title"));
    }

    public static LootHomeScreen rules(Screen parent, String search) {
        LootHomeScreen screen = new LootHomeScreen(parent);
        screen.tab = Tab.RULES;
        screen.search = search;
        return screen;
    }

    @Override
    protected List<Action> actions() {
        return List.of(
                Action.of(LootText.t("new_rule"), () -> minecraft.setScreen(new RuleScreen(this, RuleDraft.empty()))).start(),
                Action.of(CommonComponents.GUI_DONE, this::onClose));
    }

    @Override
    protected void build() {
        shownRules = ClientLoot.rules().size();
        int top = tabs(firstRow(), Stream.of(Tab.values()).map(LootHomeScreen::tabName).toList(), tab.ordinal(),
                index -> choose(Tab.values()[index])).bottom() + EditorStyle.GAP;
        if (tab != Tab.HERE) {
            searchRow(top);
            top += EditorStyle.BUTTON_HEIGHT + EditorStyle.GAP;
        }
        list = rowList(LEFT, top, innerWidth(), contentBottom() - top);
    }

    private void searchRow(int y) {
        boolean filtered = tab == Tab.TABLES;
        int filterWidth = filtered ? dropdownWidth(Stream.of(TableFilter.values())
                .map(value -> (Component) LootText.t("tables.button", value.label())).toList()) : 0;
        int boxWidth = innerWidth() - (filtered ? filterWidth + EditorStyle.GAP : 0);
        EditBox box = new EditBox(font, LEFT + 1, y + 1, boxWidth - 2, EditorStyle.BUTTON_HEIGHT - 2, EditorText.t("search"));
        box.setMaxLength(SEARCH_LENGTH);
        box.setHint(EditorText.t("search"));
        box.setValue(search);
        box.setResponder(text -> {
            search = text;
            list.setScrollAmount(0);
            refresh();
        });
        addRenderableWidget(box);
        if (filtered) {
            dropdown(LEFT + boxWidth + EditorStyle.GAP, y, filterWidth, LootText.t("tables.button", filter.label()),
                    () -> Stream.of(TableFilter.values()).map(value -> new MenuOption(value.label(), value == filter, () -> {
                        filter = value;
                        list.setScrollAmount(0);
                        relayout();
                    })).toList());
        }
    }

    private static Component tabName(Tab tab) {
        String key = "tab." + tab.name().toLowerCase(Locale.ROOT);
        return tab == Tab.RULES ? LootText.t(key, ClientLoot.rules().size()) : LootText.t(key);
    }

    private void choose(Tab chosen) {
        stopEditing();
        tab = chosen;
        search = "";
        rebuildWidgets();
    }

    @Override
    protected Component summary() {
        return LootText.t("tab." + tab.name().toLowerCase(Locale.ROOT) + ".hint");
    }

    @Override
    protected int infoLines() {
        return INFO_LINES;
    }

    @Override
    protected boolean outgrown() {
        return super.outgrown() || ClientLoot.rules().size() != shownRules;
    }

    @Override
    public void refresh() {
        if (list == null) {
            return;
        }
        if (tab == Tab.HERE && asked != ClientLoot.revision()) {
            asked = ClientLoot.revision();
            askedStructure = null;
            ClientLoot.askHere();
        }
        list.show(switch (tab) {
            case HERE -> here();
            case DUNGEONS -> dungeons();
            case TABLES -> tables();
            case RULES -> rules();
        });
    }

    private List<EditorRow> here() {
        EditorHerePayload here = ClientLoot.here();
        if (here == null) {
            return List.of(EditorRow.note(EditorText.t("loading"), Component.empty()));
        }
        List<EditorRow> rows = new ArrayList<>();
        rows.add(EditorRow.note(here.level().map(value -> LootText.t("here.level", value))
                .orElseGet(() -> LootText.t("here.no_level")), Component.empty()));
        if (!here.looked().isEmpty()) {
            rows.add(EditorRow.heading(LootText.t("here.looking")));
            here.looked().forEach(found -> rows.add(LootRows.tableRow(this, new ItemStack(Items.CHEST), found.table(),
                    Component.empty(), here.structure().orElse(null))));
        }
        here.structure().ifPresentOrElse(structure -> {
            rows.add(EditorRow.heading(LootText.t("here.dungeon")));
            rows.add(LootRows.dungeonRow(this, structure));
            if (!structure.equals(askedStructure)) {
                askedStructure = structure;
                ClientLoot.askStructure(structure);
            }
            List<FoundTable> tables = ClientLoot.structure(structure);
            if (tables == null) {
                rows.add(EditorRow.note(LootText.t("dungeon.searching"), Component.empty()));
            } else {
                rows.addAll(LootRows.tableGroups(this, tables, structure));
            }
        }, () -> rows.add(EditorRow.note(LootText.t("here.no_dungeon"), LootText.t("here.no_dungeon.hint"))));
        return rows;
    }

    private List<EditorRow> dungeons() {
        return indexed(ClientLoot.index(IndexKind.STRUCTURE).stream()
                .filter(this::found).map(entry -> LootRows.dungeonRow(this, entry.id())).toList());
    }

    private List<EditorRow> tables() {
        return indexed(ClientLoot.index(IndexKind.LOOT_TABLE).stream()
                .filter(entry -> filter.allows(entry.table()) && found(entry))
                .map(entry -> {
                    EditorRow row = LootRows.tableRow(this, LootText.tableIcon(entry.table(), entry.id()), entry.id(),
                            Component.empty(), null);
                    return LootRows.tableRules(entry.id()) > 0 ? row
                            : row.withSide(TableFilter.of(entry.table()).label(), EditorStyle.FAINT);
                }).toList());
    }

    private static List<EditorRow> indexed(List<EditorRow> rows) {
        if (!rows.isEmpty()) {
            return rows;
        }
        return List.of(EditorRow.note(EditorText.t(ClientLoot.indexReady() ? "nothing_found" : "loading"), Component.empty()));
    }

    private boolean found(IndexEntry entry) {
        return SearchText.matches(search, entry.id().toString(), LootText.pretty(entry.id()));
    }

    private List<EditorRow> rules() {
        List<EditorRow> rows = ClientLoot.rules().stream()
                .filter(rule -> matches(rule.named()))
                .map(rule -> LootRows.ruleRow(this, rule.named())).toList();
        if (!rows.isEmpty()) {
            return rows;
        }
        return List.of(ClientLoot.rules().isEmpty()
                ? EditorRow.note(LootText.t("rules.none"), LootText.t("rules.none.hint"))
                : EditorRow.note(EditorText.t("nothing_found"), Component.empty()));
    }

    private boolean matches(NamedRule named) {
        LootRule rule = named.rule();
        return SearchText.matches(search, named.id().toString(), LootText.sentence(rule).getString(),
                String.join(" ", rule.items()), String.join(" ", rule.lootTables()), String.join(" ", rule.structures()));
    }
}
