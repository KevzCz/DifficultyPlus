package net.pixeldreamstudios.difficultyplus.client.settings;

import net.dungeon_difficulty.config.Config;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.pixeldreamstudios.difficultyplus.api.DifficultyPlusAPI;
import net.pixeldreamstudios.difficultyplus.client.gui.PickerOption;
import net.pixeldreamstudios.difficultyplus.client.loot.LootText;
import net.pixeldreamstudios.difficultyplus.client.loot.PickerOptions;
import net.pixeldreamstudios.difficultyplus.compat.DamageTypeNames;
import net.pixeldreamstudios.difficultyplus.loot.Patterns;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Stream;

final class SettingsOptions {

    private static final String BIOME = "biome";
    private static final List<String> ITEM_STAT_PARTS = List.of("damage", "power");

    private SettingsOptions() {}

    static List<PickerOption> entities() {
        List<PickerOption> options = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            SpawnEggItem egg = SpawnEggItem.byId(type);
            options.add(new PickerOption(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString(), type.getDescription(),
                    egg == null ? ItemStack.EMPTY : new ItemStack(egg)));
        }
        return withTags(options, BuiltInRegistries.ENTITY_TYPE);
    }

    static List<PickerOption> blocks() {
        List<PickerOption> options = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            options.add(new PickerOption(BuiltInRegistries.BLOCK.getKey(block).toString(), block.getName(),
                    new ItemStack(block)));
        }
        return withTags(options, BuiltInRegistries.BLOCK);
    }

    private static List<PickerOption> withTags(List<PickerOption> options, Registry<?> registry) {
        registry.getTagNames().map(tag -> Patterns.TAG + tag.location()).sorted()
                .map(tag -> new PickerOption(tag, LootText.placeName(tag), new ItemStack(Items.NAME_TAG)))
                .forEach(options::add);
        return options;
    }

    static List<PickerOption> attributes() {
        return registered(BuiltInRegistries.ATTRIBUTE, SettingsOptions::attributeName, ItemStack.EMPTY);
    }

    static List<PickerOption> itemStats() {
        List<PickerOption> options = new ArrayList<>(ITEM_STAT_PARTS.stream()
                .map(part -> new PickerOption(part, itemStatName(part), ItemStack.EMPTY)).toList());
        options.addAll(attributes());
        return options;
    }

    static List<PickerOption> effects() {
        return registered(BuiltInRegistries.MOB_EFFECT, SettingsOptions::effectName, new ItemStack(Items.POTION));
    }

    private static <T> List<PickerOption> registered(Registry<T> registry, Function<String, Component> naming, ItemStack icon) {
        return registry.keySet().stream().map(ResourceLocation::toString).sorted()
                .map(id -> new PickerOption(id, naming.apply(id), icon)).toList();
    }

    static List<PickerOption> items() {
        return PickerOptions.items();
    }

    static List<PickerOption> structures() {
        return dynamic(Registries.STRUCTURE, LootText::placeName, new ItemStack(Items.FILLED_MAP), true);
    }

    static List<PickerOption> biomes() {
        return dynamic(Registries.BIOME, SettingsOptions::biomeName, new ItemStack(Items.GRASS_BLOCK), true);
    }

    static List<PickerOption> damageTypes() {
        return dynamic(Registries.DAMAGE_TYPE, id -> damageName(id, null), new ItemStack(Items.IRON_SWORD), false);
    }

    static List<PickerOption> damageTags() {
        Registry<?> registry = registry(Registries.DAMAGE_TYPE);
        return registry == null ? List.of() : registry.getTagNames().map(tag -> tag.location().toString()).sorted()
                .map(tag -> new PickerOption(tag, damageName(null, tag), new ItemStack(Items.NAME_TAG))).toList();
    }

    static List<PickerOption> dimensions() {
        Set<String> ids = new TreeSet<>();
        Registry<?> stems = registry(Registries.LEVEL_STEM);
        if (stems != null) {
            stems.keySet().forEach(id -> ids.add(id.toString()));
        }
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            for (ResourceKey<Level> level : connection.levels()) {
                ids.add(level.location().toString());
            }
        }
        ItemStack icon = new ItemStack(Items.ENDER_PEARL);
        return ids.stream().map(id -> new PickerOption(id, LootText.placeName(id), icon)).toList();
    }

    static List<PickerOption> lootTables() {
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) {
            return List.of();
        }
        ItemStack icon = new ItemStack(Items.CHEST);
        return server.reloadableRegistries().getKeys(Registries.LOOT_TABLE).stream().map(ResourceLocation::toString).sorted()
                .map(id -> new PickerOption(id, LootText.placeName(id), icon)).toList();
    }

    static List<PickerOption> difficulties(Config config) {
        return difficultyNames(config).map(name -> new PickerOption(name, difficultyName(name), ItemStack.EMPTY)).toList();
    }

    static Stream<String> difficultyNames(Config config) {
        return config.difficulty_types == null ? Stream.empty()
                : config.difficulty_types.stream().map(type -> type.name).filter(Objects::nonNull).distinct();
    }

    static List<PickerOption> zoneEffects() {
        return DifficultyPlusAPI.zoneEffects().ids().stream().map(ResourceLocation::toString).sorted()
                .map(id -> new PickerOption(id, zoneEffectName(id), ItemStack.EMPTY)).toList();
    }

    private static <T> List<PickerOption> dynamic(ResourceKey<Registry<T>> key, Function<String, Component> naming,
                                                  ItemStack icon, boolean tags) {
        Registry<T> registry = registry(key);
        if (registry == null) {
            return List.of();
        }
        List<PickerOption> options = new ArrayList<>(registry.keySet().stream().map(ResourceLocation::toString).sorted()
                .map(id -> new PickerOption(id, naming.apply(id), icon)).toList());
        return tags ? withTags(options, registry) : options;
    }

    private static <T> Registry<T> registry(ResourceKey<Registry<T>> key) {
        RegistryAccess access = registryAccess();
        return access == null ? null : access.registry(key).orElse(null);
    }

    private static RegistryAccess registryAccess() {
        Minecraft client = Minecraft.getInstance();
        IntegratedServer server = client.getSingleplayerServer();
        if (server != null) {
            return server.registryAccess();
        }
        ClientPacketListener connection = client.getConnection();
        return connection == null ? null : connection.registryAccess();
    }

    static Component entityName(String pattern) {
        ResourceLocation id = ResourceLocation.tryParse(pattern);
        return id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id)
                ? BuiltInRegistries.ENTITY_TYPE.get(id).getDescription() : LootText.placeName(pattern);
    }

    static Component blockName(String pattern) {
        ResourceLocation id = ResourceLocation.tryParse(pattern);
        return id != null && BuiltInRegistries.BLOCK.containsKey(id)
                ? BuiltInRegistries.BLOCK.get(id).getName() : LootText.placeName(pattern);
    }

    static Component biomeName(String pattern) {
        ResourceLocation id = ResourceLocation.tryParse(pattern);
        if (id == null) {
            return LootText.placeName(pattern);
        }
        String key = Util.makeDescriptionId(BIOME, id);
        return I18n.exists(key) ? Component.translatable(key) : LootText.placeName(pattern);
    }

    static Component attributeName(String pattern) {
        Attribute attribute = value(BuiltInRegistries.ATTRIBUTE, pattern);
        return attribute == null ? unknownName(pattern) : Component.translatable(attribute.getDescriptionId());
    }

    private static Component unknownName(String pattern) {
        ResourceLocation id = ResourceLocation.tryParse(pattern);
        return id == null ? LootText.placeName(pattern) : SettingsText.t("limited", LootText.pretty(id), id.getNamespace());
    }

    static Component itemStatName(String pattern) {
        return value(BuiltInRegistries.ATTRIBUTE, pattern) == null ? SettingsText.t("stat.any", pattern) : attributeName(pattern);
    }

    static Component effectName(String pattern) {
        MobEffect effect = value(BuiltInRegistries.MOB_EFFECT, pattern);
        return effect == null ? LootText.placeName(pattern) : effect.getDisplayName();
    }

    private static <T> T value(Registry<T> registry, String pattern) {
        ResourceLocation id = ResourceLocation.tryParse(pattern);
        return id == null ? null : registry.getHolder(id).map(Holder::value).orElse(null);
    }

    static Component damageName(String type, String tag) {
        boolean tagged = tag != null && !tag.isEmpty();
        String raw = tagged ? tag : type;
        ResourceLocation id = raw == null ? null
                : ResourceLocation.tryParse(raw.startsWith(Patterns.TAG) ? raw.substring(Patterns.TAG.length()) : raw);
        return id == null ? Component.literal(raw == null ? "" : raw) : DamageTypeNames.of(id, tagged, null, null);
    }

    static Component difficultyName(String name) {
        return Component.literal(name);
    }

    static Component zoneEffectName(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return Component.literal(parsed == null ? id : LootText.pretty(parsed));
    }
}
