package net.pixeldreamstudios.difficultyplus.loot;

import net.minecraft.util.RandomSource;

public final class FailedRule {

    private final ActiveRule rule;
    private final RuleOutcome outcome;
    private Boolean settled;

    public FailedRule(ActiveRule rule, RuleOutcome outcome) {
        this.rule = rule;
        this.outcome = outcome;
    }

    public ActiveRule rule() {
        return rule;
    }

    public RuleOutcome outcome() {
        return outcome;
    }

    public boolean wholeTable() {
        return rule.rule().wholeTable();
    }

    public boolean acts(RandomSource random) {
        if (outcome.action() == RuleAction.KEEP) {
            return false;
        }
        if (!wholeTable()) {
            return random.nextFloat() < outcome.chance();
        }
        if (settled == null) {
            settled = random.nextFloat() < outcome.chance();
        }
        return settled;
    }

    public boolean actsOnWholeTable() {
        return wholeTable() && Boolean.TRUE.equals(settled);
    }
}
