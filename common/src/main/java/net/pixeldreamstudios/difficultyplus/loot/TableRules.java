package net.pixeldreamstudios.difficultyplus.loot;

import net.minecraft.world.item.Item;

import java.util.List;
import java.util.Set;

public record TableRules(List<ActiveRule> rules, Set<Item> boosted) {

    public static final TableRules NONE = new TableRules(List.of(), Set.of());

    public TableRules nestedIn(RuleTrail trail) {
        if (trail.outermost()) {
            return this;
        }
        List<ActiveRule> own = rules.stream().filter(rule -> !rule.anyTable() && !trail.handles(rule)).toList();
        return own.isEmpty() ? NONE : new TableRules(own, boosted);
    }
}
