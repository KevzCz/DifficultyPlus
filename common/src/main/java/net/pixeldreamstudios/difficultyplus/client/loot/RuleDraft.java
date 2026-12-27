package net.pixeldreamstudios.difficultyplus.client.loot;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.pixeldreamstudios.difficultyplus.loot.LootRule;
import net.pixeldreamstudios.difficultyplus.loot.NamedRule;
import net.pixeldreamstudios.difficultyplus.loot.OddsPoint;
import net.pixeldreamstudios.difficultyplus.loot.Patterns;
import net.pixeldreamstudios.difficultyplus.loot.Replacement;
import net.pixeldreamstudios.difficultyplus.loot.ReplacementType;
import net.pixeldreamstudios.difficultyplus.loot.RuleAction;
import net.pixeldreamstudios.difficultyplus.loot.RuleOutcome;
import net.pixeldreamstudios.difficultyplus.loot.RuleSource;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class RuleDraft {

    public static final String NAMESPACE = "custom";
    private static final String FALLBACK_NAME = "rule";
    private static final String NOT_ALLOWED = "[^a-z0-9_./-]+";
    private static final String JOINER = "_";
    private static final LootRule EMPTY = new LootRule(true, 0, List.of(), List.of(), List.of(), List.of(),
            LootRule.NO_LIMIT, LootRule.NO_LIMIT, RuleOutcome.REMOVE, RuleOutcome.REMOVE, Optional.empty(), List.of());

    public enum When {
        EVERY,
        BELOW,
        ABOVE,
        OUTSIDE,
        CHANCE;

        public boolean usesBelow() {
            return this == BELOW || this == OUTSIDE;
        }

        public boolean usesAbove() {
            return this == ABOVE || this == OUTSIDE;
        }
    }

    public final NamedRule original;
    public String name;
    public boolean enabled;
    public int priority;
    public int minLevel;
    public int maxLevel;
    public final List<String> items;
    public final List<String> lootTables;
    public final List<String> structures;
    public final List<String> dimensions;
    public final OutcomeDraft below;
    public final OutcomeDraft above;
    public final OutcomeDraft always;
    public final List<OddsPoint> odds;
    private When when;
    private final LootRule baseline;

    private RuleDraft(NamedRule original, LootRule rule) {
        this.original = original;
        name = original == null ? "" : original.id().getPath();
        enabled = rule.enabled();
        priority = rule.priority();
        minLevel = rule.minLevel();
        maxLevel = rule.maxLevel();
        items = new ArrayList<>(rule.items());
        lootTables = new ArrayList<>(rule.lootTables());
        structures = new ArrayList<>(rule.structures());
        dimensions = new ArrayList<>(rule.dimensions());
        below = new OutcomeDraft(rule.below());
        above = new OutcomeDraft(rule.above());
        always = new OutcomeDraft(rule.always().orElse(RuleOutcome.REMOVE));
        odds = new ArrayList<>(rule.odds());
        when = original == null ? When.EVERY : whenOf(rule);
        baseline = build();
    }

    private static When whenOf(LootRule rule) {
        if (rule.everyLevel()) {
            return When.EVERY;
        }
        if (rule.hasMinimum() && rule.hasMaximum()) {
            return When.OUTSIDE;
        }
        if (rule.hasMinimum()) {
            return When.BELOW;
        }
        return rule.hasMaximum() ? When.ABOVE : When.CHANCE;
    }

    public static RuleDraft empty() {
        return new RuleDraft(null, EMPTY);
    }

    public static RuleDraft of(NamedRule rule) {
        return new RuleDraft(rule, rule.rule());
    }

    public RuleDraft inTable(ResourceLocation table) {
        lootTables.add(table.toString());
        return this;
    }

    public RuleDraft inStructure(ResourceLocation structure) {
        structures.add(structure.toString());
        return this;
    }

    public RuleDraft withItems(Collection<ResourceLocation> chosen) {
        chosen.forEach(item -> items.add(item.toString()));
        return this;
    }

    public RuleDraft removing() {
        always.action = RuleAction.REMOVE;
        return this;
    }

    public RuleDraft replacing(Collection<String> picked) {
        always.action = RuleAction.REPLACE;
        picked.forEach(value -> always.with.add(replacement(value.startsWith(Patterns.TAG)
                ? ReplacementType.TAG : ReplacementType.ITEM, value)));
        return this;
    }

    public static Replacement replacement(ReplacementType type, String value) {
        int count = type == ReplacementType.LOOT_TABLE ? 1 : Replacement.SAME_COUNT;
        String id = value.startsWith(Patterns.TAG) ? value.substring(Patterns.TAG.length()) : value;
        return new Replacement(type, ResourceLocation.parse(id), Replacement.DEFAULT_WEIGHT, count, count);
    }

    public When when() {
        return when;
    }

    public void when(When chosen) {
        OutcomeDraft from = main();
        int lowest = minLevel;
        int highest = maxLevel;
        when = chosen;
        OutcomeDraft to = main();
        if (from != null && to != null && from != to) {
            to.copy(from);
        }
        if (chosen.usesBelow() && minLevel <= 0) {
            minLevel = highest;
        }
        if (chosen.usesAbove() && maxLevel <= 0) {
            maxLevel = lowest;
        }
    }

    public OutcomeDraft main() {
        return switch (when) {
            case EVERY -> always;
            case BELOW, OUTSIDE -> below;
            case ABOVE -> above;
            case CHANCE -> null;
        };
    }

    public boolean nameLocked() {
        return original != null && original.source() != RuleSource.EDITOR;
    }

    public LootRule build() {
        boolean every = when == When.EVERY;
        List<OddsPoint> sorted = every ? List.of()
                : odds.stream().sorted(Comparator.comparingInt(OddsPoint::level)).toList();
        int lowest = when.usesBelow() ? minLevel : LootRule.NO_LIMIT;
        int highest = when.usesAbove() ? maxLevel : LootRule.NO_LIMIT;
        return new LootRule(enabled, priority, List.copyOf(items), List.copyOf(lootTables), List.copyOf(structures),
                List.copyOf(dimensions), lowest, highest,
                lowest > LootRule.NO_LIMIT ? below.build() : RuleOutcome.REMOVE,
                highest > LootRule.NO_LIMIT ? above.build() : RuleOutcome.REMOVE,
                every ? Optional.of(always.build()) : Optional.empty(), sorted);
    }

    public boolean changed() {
        boolean named = original == null ? !name.isBlank() : !name.equals(original.id().getPath());
        return named || !build().equals(baseline);
    }

    public Component problem() {
        boolean readable = Stream.of(items, lootTables, structures, dimensions).flatMap(List::stream).allMatch(Patterns::valid);
        if (!readable) {
            return LootText.t("notice.unreadable");
        }
        if (Stream.of(items, lootTables, structures, dimensions).allMatch(List::isEmpty)) {
            return LootText.t("problem.nothing_picked");
        }
        if (when.usesBelow() && minLevel <= LootRule.NO_LIMIT) {
            return LootText.t("problem.below_level");
        }
        if (when.usesAbove() && maxLevel <= LootRule.NO_LIMIT) {
            return LootText.t("problem.above_level");
        }
        if (when == When.OUTSIDE && minLevel > maxLevel) {
            return LootText.t("notice.crossed_levels");
        }
        if (when == When.CHANCE && odds.isEmpty()) {
            return LootText.t("problem.no_points");
        }
        boolean empty = Stream.of(when == When.EVERY ? always : null, when.usesBelow() ? below : null,
                        when.usesAbove() ? above : null)
                .anyMatch(outcome -> outcome != null && outcome.swaps() && outcome.with.isEmpty());
        return empty ? LootText.t("problem.no_replacement") : null;
    }

    public NamedRule named() {
        if (nameLocked()) {
            return new NamedRule(original.id(), build(), original.source());
        }
        return new NamedRule(freeId(), build(), RuleSource.EDITOR);
    }

    public boolean renamed(NamedRule saved) {
        return original != null && !saved.id().equals(original.id());
    }

    private ResourceLocation freeId() {
        String wanted = clean(name.isBlank() ? suggestedName() : name);
        if (original != null && original.id().getPath().equals(wanted)) {
            return original.id();
        }
        Set<ResourceLocation> taken = ClientLoot.rules().stream().map(rule -> rule.named().id()).collect(Collectors.toSet());
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(NAMESPACE, wanted);
        for (int number = 2; taken.contains(id); number++) {
            id = ResourceLocation.fromNamespaceAndPath(NAMESPACE, wanted + JOINER + number);
        }
        return id;
    }

    public String suggestedName() {
        String subject = first(items, first(lootTables, first(structures, first(dimensions, FALLBACK_NAME))));
        int level = when.usesBelow() ? minLevel : when.usesAbove() ? maxLevel : 0;
        return clean(level > 0 ? subject + JOINER + level : subject);
    }

    private static String first(List<String> patterns, String otherwise) {
        if (patterns.isEmpty()) {
            return otherwise;
        }
        String pattern = patterns.getFirst();
        return pattern.substring(Math.max(pattern.lastIndexOf('/'), pattern.lastIndexOf(':')) + 1);
    }

    private static String clean(String text) {
        String cleaned = text.trim().toLowerCase(Locale.ROOT).replaceAll(NOT_ALLOWED, JOINER);
        return cleaned.isEmpty() ? FALLBACK_NAME : cleaned;
    }
}
