package net.pixeldreamstudios.difficultyplus.client.loot;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorRow;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorStyle;
import net.pixeldreamstudios.difficultyplus.loot.LootRule;
import net.pixeldreamstudios.difficultyplus.loot.NamedRule;
import net.pixeldreamstudios.difficultyplus.loot.editor.FoundIn;
import net.pixeldreamstudios.difficultyplus.loot.editor.FoundTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

final class LootRows {

    private static final String LINE = "\n";
    private static final String JOIN = ", ";

    private enum Group {
        CONTAINERS,
        MOBS,
        OTHER
    }

    private LootRows() {}

    static Component lines(Component... parts) {
        MutableComponent text = Component.empty();
        for (Component part : parts) {
            if (part.getString().isEmpty()) {
                continue;
            }
            if (!text.getString().isEmpty()) {
                text.append(LINE);
            }
            text.append(part);
        }
        return text;
    }

    static Component ruleCount(long count) {
        return count == 0 ? Component.empty() : LootText.t(count == 1 ? "one_rule" : "rule_count", count);
    }

    static long tableRules(ResourceLocation table) {
        return ClientLoot.rules().stream().filter(rule -> !rule.rule().lootTables().isEmpty() && rule.reaches(table)).count();
    }

    static long dungeonRules(ResourceLocation structure) {
        return ClientLoot.rules().stream().filter(rule -> rule.rule().structures().contains(structure.toString())).count();
    }

    static Component foundIn(FoundTable found) {
        return Component.literal(found.where().stream()
                .map(where -> LootText.t("found." + where.name().toLowerCase(Locale.ROOT)).getString())
                .collect(Collectors.joining(JOIN)));
    }

    private static Group group(FoundTable found) {
        if (found.where().contains(FoundIn.PLACED) || found.where().contains(FoundIn.ROOM)) {
            return Group.CONTAINERS;
        }
        return found.where().contains(FoundIn.MOB) ? Group.MOBS : Group.OTHER;
    }

    static List<EditorRow> tableGroups(Screen parent, List<FoundTable> tables, ResourceLocation structure) {
        List<EditorRow> rows = new ArrayList<>();
        for (Group group : Group.values()) {
            List<FoundTable> inGroup = tables.stream().filter(found -> group(found) == group).toList();
            if (inGroup.isEmpty()) {
                continue;
            }
            rows.add(EditorRow.heading(LootText.t("group." + group.name().toLowerCase(Locale.ROOT))));
            inGroup.forEach(found -> rows.add(tableRow(parent, LootText.foundIcon(found), found.table(),
                    LootText.t("found.where", foundIn(found)), structure)));
        }
        return rows;
    }

    static EditorRow tableRow(Screen parent, ItemStack icon, ResourceLocation table, Component where, ResourceLocation structure) {
        return EditorRow.of(icon, Component.literal(LootText.pretty(table)),
                        () -> Minecraft.getInstance().setScreen(new LootTableScreen(parent, table, structure)))
                .withSide(ruleCount(tableRules(table)))
                .withHelp(lines(Component.literal(table.toString()), where))
                .withChevron();
    }

    static EditorRow dungeonRow(Screen parent, ResourceLocation structure) {
        return EditorRow.of(new ItemStack(Items.FILLED_MAP), Component.literal(LootText.pretty(structure)),
                        () -> Minecraft.getInstance().setScreen(new LootDungeonScreen(parent, structure)))
                .withSide(ruleCount(dungeonRules(structure)))
                .withHelp(Component.literal(structure.toString()))
                .withChevron();
    }

    static EditorRow ruleRow(Screen parent, NamedRule named) {
        LootRule rule = named.rule();
        ItemStack icon = rule.items().isEmpty() ? new ItemStack(Items.CHEST) : LootText.itemIcon(rule.items().getFirst());
        return EditorRow.of(icon, LootText.items(rule),
                        () -> Minecraft.getInstance().setScreen(new RuleScreen(parent, RuleDraft.of(named))))
                .withSide(LootText.brief(rule), rule.enabled() ? EditorStyle.VALUE : EditorStyle.FAINT)
                .withSwitch(rule.enabled(), () -> ClientLoot.save(new NamedRule(named.id(), rule.withEnabled(!rule.enabled()),
                        named.source())))
                .withHelp(lines(LootText.sentence(rule),
                        LootText.t("source." + named.source().getSerializedName(), named.id().toString())))
                .withChevron();
    }
}
