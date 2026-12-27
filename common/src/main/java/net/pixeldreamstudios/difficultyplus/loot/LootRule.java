package net.pixeldreamstudios.difficultyplus.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

public record LootRule(boolean enabled, int priority, List<String> items, List<String> lootTables,
                       List<String> structures, List<String> dimensions, int minLevel, int maxLevel,
                       RuleOutcome below, RuleOutcome above, Optional<RuleOutcome> always, List<OddsPoint> odds) {

    public static final int NO_LIMIT = 0;
    public static final int HIGHEST_LEVEL = 1_000_000;

    private static final Codec<List<String>> PATTERNS = CompactList.of(Codec.STRING);
    private static final Codec<Integer> LEVEL = Codec.intRange(NO_LIMIT, HIGHEST_LEVEL);

    public static final Codec<LootRule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(LootRule::enabled),
            Codec.INT.optionalFieldOf("priority", 0).forGetter(LootRule::priority),
            PATTERNS.optionalFieldOf("items", List.of()).forGetter(LootRule::items),
            PATTERNS.optionalFieldOf("loot_tables", List.of()).forGetter(LootRule::lootTables),
            PATTERNS.optionalFieldOf("structures", List.of()).forGetter(LootRule::structures),
            PATTERNS.optionalFieldOf("dimensions", List.of()).forGetter(LootRule::dimensions),
            LEVEL.optionalFieldOf("min_level", NO_LIMIT).forGetter(LootRule::minLevel),
            LEVEL.optionalFieldOf("max_level", NO_LIMIT).forGetter(LootRule::maxLevel),
            RuleOutcome.CODEC.optionalFieldOf("below", RuleOutcome.REMOVE).forGetter(LootRule::below),
            RuleOutcome.CODEC.optionalFieldOf("above", RuleOutcome.REMOVE).forGetter(LootRule::above),
            RuleOutcome.CODEC.optionalFieldOf("always").forGetter(LootRule::always),
            OddsPoint.CODEC.listOf().optionalFieldOf("odds", List.of()).forGetter(LootRule::odds)
    ).apply(instance, LootRule::new));

    public boolean hasMinimum() {
        return always.isEmpty() && minLevel > NO_LIMIT;
    }

    public boolean hasMaximum() {
        return always.isEmpty() && maxLevel > NO_LIMIT;
    }

    public boolean everyLevel() {
        return always.isPresent();
    }

    public boolean wholeTable() {
        return items.isEmpty();
    }

    public RuleOutcome outcomeAt(int level) {
        if (always.isPresent()) {
            return always.get();
        }
        if (hasMinimum() && level < minLevel) {
            return below;
        }
        return hasMaximum() && level > maxLevel ? above : null;
    }

    public RuleOutcome outcomeIn(OptionalInt level) {
        return level.isPresent() ? outcomeAt(level.getAsInt()) : always.orElse(null);
    }

    public LootRule withEnabled(boolean value) {
        return new LootRule(value, priority, items, lootTables, structures, dimensions,
                minLevel, maxLevel, below, above, always, odds);
    }

    public boolean limitsLevels() {
        return hasMinimum() || hasMaximum();
    }

    public boolean acts() {
        return everyLevel() || limitsLevels() || !odds.isEmpty();
    }

    public float oddsAt(int level) {
        return outcomeAt(level) == null ? OddsPoint.at(odds, level) : OddsPoint.UNCHANGED;
    }
}
