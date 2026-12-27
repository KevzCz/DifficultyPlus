package net.pixeldreamstudios.difficultyplus.loot;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootTable;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class LootRules {

    private static final Comparator<NamedRule> ORDER = Comparator
            .comparingInt((NamedRule named) -> named.rule().priority()).reversed()
            .thenComparing(NamedRule::id);

    private static Map<ResourceLocation, LootRule> datapack = Map.of();
    private static Map<ResourceLocation, LootRule> edited = Map.of();
    private static List<NamedRule> all = List.of();
    private static List<ActiveRule> active = List.of();
    private static final Map<LootTable, TableRules> BY_TABLE = new IdentityHashMap<>();

    private LootRules() {}

    public static boolean idle() {
        return active.isEmpty();
    }

    public static List<NamedRule> all() {
        return all;
    }

    public static void reload(ResourceManager manager) {
        datapack = LootRuleFiles.readDatapacks(manager);
        edited = LootRuleFiles.readEdited();
        rebuild();
        DifficultyPlus.LOGGER.info("Loaded {} loot rule(s), {} active.", all.size(), active.size());
    }

    public static boolean save(ResourceLocation id, LootRule rule) {
        if (!LootRuleFiles.write(id, rule)) {
            return false;
        }
        Map<ResourceLocation, LootRule> changed = new TreeMap<>(edited);
        changed.put(id, rule);
        edited = changed;
        rebuild();
        return true;
    }

    public static boolean remove(ResourceLocation id) {
        if (!edited.containsKey(id) || !LootRuleFiles.delete(id)) {
            return false;
        }
        Map<ResourceLocation, LootRule> changed = new TreeMap<>(edited);
        changed.remove(id);
        edited = changed;
        rebuild();
        return true;
    }

    public static void forgetTables() {
        BY_TABLE.clear();
    }

    private static void rebuild() {
        List<NamedRule> merged = new ArrayList<>();
        datapack.forEach((id, rule) -> {
            if (!edited.containsKey(id)) {
                merged.add(new NamedRule(id, rule, RuleSource.DATAPACK));
            }
        });
        edited.forEach((id, rule) -> merged.add(new NamedRule(id, rule,
                datapack.containsKey(id) ? RuleSource.OVERRIDE : RuleSource.EDITOR)));
        merged.sort(ORDER);
        all = List.copyOf(merged);
        active = merged.stream().map(NamedRule::rule).filter(LootRule::enabled).map(ActiveRule::new).toList();
        forgetTables();
    }

    static TableRules forTable(LootTable table, MinecraftServer server, RuleTrail trail) {
        if (!server.isSameThread()) {
            return TableRules.NONE;
        }
        return BY_TABLE.computeIfAbsent(table, key -> matching(key, server)).nestedIn(trail);
    }

    private static TableRules matching(LootTable table, MinecraftServer server) {
        ResourceLocation id = server.reloadableRegistries().get().registryOrThrow(Registries.LOOT_TABLE).getKey(table);
        List<ActiveRule> rules = active.stream().filter(rule -> rule.anyTable() || rule.matchesTable(id)).toList();
        List<ActiveRule> boosts = rules.stream().filter(ActiveRule::boosts).toList();
        if (boosts.isEmpty()) {
            return rules.isEmpty() ? TableRules.NONE : new TableRules(rules, Set.of());
        }
        Set<Item> boosted = TableWalk.of(table, TableWalk.tables(server.reloadableRegistries().lookup())).items()
                .stream()
                .filter(item -> boosts.stream().anyMatch(rule -> rule.matchesItem(item)))
                .collect(Collectors.toUnmodifiableSet());
        return new TableRules(rules, boosted);
    }
}
