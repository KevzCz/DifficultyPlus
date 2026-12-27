package net.pixeldreamstudios.difficultyplus.loot;

import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class RuleTrail {

    private final Deque<List<ActiveRule>> tables = new ArrayDeque<>();
    private RuledRoll remembered;

    public boolean outermost() {
        return tables.isEmpty();
    }

    public boolean handles(ActiveRule rule) {
        for (List<ActiveRule> rules : tables) {
            if (rules.contains(rule)) {
                return true;
            }
        }
        return false;
    }

    public void enter(List<ActiveRule> rules) {
        tables.push(rules);
    }

    public void leave() {
        tables.pop();
    }

    public void remember(RuledRoll roll) {
        remembered = roll;
    }

    public RuledRoll recall(LootTable table) {
        RuledRoll roll = remembered;
        remembered = null;
        return roll != null && roll.rolled(table) ? roll : null;
    }

    public void separately(Runnable roll) {
        Deque<List<ActiveRule>> outer = new ArrayDeque<>(tables);
        tables.clear();
        try {
            roll.run();
        } finally {
            tables.clear();
            tables.addAll(outer);
        }
    }
}
