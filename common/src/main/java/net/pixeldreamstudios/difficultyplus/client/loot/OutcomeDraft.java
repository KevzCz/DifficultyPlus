package net.pixeldreamstudios.difficultyplus.client.loot;

import net.pixeldreamstudios.difficultyplus.loot.Replacement;
import net.pixeldreamstudios.difficultyplus.loot.RuleAction;
import net.pixeldreamstudios.difficultyplus.loot.RuleOutcome;

import java.util.ArrayList;
import java.util.List;

public final class OutcomeDraft {

    public RuleAction action;
    public float chance;
    public boolean all;
    public final List<Replacement> with;

    public OutcomeDraft(RuleOutcome outcome) {
        action = outcome.action();
        chance = outcome.chance();
        all = outcome.all();
        with = new ArrayList<>(outcome.with());
    }

    public void copy(OutcomeDraft other) {
        action = other.action;
        chance = other.chance;
        all = other.all;
        with.clear();
        with.addAll(other.with);
    }

    public boolean swaps() {
        return action == RuleAction.REPLACE;
    }

    public RuleOutcome build() {
        return new RuleOutcome(action, chance, all, swaps() ? List.copyOf(with) : List.of());
    }
}
