package net.pixeldreamstudios.difficultyplus.loot.editor;

import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import java.util.Map;

public enum TableKind {
    CHEST,
    VAULT,
    MOB,
    BLOCK,
    ARCHAEOLOGY,
    FISHING,
    OTHER;

    private static final Map<LootContextParamSet, TableKind> BY_CONTEXT = Map.of(
            LootContextParamSets.CHEST, CHEST,
            LootContextParamSets.VAULT, VAULT,
            LootContextParamSets.ENTITY, MOB,
            LootContextParamSets.BLOCK, BLOCK,
            LootContextParamSets.ARCHAEOLOGY, ARCHAEOLOGY,
            LootContextParamSets.FISHING, FISHING);

    public static TableKind of(LootTable table) {
        return BY_CONTEXT.getOrDefault(table.getParamSet(), OTHER);
    }
}
