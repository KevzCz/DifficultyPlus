package net.pixeldreamstudios.difficultyplus.loot;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.CompositeEntryBase;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.entries.TagEntry;
import net.pixeldreamstudios.difficultyplus.mixin.loot.CompositeEntryAccessor;
import net.pixeldreamstudios.difficultyplus.mixin.loot.LootItemAccessor;
import net.pixeldreamstudios.difficultyplus.mixin.loot.LootPoolAccessor;
import net.pixeldreamstudios.difficultyplus.mixin.loot.LootTableAccessor;
import net.pixeldreamstudios.difficultyplus.mixin.loot.NestedLootTableAccessor;
import net.pixeldreamstudios.difficultyplus.mixin.loot.TagEntryAccessor;

import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public final class TableWalk {

    private final HolderGetter<LootTable> tables;
    private final Set<LootTable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Item> items = new HashSet<>();
    private final Set<ResourceKey<LootTable>> nested = new HashSet<>();

    private TableWalk(HolderGetter<LootTable> tables) {
        this.tables = tables;
    }

    public static TableWalk of(LootTable table, HolderGetter<LootTable> tables) {
        TableWalk walk = new TableWalk(tables);
        walk.table(table);
        return walk;
    }

    public Set<Item> items() {
        return items;
    }

    public Set<ResourceKey<LootTable>> nested() {
        return nested;
    }

    private void table(LootTable table) {
        if (visited.add(table)) {
            for (LootPool pool : ((LootTableAccessor) table).difficultyplus$pools()) {
                entries(((LootPoolAccessor) pool).difficultyplus$entries());
            }
        }
    }

    private void entries(List<LootPoolEntryContainer> entries) {
        for (LootPoolEntryContainer entry : entries) {
            switch (entry) {
                case LootItem item -> items.add(((LootItemAccessor) item).difficultyplus$item().value());
                case TagEntry tag -> BuiltInRegistries.ITEM.getTagOrEmpty(((TagEntryAccessor) tag).difficultyplus$tag())
                        .forEach(item -> items.add(item.value()));
                case CompositeEntryBase group -> entries(((CompositeEntryAccessor) group).difficultyplus$children());
                case NestedLootTable reference -> ((NestedLootTableAccessor) reference).difficultyplus$contents()
                        .ifLeft(this::reference)
                        .ifRight(this::table);
                default -> {
                }
            }
        }
    }

    private void reference(ResourceKey<LootTable> key) {
        if (nested.add(key)) {
            tables.get(key).ifPresent(holder -> table(holder.value()));
        }
    }

    public static HolderGetter<LootTable> tables(HolderGetter.Provider registries) {
        return registries.lookupOrThrow(Registries.LOOT_TABLE);
    }
}
