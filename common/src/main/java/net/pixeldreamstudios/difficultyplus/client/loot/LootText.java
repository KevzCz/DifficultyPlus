package net.pixeldreamstudios.difficultyplus.client.loot;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.pixeldreamstudios.difficultyplus.loot.LootRule;
import net.pixeldreamstudios.difficultyplus.loot.OddsPoint;
import net.pixeldreamstudios.difficultyplus.loot.Patterns;
import net.pixeldreamstudios.difficultyplus.loot.Replacement;
import net.pixeldreamstudios.difficultyplus.loot.ReplacementType;
import net.pixeldreamstudios.difficultyplus.loot.RuleAction;
import net.pixeldreamstudios.difficultyplus.loot.RuleOutcome;
import net.pixeldreamstudios.difficultyplus.loot.editor.FoundIn;
import net.pixeldreamstudios.difficultyplus.loot.editor.FoundTable;
import net.pixeldreamstudios.difficultyplus.loot.editor.TableKind;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class LootText {

    public static final String KEY = "gui.difficultyplus.loot.";

    private static final int NAMED = 2;
    private static final float PERCENT = 100.0F;
    private static final float SMALLEST = 0.1F;
    private static final float WHOLE_PERCENT = 10.0F;
    private static final String FOLDER = "/";
    private static final String BLOCK_FOLDER = "blocks/";

    private LootText() {}

    public static MutableComponent t(String key, Object... arguments) {
        return Component.translatable(KEY + key, arguments);
    }

    public static String pretty(ResourceLocation id) {
        String path = id.getPath();
        String[] words = path.substring(path.lastIndexOf(FOLDER) + 1).split("[_.-]+");
        StringBuilder name = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                name.append(name.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return name.isEmpty() ? path : name.toString();
    }

    public static Component itemName(String pattern) {
        ResourceLocation id = ResourceLocation.tryParse(pattern);
        if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
            return new ItemStack(BuiltInRegistries.ITEM.get(id)).getHoverName();
        }
        return pattern.startsWith(Patterns.TAG) ? tagName(pattern.substring(Patterns.TAG.length())) : placeName(pattern);
    }

    public static Component tagName(String tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag);
        return id == null ? Component.literal(tag) : t("any_tagged", pretty(id));
    }

    public static Component placeName(String pattern) {
        if (pattern.equals(Patterns.ANY)) {
            return t("everything");
        }
        if (pattern.startsWith(Patterns.EXCLUDE)) {
            return t("except", placeName(pattern.substring(Patterns.EXCLUDE.length())));
        }
        if (pattern.startsWith(Patterns.REGEX)) {
            return t("named_like", pattern.substring(Patterns.REGEX.length()));
        }
        ResourceLocation id = ResourceLocation.tryParse(
                pattern.startsWith(Patterns.TAG) ? pattern.substring(Patterns.TAG.length()) : pattern);
        if (id == null) {
            return Component.literal(pattern);
        }
        return pattern.startsWith(Patterns.TAG) ? t("group", pretty(id)) : Component.literal(pretty(id));
    }

    public static ItemStack itemIcon(String pattern) {
        ResourceLocation id = ResourceLocation.tryParse(pattern);
        if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
            return new ItemStack(BuiltInRegistries.ITEM.get(id));
        }
        ResourceLocation tag = pattern.startsWith(Patterns.TAG)
                ? ResourceLocation.tryParse(pattern.substring(Patterns.TAG.length())) : null;
        if (tag != null) {
            for (Holder<Item> item : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, tag))) {
                return new ItemStack(item);
            }
        }
        return new ItemStack(Items.NAME_TAG);
    }

    public static ItemStack foundIcon(FoundTable found) {
        boolean mobs = !found.where().isEmpty() && found.where().stream().allMatch(where -> where == FoundIn.MOB);
        return tableIcon(mobs ? TableKind.MOB : TableKind.CHEST, found.table());
    }

    public static ItemStack tableIcon(TableKind kind, ResourceLocation table) {
        return new ItemStack(switch (kind) {
            case CHEST -> Items.CHEST;
            case VAULT -> Items.VAULT;
            case MOB -> Items.ZOMBIE_HEAD;
            case BLOCK -> BuiltInRegistries.ITEM.getOptional(
                    table.withPath(path -> path.substring(path.startsWith(BLOCK_FOLDER) ? BLOCK_FOLDER.length() : 0)))
                    .orElse(Items.IRON_PICKAXE);
            case ARCHAEOLOGY -> Items.BRUSH;
            case FISHING -> Items.FISHING_ROD;
            case OTHER -> Items.BUNDLE;
        });
    }

    public static ItemStack replacementIcon(Replacement replacement) {
        return switch (replacement.type()) {
            case ITEM -> itemIcon(replacement.id().toString());
            case TAG -> itemIcon(Patterns.TAG + replacement.id());
            case LOOT_TABLE -> new ItemStack(Items.CHEST);
        };
    }

    public static Component replacementName(Replacement replacement) {
        Component name = replacementTarget(replacement);
        return replacement.counted() ? t("counted", countText(replacement), name) : name;
    }

    public static Component replacementTarget(Replacement replacement) {
        return switch (replacement.type()) {
            case ITEM -> itemName(replacement.id().toString());
            case TAG -> tagName(replacement.id().toString());
            case LOOT_TABLE -> t("loot_from", pretty(replacement.id()));
        };
    }

    public static Component countText(Replacement replacement) {
        if (!replacement.counted()) {
            return t(replacement.type() == ReplacementType.LOOT_TABLE ? "count_everything" : "count_same");
        }
        return range(Math.max(1, replacement.minCount()), replacement.highest());
    }

    public static Component range(int low, int high) {
        return Component.literal(low >= high ? Integer.toString(low) : low + "\u2013" + high);
    }

    public static String chance(float chance) {
        float percent = chance * PERCENT;
        if (percent > 0 && percent < SMALLEST) {
            return "<" + SMALLEST + "%";
        }
        return percent >= WHOLE_PERCENT ? Math.round(percent) + "%" : String.format(Locale.ROOT, "%.1f%%", percent);
    }

    public static String multiplier(float value) {
        String text = String.format(Locale.ROOT, "%.2f", value);
        return "\u00d7" + text.replaceAll("\\.?0+$", "");
    }

    private static Component names(List<Component> parts, String empty, String last) {
        if (parts.isEmpty()) {
            return t(empty);
        }
        boolean more = parts.size() > NAMED;
        int shown = Math.min(NAMED, parts.size());
        Component text = parts.getFirst();
        for (int index = 1; index < shown; index++) {
            text = t(!more && index == shown - 1 ? last : "list.comma", text, parts.get(index));
        }
        return more ? t("and_more", text, parts.size() - NAMED) : text;
    }

    public static Component list(List<Component> parts) {
        return names(parts, "everything", "list.comma");
    }

    public static Component replacementList(RuleOutcome outcome) {
        return replacements(outcome);
    }

    public static Component items(LootRule rule) {
        return names(rule.items().stream().map(LootText::itemName).toList(), "everything", "list.comma");
    }

    public static Component places(LootRule rule) {
        List<Component> places = new ArrayList<>();
        rule.lootTables().forEach(pattern -> places.add(tableName(pattern)));
        rule.structures().forEach(pattern -> places.add(placeName(pattern)));
        rule.dimensions().forEach(pattern -> places.add(placeName(pattern)));
        return names(places, "everywhere", "list.comma");
    }

    public static Component tableName(String pattern) {
        ResourceLocation id = ResourceLocation.tryParse(pattern);
        boolean plain = id != null && !pattern.startsWith(Patterns.EXCLUDE) && !pattern.startsWith(Patterns.TAG)
                && !pattern.startsWith(Patterns.REGEX) && !pattern.equals(Patterns.ANY);
        return plain ? t("place.table", pretty(id)) : placeName(pattern);
    }

    public static Component limits(LootRule rule) {
        if (rule.everyLevel()) {
            return t("limit.every");
        }
        if (rule.hasMinimum() && rule.hasMaximum()) {
            return t("limit.between", rule.minLevel(), rule.maxLevel());
        }
        if (rule.hasMinimum()) {
            return t("limit.from", rule.minLevel());
        }
        return rule.hasMaximum() ? t("limit.to", rule.maxLevel()) : t("limit.none");
    }

    public static Component outcome(RuleOutcome outcome) {
        Component text = switch (outcome.action()) {
            case REMOVE -> t("outcome.remove");
            case KEEP -> t("outcome.keep");
            case REROLL -> t("outcome.reroll");
            case REPLACE -> outcome.with().isEmpty() ? t("outcome.remove")
                    : t(outcome.all() ? "outcome.replace_all"
                    : outcome.with().size() > 1 ? "outcome.replace_choice" : "outcome.replace_one", replacements(outcome));
        };
        return outcome.chance() >= RuleOutcome.ALWAYS ? text : t("outcome.sometimes", chance(outcome.chance()), text);
    }

    private static Component replacements(RuleOutcome outcome) {
        List<Replacement> with = outcome.with();
        int total = with.stream().mapToInt(Replacement::weight).sum();
        boolean shares = !outcome.all() && with.size() > 1;
        List<Component> parts = with.stream().map(replacement -> shares
                ? t("share", replacementName(replacement), chance(replacement.weight() / (float) total))
                : replacementName(replacement)).toList();
        return names(parts, "everything", outcome.all() ? "list.and" : "list.or");
    }

    public static Component odds(List<OddsPoint> points) {
        MutableComponent text = Component.empty();
        for (int index = 0; index < points.size(); index++) {
            OddsPoint point = points.get(index);
            text.append(index == 0 ? CommonComponents.EMPTY : Component.literal(", "))
                    .append(t("odds_at", multiplier(point.multiplier()), point.level()));
        }
        return text;
    }

    public static List<Component> effects(LootRule rule) {
        List<Component> lines = new ArrayList<>();
        rule.always().ifPresent(always -> lines.add(t("effect.every", outcome(always))));
        if (rule.hasMinimum()) {
            lines.add(t("effect.below", rule.minLevel(), outcome(rule.below())));
        }
        if (rule.hasMaximum()) {
            lines.add(t("effect.above", rule.maxLevel(), outcome(rule.above())));
        }
        if (!rule.odds().isEmpty()) {
            lines.add(t("effect.odds", odds(rule.odds())));
        }
        return lines;
    }

    public static Component brief(LootRule rule) {
        if (rule.everyLevel()) {
            return t("brief.every", outcome(rule.always().orElseThrow()));
        }
        if (rule.hasMinimum() && rule.hasMaximum()) {
            return t("brief.outside", rule.minLevel(), rule.maxLevel());
        }
        if (rule.hasMinimum()) {
            return t("brief.below", rule.minLevel(), outcome(rule.below()));
        }
        if (rule.hasMaximum()) {
            return t("brief.above", rule.maxLevel(), outcome(rule.above()));
        }
        return rule.odds().isEmpty() ? t("limit.none") : t("effect.odds", odds(rule.odds()));
    }

    public static Component when(RuleDraft.When when) {
        return t("when." + when.name().toLowerCase(Locale.ROOT));
    }

    public static Component whenHint(RuleDraft.When when) {
        return t("when." + when.name().toLowerCase(Locale.ROOT) + ".hint");
    }

    public static Component action(RuleAction action) {
        return t("action." + action.getSerializedName());
    }

    public static Component actionHint(RuleAction action) {
        return t("action." + action.getSerializedName() + ".hint");
    }

    public static Component sentence(LootRule rule) {
        MutableComponent text = t("sentence", items(rule), places(rule));
        effects(rule).forEach(line -> text.append(" ").append(line).append("."));
        return text;
    }
}
