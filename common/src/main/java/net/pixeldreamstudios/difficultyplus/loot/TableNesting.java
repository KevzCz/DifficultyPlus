package net.pixeldreamstudios.difficultyplus.loot;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class TableNesting {

    private static Map<ResourceLocation, Set<ResourceLocation>> outer;

    private TableNesting() {}

    public static void forget() {
        outer = null;
    }

    public static Set<ResourceLocation> containing(MinecraftServer server, ResourceLocation table) {
        if (outer == null) {
            outer = index(server);
        }
        return outer.getOrDefault(table, Set.of());
    }

    public static List<ResourceLocation> containing(MinecraftServer server, LootRule rule) {
        ActiveRule active = new ActiveRule(rule);
        if (active.anyTable()) {
            return List.of();
        }
        Set<ResourceLocation> found = new TreeSet<>();
        for (ResourceLocation table : server.reloadableRegistries().getKeys(Registries.LOOT_TABLE)) {
            if (active.matchesTable(table)) {
                found.addAll(containing(server, table));
            }
        }
        found.removeIf(active::matchesTable);
        return List.copyOf(found);
    }

    private static Map<ResourceLocation, Set<ResourceLocation>> index(MinecraftServer server) {
        Registry<LootTable> tables = server.reloadableRegistries().get().registryOrThrow(Registries.LOOT_TABLE);
        Map<ResourceLocation, Set<ResourceLocation>> index = new HashMap<>();
        for (Map.Entry<ResourceKey<LootTable>, LootTable> entry : tables.entrySet()) {
            TableWalk walk = TableWalk.of(entry.getValue(), TableWalk.tables(server.reloadableRegistries().lookup()));
            for (ResourceKey<LootTable> nested : walk.nested()) {
                index.computeIfAbsent(nested.location(), key -> new TreeSet<>()).add(entry.getKey().location());
            }
        }
        return index;
    }
}
