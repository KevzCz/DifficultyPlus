package net.pixeldreamstudios.difficultyplus.client.loot;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.pixeldreamstudios.difficultyplus.client.gui.Action;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorRow;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorScreen;
import net.pixeldreamstudios.difficultyplus.client.gui.RowList;
import net.pixeldreamstudios.difficultyplus.loot.editor.FoundTable;

import java.util.ArrayList;
import java.util.List;

public final class LootDungeonScreen extends EditorScreen {

    private static final int INFO_LINES = 2;

    private final ResourceLocation structure;
    private int asked = -1;
    private RowList list;

    public LootDungeonScreen(Screen parent, ResourceLocation structure) {
        super(parent, Component.literal(LootText.pretty(structure)));
        this.structure = structure;
    }

    @Override
    protected List<Action> actions() {
        return List.of(
                Action.of(LootText.t("dungeon.new_rule"), () -> minecraft.setScreen(
                        new RuleScreen(this, RuleDraft.empty().inStructure(structure)))).start(),
                Action.of(CommonComponents.GUI_BACK, this::onClose));
    }

    @Override
    protected void build() {
        int top = firstRow();
        list = rowList(LEFT, top, innerWidth(), contentBottom() - top);
    }

    @Override
    protected Component summary() {
        return LootRows.lines(LootText.t("dungeon.hint"), Component.literal(structure.toString()));
    }

    @Override
    protected int infoLines() {
        return infoLinesFor(summary(), INFO_LINES, infoRoom(INFO_LINES));
    }

    @Override
    public void refresh() {
        if (asked != ClientLoot.revision()) {
            asked = ClientLoot.revision();
            ClientLoot.askStructure(structure);
        }
        List<EditorRow> rows = new ArrayList<>();
        List<ClientLoot.ClientRule> rules = ClientLoot.rules().stream()
                .filter(rule -> rule.rule().structures().contains(structure.toString())).toList();
        if (!rules.isEmpty()) {
            rows.add(EditorRow.heading(LootText.t("dungeon.rules")));
            rules.forEach(rule -> rows.add(LootRows.ruleRow(this, rule.named())));
        }
        List<FoundTable> tables = ClientLoot.structure(structure);
        if (tables == null) {
            rows.add(EditorRow.note(LootText.t("dungeon.searching"), Component.empty()));
        } else if (tables.isEmpty()) {
            rows.add(EditorRow.note(LootText.t("dungeon.none"), LootText.t("dungeon.none.hint")));
        } else {
            rows.addAll(LootRows.tableGroups(this, tables, structure));
        }
        list.show(rows);
    }
}
