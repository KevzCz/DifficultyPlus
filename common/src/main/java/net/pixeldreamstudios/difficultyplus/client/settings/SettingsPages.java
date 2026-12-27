package net.pixeldreamstudios.difficultyplus.client.settings;

import net.dungeon_difficulty.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.pixeldreamstudios.difficultyplus.client.gui.EditorRow;
import net.pixeldreamstudios.difficultyplus.client.loot.ClientLoot;
import net.pixeldreamstudios.difficultyplus.client.loot.LootHomeScreen;
import net.pixeldreamstudios.difficultyplus.client.loot.LootText;
import net.pixeldreamstudios.difficultyplus.compat.xaero.ZoneColours;
import net.pixeldreamstudios.difficultyplus.config.ClientData;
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

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.Stream;

final class SettingsPages {

    private static final List<String> ATTITUDES = Stream.of(Config.EntityModifier.Filters.Attitude.values()).map(Enum::name).toList();

    private SettingsPages() {}

    static Page tab(SettingsScreen.Tab tab, SettingsSession session) {
        Config config = session.config();
        return switch (tab) {
            case GENERAL -> general(config);
            case MAP -> map(session.client());
            case TYPES -> difficultyTypes(config);
            case DIMENSIONS -> dimensions(config);
            case LOOT_SCALING -> lootScaling(config);
            case LOOT_RULES -> new FieldsPage(SettingsPages::lootRules, () -> SettingsText.t("loot_rules.hint"));
        };
    }

    private static Component more() {
        return SettingsText.t("more");
    }

    private static Page general(Config config) {
        GlobalData global = ((ConfigAccess.Global) (Object) config).difficultyplus$global();
        Config.Meta meta = config.meta == null ? config.meta = new Config.Meta() : config.meta;
        Config.Announcement announcement = config.announcement == null
                ? config.announcement = new Config.Announcement() : config.announcement;
        return new FieldsPage(() -> new Fields("general")
                .link("level_gap", () -> SettingsWords.onOff(global.level_gap.enabled), () -> levelGap(global.level_gap, config))
                .link("per_player_difficulty", () -> SettingsWords.onOff(config.per_player_difficulty != null
                        && config.per_player_difficulty.enabled), () -> perPlayer(config))
                .link("announcement", () -> SettingsWords.onOff(announcement.enabled), () -> announcement(announcement))
                .list("spawn_rules", new ListPage<>(() -> global.spawn_rules, value -> global.spawn_rules = value,
                        GlobalData.SpawnRule::new, false, SettingsWords::spawnRuleName, SettingsWords::spawnRule,
                        rule -> ItemStack.EMPTY, SettingsPages::spawnRule))
                .link("reward_curve", () -> SettingsWords.rewardCurve(global.reward_curve), () -> rewardCurve(global.reward_curve))
                .share("resistance_reduction_cap", () -> global.resistance_reduction_cap,
                        value -> global.resistance_reduction_cap = (float) value)
                .link("late_equipment", () -> SettingsWords.onOff(global.late_equipment.enabled),
                        () -> lateEquipment(global.late_equipment))
                .link("structure_refresh", () -> SettingsWords.onOff(global.structure_refresh.enabled),
                        () -> structureRefresh(global.structure_refresh))
                .link("structure_zones", () -> SettingsWords.structureZones(global.structure_zones),
                        () -> structureZones(global.structure_zones))
                .link("zone_map", () -> SettingsWords.onOff(global.zone_map.enabled), () -> zoneMap(global.zone_map))
                .wholeAtLeast("zone_poll_interval", () -> global.zone_poll_interval, value -> global.zone_poll_interval = value, 1)
                .wholeAtLeast("biome_fill_budget", () -> global.biome_fill_budget, value -> global.biome_fill_budget = value, 0)
                .link("meta", SettingsPages::more, () -> meta(meta))
                .build());
    }

    private static Page meta(Config.Meta meta) {
        return new FieldsPage(() -> new Fields("meta")
                .toggle("merge_item_modifiers", () -> meta.merge_item_modifiers, value -> meta.merge_item_modifiers = value)
                .decimal("rounding_unit", () -> meta.rounding_unit == null ? 0 : meta.rounding_unit, value -> meta.rounding_unit = value)
                .toggle("sanitize_config", () -> meta.sanitize_config, value -> meta.sanitize_config = value)
                .build());
    }

    private static Page announcement(Config.Announcement value) {
        return new FieldsPage(() -> new Fields("announcement")
                .toggle("enabled", () -> value.enabled, on -> value.enabled = on)
                .wholeAtLeast("check_interval_seconds", () -> value.check_interval_seconds,
                        seconds -> value.check_interval_seconds = seconds, 1)
                .wholeAtLeast("history_size", () -> value.history_size, size -> value.history_size = size, 0)
                .build());
    }

    private static Page perPlayer(Config config) {
        Part<Config.PerPlayerDifficulty> part = Part.of(config.per_player_difficulty, SettingsPages::freshPerPlayer,
                value -> config.per_player_difficulty = value);
        return new FieldsPage(() -> new Fields("per_player")
                .toggle("enabled", () -> part.read().enabled, on -> part.write().enabled = on)
                .choice("counting", List.of(Config.PerPlayerDifficulty.Counting.values()), () -> part.read().counting,
                        value -> part.write().counting = value)
                .wholeAtLeast("cap", () -> part.read().cap, value -> part.write().cap = value, 1)
                .list("entities", modifiers(() -> part.read().entities, value -> part.write().entities = value,
                        StatUse.MOB_PLAYER))
                .build());
    }

    private static Config.PerPlayerDifficulty freshPerPlayer() {
        Config.PerPlayerDifficulty fresh = new Config.PerPlayerDifficulty();
        fresh.enabled = false;
        return fresh;
    }

    private static ListPage<Config.EntityModifier> modifiers(Supplier<List<Config.EntityModifier>> get,
                                                             Consumer<List<Config.EntityModifier>> set, StatUse use) {
        return new ListPage<>(get, set, Config.EntityModifier::new, false, SettingsWords::modifierName,
                modifier -> SettingsWords.modifier(modifier, use), modifier -> ItemStack.EMPTY, modifier -> modifier(modifier, use));
    }

    private static Page zoneMap(GlobalData.ZoneMap value) {
        return new FieldsPage(() -> new Fields("zone_map")
                .toggle("enabled", () -> value.enabled, on -> value.enabled = on)
                .wholeAtLeast("send_distance", () -> value.send_distance, distance -> value.send_distance = distance, 0)
                .toggle("quart_detail", () -> value.quart_detail, on -> value.quart_detail = on)
                .build());
    }

    private static Page structureZones(GlobalData.StructureZones value) {
        return new FieldsPage(() -> new Fields("structure_zones")
                .toggle("pieces_only", () -> value.pieces_only, on -> value.pieces_only = on)
                .wholeAtLeast("piece_margin", () -> value.piece_margin, margin -> value.piece_margin = margin, 0)
                .build(), () -> SettingsWords.structureZones(value));
    }

    private static Page rewardCurve(GlobalData.RewardCurve value) {
        return new FieldsPage(() -> new Fields("reward_curve")
                .decimal("scale", () -> value.scale, scale -> value.scale = (float) scale)
                .maybeWhole("ceiling", () -> value.ceiling, ceiling -> value.ceiling = ceiling)
                .build(), () -> SettingsWords.rewardCurve(value));
    }

    private static Page lateEquipment(GlobalData.LateEquipment value) {
        return new FieldsPage(() -> new Fields("late_equipment")
                .toggle("enabled", () -> value.enabled, on -> value.enabled = on)
                .wholeAtLeast("scale_within_ticks", () -> value.scale_within_ticks, ticks -> value.scale_within_ticks = ticks, 0)
                .build());
    }

    private static Page levelGap(LevelGapData value, Config config) {
        return new FieldsPage(() -> new Fields("level_gap")
                .toggle("enabled", () -> value.enabled, on -> value.enabled = on)
                .link("player_below", () -> SettingsWords.half(value.player_below, true, true), () -> half("player_below", value.player_below, true, true))
                .link("player_above", () -> SettingsWords.half(value.player_above, false, true), () -> half("player_above", value.player_above, false, true))
                .link("mob_vs_mob", () -> SettingsWords.onOff(value.mob_vs_mob.enabled), () -> mobVsMob(value.mob_vs_mob))
                .link("owned_mobs", () -> SettingsWords.onOff(value.owned_mobs.enabled), () -> ownedMobs(value.owned_mobs, config))
                .choice("mode", List.of(LevelGapData.Mode.values()), value::modeOrDefault, mode -> value.mode = mode)
                .texts("categories", new TextsPage(() -> value.categories, categories -> value.categories = categories,
                        null, Component::literal, Accepts.EXACT))
                .list("weights", new ListPage<>(() -> value.weights, weights -> value.weights = weights,
                        LevelGapData.CategoryWeight::new, false, SettingsWords::weightName, SettingsWords::weight,
                        weight -> ItemStack.EMPTY, SettingsPages::weight))
                .decimal("player_scale", () -> value.player_scale, scale -> value.player_scale = (float) scale)
                .build());
    }

    private static Page weight(LevelGapData.CategoryWeight value) {
        return new FieldsPage(() -> new Fields("weight")
                .requiredText("category", () -> value.category, category -> value.category = category)
                .decimal("weight", () -> value.weight, weight -> value.weight = (float) weight)
                .build(), () -> SettingsWords.weight(value));
    }

    private static Page half(String page, LevelGapData.Half value, boolean below, boolean taken) {
        return new FieldsPage(() -> {
            Fields fields = new Fields("half")
                    .toggle("enabled", () -> value.enabled, on -> value.enabled = on)
                    .tips(page)
                    .decimal("dealt_per_level", () -> value.dealt_per_level, rate -> value.dealt_per_level = (float) rate);
            if (taken) {
                fields.decimal("taken_per_level", () -> value.taken_per_level, rate -> value.taken_per_level = (float) rate);
            }
            return fields.tips("half")
                    .choice("curve", List.of(LevelGapData.Curve.values()), value::curveOrDefault, curve -> value.curve = curve)
                    .decimal("min_multiplier", () -> value.min_multiplier, lowest -> value.min_multiplier = (float) lowest)
                    .decimal("max_multiplier", () -> value.max_multiplier, highest -> value.max_multiplier = (float) highest)
                    .build();
        }, () -> SettingsWords.half(value, below, taken));
    }

    private static Page mobVsMob(LevelGapData.MobVsMob value) {
        return new FieldsPage(() -> new Fields("mob_vs_mob")
                .toggle("enabled", () -> value.enabled, on -> value.enabled = on)
                .link("attacker_below", () -> SettingsWords.half(value.attacker_below, true, false),
                        () -> half("attacker_below", value.attacker_below, true, false))
                .link("attacker_above", () -> SettingsWords.half(value.attacker_above, false, false),
                        () -> half("attacker_above", value.attacker_above, false, false))
                .build());
    }

    private static Page ownedMobs(LevelGapData.OwnedMobs value, Config config) {
        Part<DifficultyPlusData.TargetFilter> targets = Part.of(value.targets, DifficultyPlusData.TargetFilter::new,
                fresh -> value.targets = fresh);
        return new FieldsPage(() -> targets(new Fields("owned_mobs")
                .toggle("enabled", () -> value.enabled, on -> value.enabled = on)
                .pick("difficulty", () -> value.difficulty, name -> value.difficulty = Objects.requireNonNullElse(name, ""),
                        () -> SettingsOptions.difficulties(config), SettingsOptions::difficultyName, Accepts.EXACT), targets)
                .build());
    }

    private static Fields targets(Fields fields, Part<DifficultyPlusData.TargetFilter> part) {
        return fields.choice("attitude", ATTITUDES,
                        () -> SettingsWords.empty(part.read().attitude) ? ATTITUDES.getLast()
                                : part.read().attitude.toUpperCase(Locale.ROOT),
                        attitude -> part.write().attitude = attitude)
                .match("type", () -> part.read().type, type -> part.write().type = Objects.requireNonNullElse(type, ""),
                        SettingsOptions::entities, SettingsOptions::entityName, Accepts.PATTERNS);
    }

    private static Page structureRefresh(GlobalData.StructureRefresh value) {
        return new FieldsPage(() -> new Fields("structure_refresh")
                .toggle("enabled", () -> value.enabled, on -> value.enabled = on)
                .wholeAtLeast("cooldown_minutes", () -> value.cooldown_minutes, minutes -> value.cooldown_minutes = minutes, 0)
                .texts("blacklist", structures(() -> value.blacklist, list -> value.blacklist = list))
                .texts("reroll_blacklist", structures(() -> value.reroll_blacklist, list -> value.reroll_blacklist = list))
                .texts("key_blocks", new TextsPage(() -> value.key_blocks, list -> value.key_blocks = list,
                        SettingsOptions::blocks, SettingsOptions::blockName, Accepts.TAGS))
                .toggle("clear_owned_entities", () -> value.clear_owned_entities, on -> value.clear_owned_entities = on)
                .texts("never_clear", new TextsPage(() -> value.never_clear, list -> value.never_clear = list,
                        SettingsOptions::entities, SettingsOptions::entityName, Accepts.PATTERNS))
                .link("reliquary_drops", SettingsPages::more, () -> reliquaryDrops(value))
                .wholeAtLeast("chunks_per_tick", () -> value.chunks_per_tick, chunks -> value.chunks_per_tick = chunks, 1)
                .build());
    }

    private static TextsPage structures(Supplier<List<String>> get, Consumer<List<String>> set) {
        return new TextsPage(get, set, SettingsOptions::structures, LootText::placeName, Accepts.PATTERNS);
    }

    private static Page reliquaryDrops(GlobalData.StructureRefresh value) {
        return new FieldsPage(() -> new Fields("reliquary")
                .share("hollow_skull_chance", () -> value.hollow_skull_chance, chance -> value.hollow_skull_chance = (float) chance)
                .wholeAtLeast("hollow_skull_min_level", () -> value.hollow_skull_min_level,
                        level -> value.hollow_skull_min_level = level, 0)
                .share("sapphire_chance", () -> value.sapphire_chance, chance -> value.sapphire_chance = (float) chance)
                .wholeAtLeast("sapphire_min_level", () -> value.sapphire_min_level, level -> value.sapphire_min_level = level, 0)
                .share("garnet_chance", () -> value.garnet_chance, chance -> value.garnet_chance = (float) chance)
                .wholeAtLeast("garnet_min_level", () -> value.garnet_min_level, level -> value.garnet_min_level = level, 0)
                .share("amethyst_chance", () -> value.amethyst_chance, chance -> value.amethyst_chance = (float) chance)
                .wholeAtLeast("amethyst_min_level", () -> value.amethyst_min_level, level -> value.amethyst_min_level = level, 0)
                .build());
    }

    private static Page spawnRule(GlobalData.SpawnRule value) {
        Part<DifficultyPlusData.TargetFilter> targets = Part.of(value.targets, DifficultyPlusData.TargetFilter::new,
                fresh -> value.targets = fresh);
        return new FieldsPage(() -> targets(new Fields("spawn_rule"), targets)
                .wholeAtLeast("min_level", () -> value.min_level, level -> value.min_level = level, 0)
                .wholeAtLeast("max_level", () -> value.max_level, level -> value.max_level = level, 0)
                .toggle("allow_outside_zones", () -> value.allow_outside_zones, on -> value.allow_outside_zones = on)
                .build(), () -> SettingsWords.spawnRule(value));
    }

    private static Page difficultyTypes(Config config) {
        return new ListPage<>(() -> config.difficulty_types, types -> config.difficulty_types = types,
                Config.DifficultyType::new, false, SettingsWords::typeName, SettingsWords::typeRow,
                type -> new ItemStack(Items.SKELETON_SKULL), type -> difficultyType(type, config));
    }

    private static Page difficultyType(Config.DifficultyType type, Config config) {
        DifficultyPlusData ours = ((ConfigAccess.Type) (Object) type).difficultyplus$data();
        return new FieldsPage(() -> new Fields("type")
                .requiredText("name", () -> type.name, name -> type.name = name)
                .pick("parent", () -> type.parent, parent -> type.parent = parent,
                        () -> SettingsOptions.difficulties(config).stream()
                                .filter(option -> !option.value().equals(type.name)).toList(),
                        SettingsOptions::difficultyName, Accepts.EXACT)
                .list("entities", modifiers(() -> type.entities, entities -> type.entities = entities, StatUse.MOB_LEVEL))
                .list("mob_resistances", new ListPage<>(() -> ours.mob_resistances, list -> ours.mob_resistances = list,
                        DifficultyPlusData.ResistanceEntry::new, false, SettingsWords::resistanceName,
                        SettingsWords::resistance, entry -> ItemStack.EMPTY, entry -> resistance(entry, true)))
                .list("player_resistances", new ListPage<>(() -> ours.player_resistances, list -> ours.player_resistances = list,
                        DifficultyPlusData.ResistanceEntry::new, false, SettingsWords::resistanceName,
                        SettingsWords::resistance, entry -> ItemStack.EMPTY, entry -> resistance(entry, false)))
                .list("zone_effects", new ListPage<>(() -> ours.zone_effects, list -> ours.zone_effects = list,
                        DifficultyPlusData.ZoneEffectEntry::new, false, SettingsWords::effectName, SettingsWords::effect,
                        entry -> ItemStack.EMPTY, SettingsPages::effect))
                .maybeToggle("allow_loot_scaling", () -> type.allow_loot_scaling, on -> type.allow_loot_scaling = on)
                .text("label", () -> ours.label, label -> ours.label = label)
                .text("translation_code", () -> type.translation_code, code -> type.translation_code = code)
                .build(), () -> SettingsWords.type(type));
    }

    private static Page modifier(Config.EntityModifier value, StatUse use) {
        Part<Config.EntityModifier.Filters> filters = Part.of(value.entity_matches, Config.EntityModifier.Filters::new,
                matches -> value.entity_matches = matches);
        Part<Config.SpawnerModifier> spawners = Part.of(value.spawners, Config.SpawnerModifier::new, part -> value.spawners = part);
        return new FieldsPage(() -> {
            Fields fields = new Fields("modifier").choice("attitude", List.of(Config.EntityModifier.Filters.Attitude.values()),
                        () -> Objects.requireNonNullElse(filters.read().attitude, Config.EntityModifier.Filters.Attitude.ANY),
                        attitude -> filters.write().attitude = attitude)
                .match("type", () -> filters.read().type, type -> filters.write().type = Objects.requireNonNullElse(type, ""),
                        SettingsOptions::entities, SettingsOptions::entityName, Accepts.PATTERNS)
                .list("attributes", attributes(() -> value.attributes, attributes -> value.attributes = attributes, use));
            if (use == StatUse.MOB_LEVEL) {
                fields.decimal("experience_multiplier", () -> value.experience_multiplier,
                                multiplier -> value.experience_multiplier = (float) multiplier)
                        .link("spawners", () -> SettingsWords.spawners(spawners.read()), () -> spawners(spawners));
            }
            return fields.build();
        }, () -> SettingsWords.modifier(value, use));
    }

    private static Page spawners(Part<Config.SpawnerModifier> part) {
        return new FieldsPage(() -> new Fields("spawners")
                .decimal("spawn_count_multiplier", () -> part.read().spawn_count_multiplier,
                        value -> part.write().spawn_count_multiplier = (float) value)
                .decimal("max_nearby_entities_multiplier", () -> part.read().max_nearby_entities_multiplier,
                        value -> part.write().max_nearby_entities_multiplier = (float) value)
                .decimal("spawn_range_multiplier", () -> part.read().spawn_range_multiplier,
                        value -> part.write().spawn_range_multiplier = (float) value)
                .decimal("min_spawn_delay_multiplier", () -> part.read().min_spawn_delay_multiplier,
                        value -> part.write().min_spawn_delay_multiplier = (float) value)
                .decimal("max_spawn_delay_multiplier", () -> part.read().max_spawn_delay_multiplier,
                        value -> part.write().max_spawn_delay_multiplier = (float) value)
                .decimal("required_player_range_multiplier", () -> part.read().required_player_range_multiplier,
                        value -> part.write().required_player_range_multiplier = (float) value)
                .build(), () -> SettingsWords.spawners(part.read()));
    }

    private static ListPage<Config.AttributeModifier> attributes(Supplier<List<Config.AttributeModifier>> get,
                                                                 Consumer<List<Config.AttributeModifier>> set, StatUse use) {
        return new ListPage<>(get, set, Config.AttributeModifier::new, false, modifier -> SettingsWords.attributeName(modifier, use),
                modifier -> SettingsWords.attribute(modifier, use), modifier -> ItemStack.EMPTY, modifier -> attribute(modifier, use));
    }

    private static Page attribute(Config.AttributeModifier value, StatUse use) {
        return new FieldsPage(() -> amount(new Fields("attribute")
                .pick("attribute", () -> value.attribute, attribute -> value.attribute = attribute, use.options(),
                        use::name, use.accepts())
                .choice("operation", List.of(Config.Operation.values()), () -> value.operation, operation -> value.operation = operation)
                .tips(use.tips()), value)
                .tips("attribute")
                .decimal("randomness", () -> value.randomness, amount -> value.randomness = (float) amount)
                .decimal("offset", () -> value.offset, amount -> value.offset = (float) amount)
                .build(), () -> SettingsWords.attribute(value, use));
    }

    private static Fields amount(Fields fields, Config.AttributeModifier value) {
        return fields.decimal("value", () -> value.value, amount -> value.value = (float) amount);
    }

    private static Page resistance(DifficultyPlusData.ResistanceEntry value, boolean mobs) {
        Part<DifficultyPlusData.TargetFilter> targets = Part.of(value.targets, DifficultyPlusData.TargetFilter::new,
                fresh -> value.targets = fresh);
        return new FieldsPage(() -> {
            Fields fields = new Fields("resistance")
                    .pick("damage_type", () -> value.damage_type, type -> value.damage_type = type, SettingsOptions::damageTypes,
                            type -> SettingsOptions.damageName(type, null), Accepts.EXACT)
                    .pick("damage_tag", () -> value.damage_tag, tag -> value.damage_tag = tag, SettingsOptions::damageTags,
                            tag -> SettingsOptions.damageName(null, tag), Accepts.EXACT)
                    .decimal("percent", () -> value.percent, percent -> value.percent = (float) percent)
                    .decimal("flat", () -> value.flat, flat -> value.flat = (float) flat)
                    .wholeAtLeast("min_level", () -> value.min_level, level -> value.min_level = level, 0)
                    .wholeAtLeast("max_level", () -> value.max_level, level -> value.max_level = level, 0);
            if (mobs) {
                fields.choice("scope", List.of(DifficultyPlusData.ResistanceEntry.Scope.values()),
                        () -> Objects.requireNonNullElse(value.scope, DifficultyPlusData.ResistanceEntry.Scope.FROZEN),
                        scope -> value.scope = scope);
            }
            return (mobs || !SettingsWords.everyone(targets.read()) ? targets(fields, targets) : fields)
                    .text("display_text", () -> value.display_text, text -> value.display_text = text)
                    .text("display_key", () -> value.display_key, key -> value.display_key = key)
                    .build();
        }, () -> SettingsWords.resistance(value));
    }

    private static Page effect(DifficultyPlusData.ZoneEffectEntry value) {
        return new FieldsPage(() -> {
            Fields fields = new Fields("effect").pick("effect_type", () -> value.type, type -> value.type = type,
                    SettingsOptions::zoneEffects, SettingsOptions::zoneEffectName, Accepts.EXACT);
            effectFields(fields, value);
            fields.wholeAtLeast("min_level", () -> value.min_level, level -> value.min_level = level, 0)
                    .wholeAtLeast("max_level", () -> value.max_level, level -> value.max_level = level, 0)
                    .toggle("mobs_too", () -> value.targets != null,
                            on -> value.targets = on ? new DifficultyPlusData.TargetFilter() : null);
            return value.targets == null ? fields.build()
                    : targets(fields, Part.of(value.targets, DifficultyPlusData.TargetFilter::new,
                            fresh -> value.targets = fresh)).build();
        }, () -> SettingsWords.effect(value));
    }

    private static void effectFields(Fields fields, DifficultyPlusData.ZoneEffectEntry value) {
        String type = Objects.requireNonNullElse(value.type, "");
        if (type.equals(BuiltInEffects.ATTRIBUTE.toString())) {
            fields.pick("attribute", () -> value.attribute, attribute -> value.attribute = attribute, SettingsOptions::attributes,
                            SettingsOptions::attributeName, Accepts.EXACT)
                    .choice("operation", List.of(AttributeModifier.Operation.values()),
                            () -> AttributeEffect.operation(value.operation), operation -> value.operation = operation.name())
                    .maybeDecimal("value", () -> value.value, amount -> value.value = amount);
        } else if (type.equals(BuiltInEffects.STATUS_EFFECT.toString())) {
            fields.pick("effect", () -> value.effect, effect -> value.effect = effect, SettingsOptions::effects,
                            SettingsOptions::effectName, Accepts.EXACT)
                    .maybeWhole("amplifier", () -> value.amplifier, amplifier -> value.amplifier = amplifier)
                    .toggle("linger", () -> value.linger, on -> value.linger = on)
                    .wholeAtLeast("duration", () -> value.duration, ticks -> value.duration = ticks, 0);
        } else if (type.equals(BuiltInEffects.DAMAGE_OVER_TIME.toString())) {
            fields.pick("damage_type", () -> value.damage_type, damage -> value.damage_type = damage, SettingsOptions::damageTypes,
                            damage -> SettingsOptions.damageName(damage, null), Accepts.EXACT)
                    .maybeDecimal("amount", () -> value.amount == null ? null : value.amount.doubleValue(),
                            amount -> value.amount = amount == null ? null : amount.floatValue())
                    .wholeAtLeast("interval", () -> value.interval, ticks -> value.interval = ticks, 0);
        }
    }

    private static Page dimensions(Config config) {
        return new ListPage<>(() -> config.dimensions == null ? List.of() : Arrays.asList(config.dimensions),
                dimensions -> config.dimensions = dimensions.toArray(Config.Dimension[]::new), Config.Dimension::new, true,
                SettingsWords::dimensionName, SettingsWords::dimensionRow, dimension -> new ItemStack(Items.ENDER_PEARL),
                dimension -> dimension(dimension, config));
    }

    private static Fields reference(Fields fields, Part<Config.DifficultyReference> part, Config config) {
        return fields.pick("difficulty", () -> part.read().name, name -> part.write().name = name,
                        () -> SettingsOptions.difficulties(config), SettingsOptions::difficultyName, Accepts.EXACT)
                .wholeAtLeast("level", () -> part.read().level, level -> part.write().level = level, 0)
                .maybeWhole("entity_level", () -> part.read().entity_level, level -> part.write().entity_level = level)
                .maybeWhole("reward_level", () -> part.read().reward_level, level -> part.write().reward_level = level);
    }

    private static Page dimension(Config.Dimension value, Config config) {
        Part<Config.Dimension.Filters> filters = Part.of(value.world_matches, Config.Dimension.Filters::new,
                matches -> value.world_matches = matches);
        Part<Config.DifficultyReference> difficulty = Part.of(value.difficulty, Config.DifficultyReference::new,
                reference -> value.difficulty = reference);
        DimensionData data = ConfigBridge.forDimension(value);
        DistanceScaling distance = data.distance_scaling == null
                ? data.distance_scaling = new DistanceScaling() : data.distance_scaling;
        return new FieldsPage(() -> {
            Fields fields = new Fields("dimension")
                    .match("dimension", () -> filters.read().dimension, dimension -> filters.write().dimension = dimension,
                            SettingsOptions::dimensions, LootText::placeName, Accepts.REGEX)
                    .list("zones", new ListPage<>(() -> value.zones, zones -> value.zones = zones, Config.Zone::new, true,
                            zone -> SettingsWords.place(zone.zone_matches), SettingsWords::zoneRow,
                            zone -> SettingsWords.placeIcon(zone.zone_matches), zone -> zone(zone, config)));
            return reference(fields, difficulty, config)
                    .link("distance_scaling", () -> SettingsWords.distance(distance, false), () -> distance(distance, false))
                    .list("zone_specifiers", new ListPage<>(() -> value.zone_specifiers, zones -> value.zone_specifiers = zones,
                            Config.Zone.TypeOverride::new, true, zone -> SettingsWords.place(zone.zone_matches),
                            SettingsWords::override, zone -> SettingsWords.placeIcon(zone.zone_matches), zone -> override(zone, config)))
                    .list("matchers", new ListPage<>(() -> value.entities, entities -> value.entities = entities,
                            Config.EntityMatcher::new, true, SettingsWords::matcherName, SettingsWords::matcher,
                            matcher -> ItemStack.EMPTY, matcher -> matcher(matcher, config)))
                    .maybeWhole("biome_fill_budget", () -> data.biome_fill_budget, budget -> data.biome_fill_budget = budget)
                    .build();
        }, () -> SettingsWords.dimension(value));
    }

    private static Fields places(Fields fields, Part<Config.Zone.Filters> filters) {
        return fields.match("structure", () -> filters.read().structure, structure -> filters.write().structure = structure,
                        SettingsOptions::structures, LootText::placeName, Accepts.PATTERNS)
                .match("biome", () -> filters.read().biome, biome -> filters.write().biome = biome, SettingsOptions::biomes,
                        SettingsOptions::biomeName, Accepts.PATTERNS);
    }

    private static Page zone(Config.Zone value, Config config) {
        Part<Config.Zone.Filters> filters = Part.of(value.zone_matches, Config.Zone.Filters::new,
                matches -> value.zone_matches = matches);
        Part<Config.DifficultyReference> difficulty = Part.of(value.difficulty, Config.DifficultyReference::new,
                reference -> value.difficulty = reference);
        ZoneData data = ((ConfigAccess.Zone) (Object) value).difficultyplus$zone();
        ZoneData.LevelRange range = data.level_range == null ? data.level_range = new ZoneData.LevelRange() : data.level_range;
        DistanceScaling distance = data.distance_scaling == null
                ? data.distance_scaling = new DistanceScaling() : data.distance_scaling;
        return new FieldsPage(() -> reference(places(new Fields("zone"), filters), difficulty, config)
                .link("level_range", () -> SettingsWords.levelRange(range, difficulty.read().level),
                        () -> levelRange(range, () -> difficulty.read().level))
                .link("distance_scaling", () -> SettingsWords.distance(distance, true), () -> distance(distance, true))
                .build(), () -> SettingsWords.zone(value));
    }

    private static Page override(Config.Zone.TypeOverride value, Config config) {
        Part<Config.Zone.Filters> filters = Part.of(value.zone_matches, Config.Zone.Filters::new,
                matches -> value.zone_matches = matches);
        return new FieldsPage(() -> places(new Fields("override"), filters)
                .pick("difficulty", () -> value.difficulty_name, name -> value.difficulty_name = name,
                        () -> SettingsOptions.difficulties(config), SettingsOptions::difficultyName, Accepts.EXACT)
                .build(), () -> SettingsWords.override(value));
    }

    private static Page matcher(Config.EntityMatcher value, Config config) {
        Part<Config.DifficultyReference> difficulty = Part.of(value.difficulty, Config.DifficultyReference::new,
                reference -> value.difficulty = reference);
        ZoneData data = ((ConfigAccess.Entity) (Object) value).difficultyplus$entity();
        ZoneData.LevelRange range = data.level_range == null ? data.level_range = new ZoneData.LevelRange() : data.level_range;
        return new FieldsPage(() -> reference(new Fields("matcher")
                .pick("type", () -> value.entity_type, type -> value.entity_type = type, SettingsOptions::entities,
                        SettingsOptions::entityName, Accepts.PATTERNS)
                .pick("loot_table", () -> value.loot_table, table -> value.loot_table = table, SettingsOptions::lootTables,
                        LootText::placeName, Accepts.LOOT_TABLE), difficulty, config)
                .link("level_range", () -> SettingsWords.levelRange(range, difficulty.read().level),
                        () -> levelRange(range, () -> difficulty.read().level))
                .build(), () -> SettingsWords.matcher(value));
    }

    private static Page levelRange(ZoneData.LevelRange value, IntSupplier level) {
        return new FieldsPage(() -> new Fields("level_range")
                .choice("range_mode", List.of(ZoneData.LevelRange.Mode.values()),
                        () -> Objects.requireNonNullElse(value.mode, ZoneData.LevelRange.Mode.RELATIVE), mode -> value.mode = mode)
                .whole("min", () -> value.min, min -> value.min = min)
                .whole("max", () -> value.max, max -> value.max = max)
                .maybeWhole("floor", () -> value.floor, floor -> value.floor = floor)
                .maybeWhole("ceiling", () -> value.ceiling, ceiling -> value.ceiling = ceiling)
                .wholeAtLeast("region_size", () -> value.region_size, size -> value.region_size = size, 1)
                .toggle("biome_fill", () -> value.biome_fill, on -> value.biome_fill = on)
                .wholeAtLeast("biome_fill_cap", () -> value.biome_fill_cap, cap -> value.biome_fill_cap = cap, 1)
                .maybeDecimal("bias_scale", () -> value.bias_scale, scale -> value.bias_scale = scale)
                .build(), () -> SettingsWords.levelRange(value, level.getAsInt()));
    }

    private static Page distance(DistanceScaling value, boolean zone) {
        return new FieldsPage(() -> {
            Fields fields = new Fields("distance").toggle("enabled", () -> value.enabled, on -> value.enabled = on);
            if (zone) {
                fields.toggle("override", () -> value.override, on -> value.override = on);
            } else {
                fields.toggle("scale_fallback", () -> value.scale_fallback, on -> value.scale_fallback = on);
            }
            return fields.whole("add_level", () -> value.add_level, levels -> value.add_level = levels)
                    .wholeAtLeast("per_blocks", () -> value.per_blocks, blocks -> value.per_blocks = blocks, 1)
                    .wholeAtLeast("grace_radius", () -> value.grace_radius, radius -> value.grace_radius = radius, 0)
                    .wholeAtLeast("max_add", () -> value.max_add, levels -> value.max_add = levels, 0)
                    .build();
        }, () -> SettingsWords.distance(value, zone));
    }

    private static Page lootScaling(Config config) {
        Config.Rewards value = config.loot_scaling == null ? config.loot_scaling = new Config.Rewards() : config.loot_scaling;
        Config.Rewards.SmithingUpgrade upgrade = value.smithing_upgrade == null
                ? value.smithing_upgrade = new Config.Rewards.SmithingUpgrade() : value.smithing_upgrade;
        return new FieldsPage(() -> new Fields("loot_scaling")
                .list("armor", itemModifiers(() -> value.armor, items -> value.armor = items))
                .list("weapons", itemModifiers(() -> value.weapons, items -> value.weapons = items))
                .link("smithing_upgrade", () -> SettingsWords.onOff(upgrade.enabled), () -> smithing(upgrade))
                .build());
    }

    private static ListPage<Config.ItemModifier> itemModifiers(Supplier<List<Config.ItemModifier>> get,
                                                               Consumer<List<Config.ItemModifier>> set) {
        return new ListPage<>(get, set, Config.ItemModifier::new, false, SettingsWords::itemName, SettingsWords::item,
                SettingsWords::itemIcon, SettingsPages::itemModifier);
    }

    private static Page itemModifier(Config.ItemModifier value) {
        Part<Config.ItemModifier.Filters> filters = Part.of(value.item_matches, Config.ItemModifier.Filters::new,
                matches -> value.item_matches = matches);
        return new FieldsPage(() -> new Fields("item_modifier")
                .match("item", () -> filters.read().id, id -> filters.write().id = Objects.requireNonNullElse(id, ""),
                        SettingsOptions::items, LootText::itemName, Accepts.PATTERNS)
                .text("loot_table_regex", () -> filters.read().loot_table_regex,
                        regex -> filters.write().loot_table_regex = Objects.requireNonNullElse(regex, ""))
                .text("rarity_regex", () -> filters.read().rarity_regex,
                        regex -> filters.write().rarity_regex = Objects.requireNonNullElse(regex, ""))
                .list("attributes", attributes(() -> value.attributes, attributes -> value.attributes = attributes, StatUse.ITEM))
                .build(), () -> SettingsWords.item(value));
    }

    private static Page smithing(Config.Rewards.SmithingUpgrade value) {
        return new FieldsPage(() -> new Fields("smithing")
                .toggle("enabled", () -> value.enabled, on -> value.enabled = on)
                .whole("add_upon_upgrade", () -> value.add_upon_upgrade, levels -> value.add_upon_upgrade = levels)
                .decimal("multiply_upon_upgrade", () -> value.multiply_upon_upgrade,
                        multiplier -> value.multiply_upon_upgrade = (float) multiplier)
                .build());
    }

    private static Page map(ClientData client) {
        return new FieldsPage(() -> new Fields("map")
                .toggle("show_overlay", () -> client.show_overlay, on -> client.show_overlay = on)
                .toggle("minimap_overlay", () -> client.minimap_overlay, on -> client.minimap_overlay = on)
                .toggle("world_map_overlay", () -> client.world_map_overlay, on -> client.world_map_overlay = on)
                .choice("minimap_style", List.of(ClientData.OverlayStyle.values()), client::minimapStyle,
                        style -> client.minimap_style = style)
                .choice("world_map_style", List.of(ClientData.OverlayStyle.values()), client::worldMapStyle,
                        style -> client.world_map_style = style)
                .choice("colour_mode", List.of(ClientData.ColourMode.values()), client::colourMode, mode -> {
                    client.colour_mode = mode;
                    client.colour_by_level = mode == ClientData.ColourMode.LEVEL;
                })
                .list("level_colours", new ListPage<>(() -> client.level_colours, stops -> client.level_colours = stops,
                        LevelColours.Stop::new, false, SettingsWords::stopName, SettingsWords::stop, stop -> ItemStack.EMPTY,
                        SettingsPages::levelStop))
                .share("overlay_opacity", () -> client.overlay_opacity, opacity -> client.overlay_opacity = (float) opacity)
                .share("border_opacity", () -> client.border_opacity, opacity -> client.border_opacity = (float) opacity)
                .share("step_opacity", () -> client.step_opacity, opacity -> client.step_opacity = (float) opacity)
                .share("wash_opacity", () -> client.wash_opacity, opacity -> client.wash_opacity = (float) opacity)
                .share("full_style_opacity", () -> client.opacity, opacity -> client.opacity = (float) opacity)
                .toggle("smooth_borders", () -> client.smooth_borders, on -> client.smooth_borders = on)
                .whole("smoothing", () -> client.smoothing, strength -> client.smoothing = strength, 0, ZoneColours.MAX_SMOOTHING)
                .toggle("show_tooltips", () -> client.show_tooltips, on -> client.show_tooltips = on)
                .toggle("show_resistances", () -> client.show_resistances, on -> client.show_resistances = on)
                .toggle("persist", () -> client.persist, on -> client.persist = on)
                .wholeAtLeast("relative_cleared_gap", () -> client.relative_cleared_gap, gap -> client.relative_cleared_gap = gap, 0)
                .whole("relative_safe_gap", () -> client.relative_safe_gap, gap -> client.relative_safe_gap = gap)
                .whole("relative_warn_gap", () -> client.relative_warn_gap, gap -> client.relative_warn_gap = gap)
                .whole("relative_danger_gap", () -> client.relative_danger_gap, gap -> client.relative_danger_gap = gap)
                .build());
    }

    private static Page levelStop(LevelColours.Stop value) {
        return new FieldsPage(() -> new Fields("level_stop")
                .wholeAtLeast("level", () -> value.level, level -> value.level = level, 0)
                .colour("colour", () -> value.colour, colour -> value.colour = colour)
                .build(), () -> SettingsWords.stopName(value));
    }

    private static List<Setting> lootRules() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.getConnection() == null) {
            return note("config.join_world");
        }
        if (!ClientLoot.serverHasEditor()) {
            return note("config.no_server");
        }
        if (!client.player.hasPermissions(Commands.LEVEL_GAMEMASTERS)) {
            return note("config.need_operator");
        }
        return List.of(new Setting.Note(LootText.t("config.editor"), SettingsText.t("loot_rules.hint"),
                new EditorRow.RowButton(LootText.t("config.open"), () -> client.setScreen(new LootHomeScreen(client.screen)))));
    }

    private static List<Setting> note(String key) {
        return List.of(new Setting.Note(LootText.t(key), Component.empty(), null));
    }
}
