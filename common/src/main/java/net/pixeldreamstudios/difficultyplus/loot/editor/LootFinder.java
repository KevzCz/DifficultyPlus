package net.pixeldreamstudios.difficultyplus.loot.editor;

import com.google.gson.JsonElement;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BiConsumer;

public final class LootFinder {

    public static final BiConsumer<String, String> NOTHING_ELSE = (key, text) -> {
    };

    private static final String LOOT = "loot";
    private static final Set<String> ENTITY_KEYS = Set.of("id", "type", "entity");

    private final Set<ResourceLocation> known;
    private final Map<ResourceLocation, Set<FoundIn>> found = new TreeMap<>();

    public LootFinder(MinecraftServer server) {
        this.known = server.reloadableRegistries().get().registryOrThrow(Registries.LOOT_TABLE).keySet();
    }

    public List<FoundTable> found() {
        List<FoundTable> tables = new ArrayList<>();
        found.forEach((table, where) -> tables.add(new FoundTable(table, List.copyOf(where))));
        return tables;
    }

    public void include(List<FoundTable> tables) {
        tables.forEach(table -> table.where().forEach(where -> add(table.table(), where)));
    }

    public void add(ResourceLocation table, FoundIn where) {
        if (table != null && known.contains(table)) {
            found.computeIfAbsent(table, key -> EnumSet.noneOf(FoundIn.class)).add(where);
        }
    }

    public void mob(EntityType<?> type) {
        if (type.getCategory() != MobCategory.MISC) {
            add(type.getDefaultLootTable().location(), FoundIn.MOB);
        }
    }

    public void json(JsonElement json, BiConsumer<String, String> texts) {
        json("", json, false, texts);
    }

    private void json(String key, JsonElement json, boolean loot, BiConsumer<String, String> texts) {
        if (json.isJsonObject()) {
            json.getAsJsonObject().asMap().forEach((name, value) -> json(name, value, loot || isLoot(name), texts));
        } else if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(value -> json(key, value, loot, texts));
        } else if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            text(key, json.getAsString(), loot, FoundIn.ROOM, texts);
        }
    }

    public void nbt(Tag tag, FoundIn where, BiConsumer<String, String> texts) {
        nbt("", tag, false, where, texts);
    }

    private void nbt(String key, Tag tag, boolean loot, FoundIn where, BiConsumer<String, String> texts) {
        switch (tag) {
            case CompoundTag compound -> compound.getAllKeys().forEach(name ->
                    nbt(name, compound.get(name), loot || isLoot(name), where, texts));
            case CollectionTag<?> list -> list.forEach(value -> nbt(key, value, loot, where, texts));
            case StringTag text -> text(key, text.getAsString(), loot, where, texts);
            case null, default -> {
            }
        }
    }

    private void text(String key, String value, boolean loot, FoundIn where, BiConsumer<String, String> texts) {
        ResourceLocation id = ResourceLocation.tryParse(value);
        if (id == null) {
            return;
        }
        if (loot) {
            add(id, where);
        } else if (ENTITY_KEYS.contains(key)) {
            BuiltInRegistries.ENTITY_TYPE.getOptional(id).ifPresent(this::mob);
        }
        texts.accept(key, value);
    }

    private static boolean isLoot(String key) {
        return key.toLowerCase(Locale.ROOT).contains(LOOT);
    }
}
