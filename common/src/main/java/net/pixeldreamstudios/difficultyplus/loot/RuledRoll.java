package net.pixeldreamstudios.difficultyplus.loot;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class RuledRoll implements Consumer<ItemStack> {

    private static final int MAX_REDRAWS = 3;

    private final LootTable source;
    private final RuleTrail trail;
    private final TableRules table;
    private final List<LootPool> pools;
    private final LootContext context;
    private final Consumer<ItemStack> output;
    private final List<ItemStack> held = new ArrayList<>();
    private final List<ItemStack> spares = new ArrayList<>();
    private final Set<FailedRule> replacedWhole = Collections.newSetFromMap(new IdentityHashMap<>());
    private List<ScaledOdds> odds = List.of();
    private List<FailedRule> failed = List.of();
    private boolean prepared;
    private boolean placed;
    private int redraws;

    private RuledRoll(LootTable source, RuleTrail trail, TableRules table, List<LootPool> pools, LootContext context,
                      Consumer<ItemStack> output) {
        this.source = source;
        this.trail = trail;
        this.table = table;
        this.pools = pools;
        this.context = context;
        this.output = output;
    }

    public static RuledRoll begin(LootTable table, List<LootPool> pools, LootContext context,
                                  Consumer<ItemStack> output) {
        if (LootRules.idle()) {
            return null;
        }
        RuleTrail trail = ((RuleTrailAccess) context).difficultyplus$ruleTrail();
        TableRules rules = LootRules.forTable(table, context.getLevel().getServer(), trail);
        trail.enter(rules.rules());
        return new RuledRoll(table, trail, rules, pools, context, output);
    }

    @Override
    public void accept(ItemStack stack) {
        if (table.rules().isEmpty()) {
            output.accept(stack);
        } else {
            held.add(stack);
        }
    }

    public void finish() {
        try {
            boolean wanted = !table.boosted().isEmpty() || table.rules().stream().anyMatch(this::concerned);
            if (wanted && prepare()) {
                if (!odds.isEmpty()) {
                    scaleOdds();
                }
                held.forEach(stack -> ruleOne(stack, output));
                replaceWhole(output);
            } else {
                held.forEach(output);
            }
        } finally {
            trail.leave();
            if (trail.outermost()) {
                trail.remember(this);
            }
        }
    }

    public <T> T around(Supplier<T> modifiers) {
        trail.enter(table.rules());
        try {
            return modifiers.get();
        } finally {
            trail.leave();
        }
    }

    public boolean rolled(LootTable table) {
        return source == table;
    }

    public void later(List<ItemStack> added, Consumer<ItemStack> sink) {
        if (table.rules().isEmpty() || !prepare()) {
            added.forEach(sink);
            return;
        }
        RandomSource random = context.getRandom();
        for (ItemStack stack : added) {
            int copies = copies(ScaledOdds.of(stack.getItem(), odds), random);
            for (int copy = 0; copy < copies; copy++) {
                ruleOne(copy == 0 ? stack : stack.copy(), sink);
            }
        }
        replaceWhole(sink);
    }

    private static int copies(float multiplier, RandomSource random) {
        int whole = (int) multiplier;
        return whole + (random.nextFloat() < multiplier - whole ? 1 : 0);
    }

    private boolean concerned(ActiveRule rule) {
        return held.stream().anyMatch(stack -> rule.matchesItem(stack.getItem()));
    }

    private boolean prepare() {
        if (!prepared) {
            prepared = true;
            LootScene.of(context).ifPresent(scene -> {
                List<ActiveRule> here = table.rules().stream().filter(rule -> rule.matchesPlace(scene)).toList();
                odds = scene.level().isEmpty() ? List.of() : here.stream()
                        .map(rule -> new ScaledOdds(rule, rule.rule().oddsAt(scene.level().getAsInt())))
                        .filter(scaled -> scaled.multiplier() != OddsPoint.UNCHANGED)
                        .toList();
                failed = failedAt(here, scene.level());
                placed = true;
            });
        }
        return placed;
    }

    private void scaleOdds() {
        RandomSource random = context.getRandom();
        float highest = OddsPoint.UNCHANGED;
        for (Item item : table.boosted()) {
            highest = Math.max(highest, ScaledOdds.of(item, odds));
        }
        held.removeIf(stack -> random.nextFloat() >= ScaledOdds.of(stack.getItem(), odds));
        for (float covered = OddsPoint.UNCHANGED; covered < highest; covered++) {
            for (ItemStack stack : rollPools()) {
                if (random.nextFloat() < ScaledOdds.of(stack.getItem(), odds) - covered) {
                    held.add(stack);
                }
            }
        }
    }

    private List<ItemStack> rollPools() {
        List<ItemStack> rolled = new ArrayList<>();
        for (LootPool pool : pools) {
            pool.addRandomItems(rolled::add, context);
        }
        rolled.removeIf(ItemStack::isEmpty);
        return rolled;
    }

    private static List<FailedRule> failedAt(List<ActiveRule> here, OptionalInt level) {
        List<FailedRule> failed = new ArrayList<>();
        for (ActiveRule rule : here) {
            RuleOutcome outcome = rule.rule().outcomeIn(level);
            if (outcome != null) {
                failed.add(new FailedRule(rule, outcome));
            }
        }
        return failed;
    }

    private void ruleOne(ItemStack stack, Consumer<ItemStack> sink) {
        FailedRule rule = firstFor(stack, failed);
        if (rule == null || !rule.acts(context.getRandom())) {
            sink.accept(stack);
        } else if (!rule.wholeTable()) {
            apply(rule.outcome(), stack, sink);
        }
    }

    private void replaceWhole(Consumer<ItemStack> sink) {
        for (FailedRule rule : failed) {
            if (rule.actsOnWholeTable() && rule.outcome().action() == RuleAction.REPLACE && replacedWhole.add(rule)) {
                replace(rule.outcome(), ItemStack.EMPTY, sink);
            }
        }
    }

    private static FailedRule firstFor(ItemStack stack, List<FailedRule> failed) {
        for (FailedRule rule : failed) {
            if (rule.rule().matchesItem(stack.getItem())) {
                return rule;
            }
        }
        return null;
    }

    private void apply(RuleOutcome outcome, ItemStack stack, Consumer<ItemStack> sink) {
        switch (outcome.action()) {
            case REPLACE -> replace(outcome, stack, sink);
            case REROLL -> redraw(sink);
            case KEEP -> sink.accept(stack);
            case REMOVE -> {
            }
        }
    }

    private void redraw(Consumer<ItemStack> sink) {
        while (spares.isEmpty() && redraws < MAX_REDRAWS) {
            redraws++;
            List<ItemStack> rolled = rollPools();
            rolled.removeIf(stack -> !allowed(stack, failed));
            spares.addAll(rolled);
        }
        if (!spares.isEmpty()) {
            sink.accept(spares.remove(context.getRandom().nextInt(spares.size())));
        }
    }

    private static boolean allowed(ItemStack stack, List<FailedRule> failed) {
        FailedRule rule = firstFor(stack, failed);
        return rule == null || rule.outcome().action() == RuleAction.KEEP;
    }

    private void replace(RuleOutcome outcome, ItemStack original, Consumer<ItemStack> sink) {
        if (outcome.with().isEmpty()) {
            return;
        }
        if (outcome.all()) {
            outcome.with().forEach(replacement -> give(replacement, original, sink));
        } else {
            give(pick(outcome.with()), original, sink);
        }
    }

    private Replacement pick(List<Replacement> choices) {
        int total = choices.stream().mapToInt(Replacement::weight).sum();
        int target = context.getRandom().nextInt(total);
        for (Replacement choice : choices) {
            target -= choice.weight();
            if (target < 0) {
                return choice;
            }
        }
        return choices.getLast();
    }

    private void give(Replacement replacement, ItemStack original, Consumer<ItemStack> sink) {
        switch (replacement.type()) {
            case ITEM -> BuiltInRegistries.ITEM.getHolder(replacement.id())
                    .ifPresent(item -> giveItem(item, replacement, original, sink));
            case TAG -> BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, replacement.id()))
                    .flatMap(items -> items.getRandomElement(context.getRandom()))
                    .ifPresent(item -> giveItem(item, replacement, original, sink));
            case LOOT_TABLE -> giveTable(replacement, sink);
        }
    }

    private void giveItem(Holder<Item> item, Replacement replacement, ItemStack original, Consumer<ItemStack> sink) {
        ItemStack stack = new ItemStack(item);
        if (replacement.counted()) {
            stack.setCount(replacement.rollCount(context.getRandom()));
        } else if (!original.isEmpty()) {
            stack.setCount(Math.min(original.getCount(), stack.getMaxStackSize()));
        }
        sink.accept(stack);
    }

    private void giveTable(Replacement replacement, Consumer<ItemStack> sink) {
        LootTable table = context.getLevel().getServer().reloadableRegistries()
                .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, replacement.id()));
        List<ItemStack> rolled = new ArrayList<>();
        trail.separately(() -> table.getRandomItemsRaw(context, rolled::add));
        rolled.removeIf(ItemStack::isEmpty);
        int wanted = replacement.counted() ? replacement.rollCount(context.getRandom()) : rolled.size();
        for (int given = 0; given < wanted && !rolled.isEmpty(); given++) {
            sink.accept(rolled.remove(context.getRandom().nextInt(rolled.size())));
        }
    }
}
