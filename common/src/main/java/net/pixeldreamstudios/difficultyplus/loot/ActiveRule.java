package net.pixeldreamstudios.difficultyplus.loot;

import it.unimi.dsi.fastutil.objects.Reference2BooleanMap;
import it.unimi.dsi.fastutil.objects.Reference2BooleanOpenHashMap;
import net.dungeon_difficulty.logic.PatternMatching;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.structure.Structure;

public final class ActiveRule {

    private final LootRule rule;
    private final Reference2BooleanMap<Item> items = new Reference2BooleanOpenHashMap<>();

    public ActiveRule(LootRule rule) {
        this.rule = rule;
    }

    public LootRule rule() {
        return rule;
    }

    public boolean anyTable() {
        return rule.lootTables().isEmpty();
    }

    public boolean matchesTable(ResourceLocation table) {
        return !anyTable() && table != null
                && Patterns.matches(rule.lootTables(), pattern -> PatternMatching.universalMatch(table, pattern));
    }

    public boolean boosts() {
        return rule.odds().stream().anyMatch(point -> point.multiplier() > OddsPoint.UNCHANGED);
    }

    public boolean matchesItem(Item item) {
        if (rule.wholeTable()) {
            return true;
        }
        if (items.containsKey(item)) {
            return items.getBoolean(item);
        }
        Holder<Item> holder = BuiltInRegistries.ITEM.wrapAsHolder(item);
        boolean matched = Patterns.matches(rule.items(),
                pattern -> PatternMatching.universalMatch(holder, Registries.ITEM, pattern));
        items.put(item, matched);
        return matched;
    }

    public boolean matchesPlace(LootScene scene) {
        return Patterns.matches(rule.dimensions(),
                pattern -> PatternMatching.universalMatch(scene.dimension(), pattern))
                && matchesStructures(scene);
    }

    private boolean matchesStructures(LootScene scene) {
        return rule.structures().isEmpty() || Patterns.matches(rule.structures(), pattern -> {
            for (Holder<Structure> structure : scene.structures()) {
                if (PatternMatching.universalMatch(structure, Registries.STRUCTURE, pattern)) {
                    return true;
                }
            }
            return false;
        });
    }
}
