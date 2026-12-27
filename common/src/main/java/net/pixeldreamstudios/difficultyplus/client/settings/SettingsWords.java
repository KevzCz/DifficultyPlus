package net.pixeldreamstudios.difficultyplus.client.settings;

import net.dungeon_difficulty.config.Config;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorStyle;
import net.pixeldreamstudios.difficultyplus.client.loot.LootText;
import net.pixeldreamstudios.difficultyplus.compat.DamageTypeNames;
import net.pixeldreamstudios.difficultyplus.config.DifficultyPlusData;
import net.pixeldreamstudios.difficultyplus.config.DimensionData;
import net.pixeldreamstudios.difficultyplus.config.DistanceScaling;
import net.pixeldreamstudios.difficultyplus.config.GlobalData;
import net.pixeldreamstudios.difficultyplus.config.LevelColours;
import net.pixeldreamstudios.difficultyplus.config.LevelGapData;
import net.pixeldreamstudios.difficultyplus.config.ZoneData;
import net.pixeldreamstudios.difficultyplus.internal.ConfigAccess;
import net.pixeldreamstudios.difficultyplus.internal.ConfigBridge;
import net.pixeldreamstudios.difficultyplus.internal.effect.AttributeEffect;
import net.pixeldreamstudios.difficultyplus.internal.effect.BuiltInEffects;
import net.pixeldreamstudios.difficultyplus.loot.Patterns;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

final class SettingsWords {

    private static final int TICKS_PER_SECOND = 20;
    private static final int RGB = 0xFFFFFF;
    private static final int EXAMPLE_GAP = 10;
    private static final double TENTH_OF_PERCENT = 1000.0;
    private static final String HOSTILE = Config.EntityModifier.Filters.Attitude.HOSTILE.name();
    private static final String FRIENDLY = Config.EntityModifier.Filters.Attitude.FRIENDLY.name();

    private SettingsWords() {}

    static Component onOff(boolean on) {
        return tint(CommonComponents.optionStatus(on), on ? EditorStyle.GOOD : EditorStyle.MUTED);
    }

    private static Component tint(Component text, int colour) {
        return text.copy().withColor(colour & RGB);
    }

    private static Component warn(Component text) {
        return tint(text, EditorStyle.WARN);
    }

    static Component muted(Component text) {
        return tint(text, EditorStyle.MUTED);
    }

    private static Component capital(Component text) {
        String words = text.getString();
        return words.isEmpty() ? text : Component.literal(Character.toUpperCase(words.charAt(0)) + words.substring(1));
    }

    private static Component join(List<Component> parts, String separator) {
        MutableComponent joined = Component.empty();
        for (int index = 0; index < parts.size(); index++) {
            if (index > 0) {
                joined.append(SettingsText.t(separator));
            }
            joined.append(parts.get(index));
        }
        return joined;
    }

    private static Component commas(List<Component> parts) {
        return join(parts, "join.comma");
    }

    private static Component dots(List<Component> parts) {
        return join(parts, "join.dot");
    }

    private static Component sentences(List<Component> parts) {
        return join(parts.stream().<Component>map(part -> SettingsText.t("sentence", part)).toList(), "join.space");
    }

    static boolean empty(String text) {
        return text == null || text.isBlank();
    }

    static boolean any(String pattern) {
        return empty(pattern) || pattern.equals(Patterns.ANY);
    }

    private static Component between(int low, int high) {
        return low == high ? SettingsText.t("level.at", low) : SettingsText.t("levels.between", low, high);
    }

    private static Component rolled(Config.DifficultyReference reference, ZoneData.LevelRange range, Integer pinned) {
        int shift = pinned == null ? 0 : pinned - reference.level;
        boolean random = range != null && range.isRanged();
        int low = random ? range.lowestFor(reference.level) : reference.level;
        int high = random ? range.highestFor(reference.level) : reference.level;
        return between(Math.max(0, low + shift), Math.max(0, high + shift));
    }

    private static Component level(Config.DifficultyReference reference, ZoneData.LevelRange range) {
        List<Component> parts = new ArrayList<>();
        parts.add(rolled(reference, range, null));
        if (reference.entity_level != null) {
            parts.add(SettingsText.t("level.mobs", rolled(reference, range, reference.entity_level)));
        }
        if (reference.reward_level != null) {
            parts.add(SettingsText.t("level.loot", rolled(reference, range, reference.reward_level)));
        }
        return commas(parts);
    }

    private static boolean works(Config.DifficultyReference reference) {
        return reference != null && !empty(reference.name) && reference.level > 0;
    }

    private static Component difficulty(Config.DifficultyReference reference, ZoneData.LevelRange range) {
        return works(reference) ? SettingsText.t("difficulty.at", reference.name, level(reference, range))
                : warn(SettingsText.t("difficulty.skipped"));
    }

    static Component levelRange(ZoneData.LevelRange range, int level) {
        if (!range.isValid()) {
            return warn(SettingsText.t(range.max < range.min ? "range.reversed" : "range.negative"));
        }
        if (!range.isRanged()) {
            return muted(SettingsText.t("off"));
        }
        if (range.mode == ZoneData.LevelRange.Mode.ABSOLUTE || level > 0) {
            int low = range.lowestFor(level);
            int high = range.highestFor(level);
            return low == high ? warn(SettingsText.t("range.fixed", low)) : capital(between(low, high));
        }
        List<Component> parts = new ArrayList<>();
        parts.add(SettingsText.t("range.relative", SettingsText.signed(range.min), SettingsText.signed(range.max)));
        if (range.floor != null && range.floor > 0) {
            parts.add(SettingsText.t("range.floor", range.floor));
        }
        if (range.ceiling != null) {
            parts.add(SettingsText.t("range.ceiling", range.ceiling));
        }
        return commas(parts);
    }

    private static Component distanceSteps(DistanceScaling scaling) {
        List<Component> parts = new ArrayList<>();
        parts.add(SettingsText.t(Math.abs(scaling.add_level) == 1 ? "distance.step" : "distance.steps",
                SettingsText.signed(scaling.add_level), scaling.per_blocks));
        if (scaling.grace_radius > 0) {
            parts.add(SettingsText.t("distance.grace", scaling.grace_radius));
        }
        if (scaling.max_add > 0) {
            parts.add(SettingsText.t("distance.cap", scaling.max_add));
        }
        return commas(parts);
    }

    static Component distance(DistanceScaling scaling, boolean zone) {
        if (scaling.isActive()) {
            return distanceSteps(scaling);
        }
        if (zone && !scaling.enabled && !scaling.override) {
            return muted(SettingsText.t("distance.inherited"));
        }
        return muted(SettingsText.t(zone ? "distance.opted_out" : "off"));
    }

    private static boolean hasStructure(Config.Zone.Filters filters) {
        return filters != null && !any(filters.structure);
    }

    private static boolean hasBiome(Config.Zone.Filters filters) {
        return filters != null && !any(filters.biome);
    }

    static Component place(Config.Zone.Filters filters) {
        if (hasStructure(filters)) {
            return LootText.placeName(filters.structure);
        }
        return hasBiome(filters) ? SettingsOptions.biomeName(filters.biome) : SettingsText.t("anywhere");
    }

    static ItemStack placeIcon(Config.Zone.Filters filters) {
        if (hasStructure(filters)) {
            return new ItemStack(Items.FILLED_MAP);
        }
        return new ItemStack(hasBiome(filters) ? Items.GRASS_BLOCK : Items.COMPASS);
    }

    private static Component where(Config.Zone.Filters filters) {
        if (hasStructure(filters) && hasBiome(filters)) {
            return SettingsText.t("where.both", LootText.placeName(filters.structure), SettingsOptions.biomeName(filters.biome));
        }
        if (hasStructure(filters)) {
            return SettingsText.t("where.structure", LootText.placeName(filters.structure));
        }
        return hasBiome(filters) ? SettingsText.t("where.biome", SettingsOptions.biomeName(filters.biome))
                : SettingsText.t("where.anywhere");
    }

    static Component zoneRow(Config.Zone zone) {
        ZoneData data = ((ConfigAccess.Zone) (Object) zone).difficultyplus$zone();
        List<Component> parts = new ArrayList<>();
        parts.add(difficulty(zone.difficulty, data.level_range));
        if (works(zone.difficulty) && !data.level_range.isValid()) {
            parts.add(levelRange(data.level_range, zone.difficulty.level));
        }
        if (works(zone.difficulty) && data.distance_scaling.isActive()) {
            parts.add(distanceSteps(data.distance_scaling));
        }
        return dots(parts);
    }

    static Component zone(Config.Zone zone) {
        if (!works(zone.difficulty)) {
            return warn(SettingsText.t("zone.skipped"));
        }
        ZoneData data = ((ConfigAccess.Zone) (Object) zone).difficultyplus$zone();
        List<Component> parts = new ArrayList<>();
        parts.add(SettingsText.t("zone.uses", where(zone.zone_matches), zone.difficulty.name,
                level(zone.difficulty, data.level_range)));
        if (!data.level_range.isValid()) {
            parts.add(levelRange(data.level_range, zone.difficulty.level));
        } else if (data.level_range.isRanged()) {
            parts.add(SettingsText.t("zone.rolls"));
        }
        if (data.distance_scaling.isActive()) {
            parts.add(SettingsText.t("zone.rises", distanceSteps(data.distance_scaling)));
        }
        return sentences(parts);
    }

    static Component override(Config.Zone.TypeOverride override) {
        return empty(override.difficulty_name) ? warn(SettingsText.t("override.skipped"))
                : SettingsText.t("override.uses", override.difficulty_name);
    }

    static Component dimensionName(Config.Dimension dimension) {
        String pattern = dimension.world_matches == null ? null : dimension.world_matches.dimension;
        return any(pattern) ? SettingsText.t("any_dimension") : LootText.placeName(pattern);
    }

    static Component dimensionRow(Config.Dimension dimension) {
        List<Component> parts = new ArrayList<>();
        parts.add(works(dimension.difficulty) ? difficulty(dimension.difficulty, null) : SettingsText.t("dimension.vanilla"));
        int zones = dimension.zones == null ? 0 : dimension.zones.size();
        if (zones > 0) {
            parts.add(SettingsText.t(zones == 1 ? "dimension.zone" : "dimension.zones", zones));
        }
        DimensionData data = ConfigBridge.forDimension(dimension);
        if (data.distance_scaling != null && data.distance_scaling.isActive()) {
            parts.add(distanceSteps(data.distance_scaling));
        }
        return dots(parts);
    }

    static Component dimension(Config.Dimension dimension) {
        List<Component> parts = new ArrayList<>();
        Component name = dimensionName(dimension);
        parts.add(works(dimension.difficulty)
                ? SettingsText.t("dimension.uses", name, dimension.difficulty.name, level(dimension.difficulty, null))
                : SettingsText.t("dimension.no_difficulty", name));
        parts.add(SettingsText.t("dimension.order"));
        return sentences(parts);
    }

    static Component typeName(Config.DifficultyType type) {
        return empty(type.name) ? SettingsText.t("unnamed") : Component.literal(type.name);
    }

    static Component typeRow(Config.DifficultyType type) {
        List<Component> parts = new ArrayList<>();
        if (!empty(type.parent)) {
            parts.add(SettingsText.t("type.parent", type.parent));
        }
        for (Config.EntityModifier modifier : orEmpty(type.entities)) {
            List<Component> changes = changes(modifier, StatUse.MOB_LEVEL);
            if (!spawnerChanges(modifier.spawners).isEmpty()) {
                changes.add(SettingsText.t("type.changed_spawners"));
            }
            if (!changes.isEmpty()) {
                parts.add(SettingsText.t("type.rule", modifierName(modifier), commas(changes)));
            }
        }
        addZoneRules(parts, type);
        return parts.isEmpty() ? nothing() : dots(parts);
    }

    static Component type(Config.DifficultyType type) {
        List<Component> parts = new ArrayList<>();
        if (!empty(type.parent)) {
            parts.add(SettingsText.t("type.includes", type.parent));
        }
        Set<String> stats = new LinkedHashSet<>();
        for (Config.EntityModifier modifier : orEmpty(type.entities)) {
            for (Config.AttributeModifier attribute : orEmpty(modifier.attributes)) {
                if (!empty(attribute.attribute)) {
                    stats.add(SettingsOptions.attributeName(attribute.attribute).getString());
                }
            }
            if (modifier.experience_multiplier != 0) {
                stats.add(SettingsText.t("type.experience").getString());
            }
            if (!spawnerChanges(modifier.spawners).isEmpty()) {
                stats.add(SettingsText.t("type.spawners").getString());
            }
        }
        if (!stats.isEmpty()) {
            parts.add(SettingsText.t("type.changes", commas(stats.stream().<Component>map(Component::literal).toList())));
        }
        addZoneRules(parts, type);
        return parts.isEmpty() ? nothing() : sentences(parts);
    }

    private static void addZoneRules(List<Component> parts, Config.DifficultyType type) {
        DifficultyPlusData data = ((ConfigAccess.Type) (Object) type).difficultyplus$data();
        addList(parts, "type.mobs_take", orEmpty(data.mob_resistances).stream().map(SettingsWords::resistanceBrief).toList());
        addList(parts, "type.players_take", orEmpty(data.player_resistances).stream().map(SettingsWords::resistanceBrief).toList());
        addList(parts, "type.effects", orEmpty(data.zone_effects).stream().map(SettingsWords::effectBrief).toList());
        if (type.allow_loot_scaling != null) {
            parts.add(SettingsText.t(type.allow_loot_scaling ? "type.loot" : "type.no_loot"));
        }
    }

    private static void addList(List<Component> parts, String key, List<Component> values) {
        List<Component> shown = values.stream().filter(value -> !value.getString().isEmpty()).toList();
        if (!shown.isEmpty()) {
            parts.add(SettingsText.t(key, commas(shown)));
        }
    }

    private static <T> List<T> orEmpty(List<T> values) {
        return Objects.requireNonNullElse(values, List.of());
    }

    private static Component nothing() {
        return muted(SettingsText.t("changes_nothing"));
    }

    private static Component mob(String attitude, String type) {
        Component group = SettingsText.t(HOSTILE.equalsIgnoreCase(attitude) ? "mob.hostile"
                : FRIENDLY.equalsIgnoreCase(attitude) ? "mob.friendly" : "mob.any");
        if (any(type)) {
            return group;
        }
        return type.startsWith(Patterns.EXCLUDE)
                ? SettingsText.t("mob.except", group, SettingsOptions.entityName(type.substring(Patterns.EXCLUDE.length())))
                : SettingsOptions.entityName(type);
    }

    static boolean everyone(DifficultyPlusData.TargetFilter targets) {
        return targets == null || any(targets.type) && !HOSTILE.equalsIgnoreCase(targets.attitude)
                && !FRIENDLY.equalsIgnoreCase(targets.attitude);
    }

    private static Component affected(DifficultyPlusData.TargetFilter targets) {
        if (targets == null) {
            return SettingsText.t("players");
        }
        Component mobs = mob(targets.attitude, targets.type);
        boolean withPlayers = any(targets.type) && !HOSTILE.equalsIgnoreCase(targets.attitude);
        return withPlayers ? SettingsText.t("players_and", mobs) : mobs;
    }

    static Component modifierName(Config.EntityModifier modifier) {
        Config.EntityModifier.Filters filters = modifier.entity_matches;
        return capital(filters == null ? mob(null, null)
                : mob(filters.attitude == null ? null : filters.attitude.name(), filters.type));
    }

    private static List<Component> stats(List<Config.AttributeModifier> attributes, StatUse use) {
        List<Component> parts = new ArrayList<>();
        for (Config.AttributeModifier modifier : orEmpty(attributes)) {
            if (empty(modifier.attribute)) {
                continue;
            }
            Component name = use.name(modifier.attribute);
            if (modifier.value != 0) {
                parts.add(SettingsText.t("stat.change", name, amount(modifier, modifier.value)));
            }
            if (modifier.offset != 0) {
                parts.add(SettingsText.t("stat.once", name, amount(modifier, modifier.offset)));
            }
        }
        return parts;
    }

    private static List<Component> changes(Config.EntityModifier modifier, StatUse use) {
        List<Component> parts = stats(modifier.attributes, use);
        if (use == StatUse.MOB_LEVEL && modifier.experience_multiplier != 0) {
            parts.add(SettingsText.t("stat.change", SettingsText.t("type.experience"),
                    SettingsText.signedPercent(modifier.experience_multiplier)));
        }
        return parts;
    }

    static Component modifier(Config.EntityModifier modifier, StatUse use) {
        List<Component> parts = new ArrayList<>();
        List<Component> changes = changes(modifier, use);
        if (!changes.isEmpty()) {
            parts.add(use.list(commas(changes)));
        }
        List<Component> spawners = use == StatUse.MOB_LEVEL ? spawnerChanges(modifier.spawners) : List.of();
        if (!spawners.isEmpty()) {
            parts.add(SettingsText.t("modifier.spawners", commas(spawners)));
        }
        return parts.isEmpty() ? nothing() : dots(parts);
    }

    static Component spawners(Config.SpawnerModifier spawners) {
        List<Component> changes = spawnerChanges(spawners);
        return changes.isEmpty() ? muted(SettingsText.t("unchanged")) : StatUse.MOB_LEVEL.list(commas(changes));
    }

    private static List<Component> spawnerChanges(Config.SpawnerModifier spawners) {
        List<Component> parts = new ArrayList<>();
        if (spawners != null) {
            addSpawner(parts, "spawn_count_multiplier", spawners.spawn_count_multiplier);
            addSpawner(parts, "max_nearby_entities_multiplier", spawners.max_nearby_entities_multiplier);
            addSpawner(parts, "spawn_range_multiplier", spawners.spawn_range_multiplier);
            addSpawner(parts, "min_spawn_delay_multiplier", spawners.min_spawn_delay_multiplier);
            addSpawner(parts, "max_spawn_delay_multiplier", spawners.max_spawn_delay_multiplier);
            addSpawner(parts, "required_player_range_multiplier", spawners.required_player_range_multiplier);
        }
        return parts;
    }

    private static void addSpawner(List<Component> parts, String field, float share) {
        if (share != 0) {
            parts.add(SettingsText.t("stat.change", SettingsText.field(field), SettingsText.signedPercent(share)));
        }
    }

    static Component attributeName(Config.AttributeModifier modifier, StatUse use) {
        return empty(modifier.attribute) ? SettingsText.t("pick_attribute") : use.name(modifier.attribute);
    }

    private static String amount(Config.AttributeModifier modifier, float value) {
        return modifier.operation == Config.Operation.MULTIPLY_BASE ? SettingsText.signedPercent(value) : SettingsText.signed(value);
    }

    static Component attribute(Config.AttributeModifier modifier, StatUse use) {
        List<Component> parts = new ArrayList<>();
        if (modifier.value != 0) {
            parts.add(use.each(amount(modifier, modifier.value)));
        }
        if (modifier.randomness > 0) {
            parts.add(SettingsText.t("attribute.random", modifier.operation == Config.Operation.MULTIPLY_BASE
                    ? SettingsText.percent(modifier.randomness) : SettingsText.decimal(modifier.randomness)));
        }
        if (modifier.offset != 0) {
            parts.add(SettingsText.t("attribute.once", amount(modifier, modifier.offset)));
        }
        return parts.isEmpty() ? nothing() : capital(commas(parts));
    }

    static Component matcherName(Config.EntityMatcher matcher) {
        if (!empty(matcher.entity_type)) {
            return capital(mob(null, matcher.entity_type));
        }
        return empty(matcher.loot_table) ? SettingsText.t("pick_mob") : LootText.placeName(matcher.loot_table);
    }

    static Component matcher(Config.EntityMatcher matcher) {
        ZoneData.LevelRange range = ((ConfigAccess.Entity) (Object) matcher).difficultyplus$entity().level_range;
        List<Component> parts = new ArrayList<>();
        parts.add(difficulty(matcher.difficulty, range));
        if (works(matcher.difficulty) && range != null && !range.isValid()) {
            parts.add(levelRange(range, matcher.difficulty.level));
        }
        return dots(parts);
    }

    static Component resistanceName(DifficultyPlusData.ResistanceEntry entry) {
        if (empty(entry.damage_tag) && empty(entry.damage_type)) {
            return SettingsText.t("pick_damage");
        }
        if (!empty(entry.display_key) || !empty(entry.display_text)) {
            return DamageTypeNames.of(null, false, entry.display_key, entry.display_text);
        }
        return SettingsOptions.damageName(entry.damage_type, entry.damage_tag);
    }

    private static Component onlyFor(DifficultyPlusData.TargetFilter targets) {
        return everyone(targets) ? null : mob(targets.attitude, targets.type);
    }

    static Component resistance(DifficultyPlusData.ResistanceEntry entry) {
        List<Component> parts = new ArrayList<>();
        if (entry.percent != 0) {
            parts.add(SettingsText.t(entry.percent > 0 ? "resistance.less" : "resistance.more",
                    SettingsText.percent(Math.abs(entry.percent))));
        }
        if (entry.flat != 0) {
            parts.add(SettingsText.t(entry.flat > 0 ? "resistance.flat_less" : "resistance.flat_more",
                    SettingsText.decimal(Math.abs(entry.flat))));
        }
        if (parts.isEmpty()) {
            return nothing();
        }
        limits(entry.min_level, entry.max_level, onlyFor(entry.targets)).forEach(limit -> parts.add(capital(limit)));
        return dots(parts);
    }

    private static Component resistanceBrief(DifficultyPlusData.ResistanceEntry entry) {
        if (empty(entry.damage_tag) && empty(entry.damage_type)) {
            return Component.empty();
        }
        Component name = resistanceName(entry);
        List<Component> parts = new ArrayList<>();
        if (entry.percent != 0) {
            parts.add(SettingsText.t(entry.percent > 0 ? "take.less" : "take.more",
                    SettingsText.percent(Math.abs(entry.percent)), name));
        }
        if (entry.flat != 0) {
            parts.add(SettingsText.t(entry.flat > 0 ? "take.flat_less" : "take.flat_more",
                    SettingsText.decimal(Math.abs(entry.flat)), name));
        }
        return parts.isEmpty() ? Component.empty()
                : limited(commas(parts), limits(entry.min_level, entry.max_level, onlyFor(entry.targets)));
    }

    private static Component limited(Component text, List<Component> limits) {
        return limits.isEmpty() ? text : SettingsText.t("limited", text, commas(limits));
    }

    private static List<Component> limits(int min, int max, Component who) {
        List<Component> parts = new ArrayList<>();
        if (who != null) {
            parts.add(who);
        }
        if (min > 0 || max > 0) {
            parts.add(levels(min, max));
        }
        return parts;
    }

    private static Component levels(int min, int max) {
        if (max <= 0) {
            return SettingsText.t("levels.from", min);
        }
        return min <= 0 ? SettingsText.t("levels.to", max) : between(min, max);
    }

    static Component effectName(DifficultyPlusData.ZoneEffectEntry entry) {
        return empty(entry.type) ? SettingsText.t("pick_effect") : SettingsOptions.zoneEffectName(entry.type);
    }

    static Component effect(DifficultyPlusData.ZoneEffectEntry entry) {
        Component result = effectResult(entry);
        if (result.getString().isEmpty()) {
            return warn(SettingsText.t("effect.nothing"));
        }
        List<Component> parts = new ArrayList<>();
        parts.add(result);
        limits(entry.min_level, entry.max_level, affected(entry.targets)).forEach(limit -> parts.add(capital(limit)));
        return dots(parts);
    }

    private static Component effectBrief(DifficultyPlusData.ZoneEffectEntry entry) {
        Component result = effectResult(entry);
        return result.getString().isEmpty() ? result : limited(result, limits(entry.min_level, entry.max_level,
                entry.targets == null ? null : affected(entry.targets)));
    }

    private static Component effectResult(DifficultyPlusData.ZoneEffectEntry entry) {
        String type = Objects.requireNonNullElse(entry.type, "");
        if (type.equals(BuiltInEffects.ATTRIBUTE.toString())) {
            double value = Objects.requireNonNullElse(entry.value, 0.0);
            boolean plain = AttributeEffect.operation(entry.operation) == AttributeModifier.Operation.ADD_VALUE;
            return empty(entry.attribute) ? Component.empty()
                    : SettingsText.t("stat.change", SettingsOptions.attributeName(entry.attribute),
                    plain ? SettingsText.signed(value) : SettingsText.signedPercent(value));
        }
        if (type.equals(BuiltInEffects.STATUS_EFFECT.toString())) {
            int strength = Objects.requireNonNullElse(entry.amplifier, 0) + 1;
            Component name = empty(entry.effect) ? Component.empty() : SettingsOptions.effectName(entry.effect);
            return empty(entry.effect) || strength == 1 ? name : SettingsText.t("effect.status", name, strength);
        }
        if (type.equals(BuiltInEffects.DAMAGE_OVER_TIME.toString())) {
            return SettingsText.t("effect.damage", SettingsText.decimal(Objects.requireNonNullElse(entry.amount, 1.0F)),
                    SettingsText.decimal((entry.interval <= 0 ? TICKS_PER_SECOND : entry.interval) / (double) TICKS_PER_SECOND));
        }
        return type.isEmpty() ? Component.empty() : SettingsOptions.zoneEffectName(type);
    }

    static Component spawnRuleName(GlobalData.SpawnRule rule) {
        return capital(rule.targets == null ? mob(null, null) : mob(rule.targets.attitude, rule.targets.type));
    }

    static Component spawnRule(GlobalData.SpawnRule rule) {
        List<Component> parts = new ArrayList<>();
        parts.add(rule.min_level <= 0 && rule.max_level <= 0 ? SettingsText.t("spawn.any_level")
                : SettingsText.t("spawn.only", levels(rule.min_level, rule.max_level)));
        parts.add(SettingsText.t(rule.allow_outside_zones ? "spawn.outside" : "spawn.not_outside"));
        return dots(parts);
    }

    static Component itemName(Config.ItemModifier modifier) {
        Config.ItemModifier.Filters filters = modifier.item_matches;
        if (filters != null && !any(filters.id)) {
            return LootText.itemName(filters.id);
        }
        return filters != null && !empty(filters.loot_table_regex)
                ? SettingsText.t("item.from", filters.loot_table_regex) : SettingsText.t("item.any");
    }

    static ItemStack itemIcon(Config.ItemModifier modifier) {
        Config.ItemModifier.Filters filters = modifier.item_matches;
        return filters != null && !any(filters.id) ? LootText.itemIcon(filters.id) : ItemStack.EMPTY;
    }

    static Component item(Config.ItemModifier modifier) {
        List<Component> changes = stats(modifier.attributes, StatUse.ITEM);
        return changes.isEmpty() ? nothing() : StatUse.ITEM.list(commas(changes));
    }

    static Component rewardCurve(GlobalData.RewardCurve curve) {
        List<Component> parts = new ArrayList<>();
        if (curve.scale != 1) {
            parts.add(SettingsText.t("curve.times", SettingsText.decimal(curve.scale)));
        }
        if (curve.ceiling != null) {
            parts.add(SettingsText.t("curve.cap", curve.ceiling));
        }
        return parts.isEmpty() ? muted(SettingsText.t("unchanged")) : dots(parts);
    }

    static Component structureZones(GlobalData.StructureZones zones) {
        return zones.pieces_only ? SettingsText.t("pieces.rooms", zones.piece_margin) : SettingsText.t("pieces.whole");
    }

    static Component half(LevelGapData.Half half, boolean below, boolean taken) {
        if (!half.enabled) {
            return onOff(false);
        }
        List<Component> parts = new ArrayList<>();
        if (half.dealt_per_level != 0) {
            parts.add(SettingsText.t("half.dealt", gapEffect(half, half.dealt_per_level, !below)));
        }
        if (taken && half.taken_per_level != 0) {
            parts.add(SettingsText.t("half.taken", gapEffect(half, half.taken_per_level, below)));
        }
        return parts.isEmpty() ? muted(SettingsText.t("unchanged"))
                : SettingsText.t("half.example", EXAMPLE_GAP, commas(parts));
    }

    private static String gapEffect(LevelGapData.Half half, float rate, boolean raises) {
        return SettingsText.signedPercent(
                Math.round((half.multiplier(EXAMPLE_GAP, rate, raises) - 1) * TENTH_OF_PERCENT) / TENTH_OF_PERCENT);
    }

    static Component weight(LevelGapData.CategoryWeight weight) {
        return SettingsText.t("weight.times", SettingsText.decimal(weight.weight));
    }

    static Component weightName(LevelGapData.CategoryWeight weight) {
        return empty(weight.category) ? SettingsText.t("pick_category") : Component.literal(weight.category);
    }

    static Component stopName(LevelColours.Stop stop) {
        return SettingsText.t("level_stop", stop.level).copy().withColor(stop.rgb());
    }

    static Component stop(LevelColours.Stop stop) {
        return Component.literal(stop.colour == null ? "" : stop.colour);
    }
}
