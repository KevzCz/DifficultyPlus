package net.pixeldreamstudios.difficultyplus.loot.editor;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;
import net.pixeldreamstudios.difficultyplus.loot.Patterns;
import net.pixeldreamstudios.difficultyplus.mixin.loot.LootTableAccessor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class TableContents {

    private static final int DEEPEST = 8;
    private static final String VANILLA = ResourceLocation.DEFAULT_NAMESPACE + ResourceLocation.NAMESPACE_SEPARATOR;
    private static final String TYPE = "type";
    private static final String NAME = "name";
    private static final String VALUE = "value";
    private static final String WEIGHT = "weight";
    private static final String ENTRIES = "entries";
    private static final String CHILDREN = "children";
    private static final String POOLS = "pools";
    private static final String ROLLS = "rolls";
    private static final String EXPAND = "expand";
    private static final String FUNCTIONS = "functions";
    private static final String FUNCTION = "function";
    private static final String SET_COUNT = "set_count";
    private static final String COUNT = "count";
    private static final String ADD = "add";
    private static final String CONDITIONS = "conditions";
    private static final String CONDITION = "condition";
    private static final String RANDOM_CHANCE = "random_chance";
    private static final String ENCHANTED_CHANCE = "random_chance_with_enchanted_bonus";
    private static final String CHANCE = "chance";
    private static final String UNENCHANTED_CHANCE = "unenchanted_chance";
    private static final String ALTERNATIVES = "alternatives";
    private static final String SEQUENCE = "sequence";
    private static final String GROUP = "group";
    private static final String TAG = "tag";
    private static final String LOOT_TABLE = "loot_table";

    private final MinecraftServer server;
    private final DynamicOps<JsonElement> ops;
    private final Map<ResourceLocation, Tally> rows = new TreeMap<>();
    private final Deque<String> path = new ArrayDeque<>();
    private int unread;

    private TableContents(MinecraftServer server) {
        this.server = server;
        this.ops = RegistryOps.create(JsonOps.INSTANCE, server.reloadableRegistries().get());
    }

    private record Choice(JsonObject entry, double weight, double chance) {}

    private static final class Tally {
        private double missing = 1;
        private double low = Double.MAX_VALUE;
        private double high;
        private String via;
    }

    public static TableContents read(MinecraftServer server, LootTable table) {
        TableContents contents = new TableContents(server);
        contents.table(table, 1);
        return contents;
    }

    public int unread() {
        return unread;
    }

    public List<TableRow> rows() {
        List<TableRow> result = new ArrayList<>();
        rows.forEach((item, tally) -> result.add(new TableRow(item, (float) (1 - tally.missing),
                (int) Math.round(tally.low), (int) Math.round(tally.high), tally.via)));
        result.sort(Comparator.comparingDouble(TableRow::chance).reversed().thenComparing(TableRow::item));
        return result;
    }

    private void table(LootTable table, double reach) {
        for (LootPool pool : ((LootTableAccessor) table).difficultyplus$pools()) {
            LootPool.CODEC.encodeStart(ops, pool)
                    .ifSuccess(json -> pool(json.getAsJsonObject(), reach))
                    .ifError(error -> {
                        unread++;
                        DifficultyPlus.LOGGER.debug("Unreadable loot pool: {}", error.message());
                    });
        }
    }

    private void pool(JsonObject pool, double reach) {
        List<Choice> choices = new ArrayList<>();
        collect(array(pool, ENTRIES), GROUP, 1, choices);
        double total = choices.stream().mapToDouble(choice -> choice.weight() * choice.chance()).sum();
        double rolls = Span.read(pool.get(ROLLS), Span.ONE).average();
        double here = reach * chanceOf(pool);
        for (Choice choice : choices) {
            double share = total <= 0 ? 0 : choice.weight() * choice.chance() / total;
            double single = choices.size() == 1 ? choice.chance() : share;
            leaf(choice.entry(), here * (1 - Math.pow(1 - Math.min(1, single), rolls)), countOf(pool, choice.entry()));
        }
    }

    private void collect(JsonArray entries, String mode, double reach, List<Choice> choices) {
        double left = reach;
        for (JsonElement element : entries) {
            JsonObject entry = element.getAsJsonObject();
            double chance = chanceOf(entry);
            String type = shortType(entry, TYPE);
            if (entry.has(CHILDREN)) {
                collect(array(entry, CHILDREN), type, left * chance, choices);
            } else {
                choices.add(new Choice(entry, weightOf(entry), left * chance));
            }
            if (mode.equals(ALTERNATIVES)) {
                left *= 1 - chance;
            } else if (mode.equals(SEQUENCE)) {
                left *= chance;
            }
        }
    }

    private static double weightOf(JsonObject entry) {
        double weight = entry.has(WEIGHT) ? entry.get(WEIGHT).getAsDouble() : 1;
        return spread(entry) ? weight * Math.max(1, itemsIn(entry.get(NAME).getAsString()).size()) : weight;
    }

    private static boolean spread(JsonObject entry) {
        return shortType(entry, TYPE).equals(TAG) && entry.has(EXPAND) && entry.get(EXPAND).getAsBoolean();
    }

    private void leaf(JsonObject entry, double chance, Span count) {
        String type = shortType(entry, TYPE);
        if (type.equals(LOOT_TABLE)) {
            nested(entry.get(VALUE), chance);
        } else if (type.equals(TAG)) {
            String tag = entry.get(NAME).getAsString();
            List<ResourceLocation> items = itemsIn(tag);
            path.push(Patterns.TAG + tag);
            items.forEach(item -> add(item, spread(entry) ? chance / items.size() : chance, count));
            path.pop();
        } else if (entry.has(NAME)) {
            ResourceLocation item = ResourceLocation.tryParse(entry.get(NAME).getAsString());
            if (item != null && BuiltInRegistries.ITEM.containsKey(item)) {
                add(item, chance, count);
            }
        }
    }

    private void nested(JsonElement value, double chance) {
        if (path.size() >= DEEPEST) {
            return;
        }
        if (value.isJsonObject()) {
            array(value.getAsJsonObject(), POOLS).forEach(pool -> pool(pool.getAsJsonObject(), chance));
            return;
        }
        String id = value.getAsString();
        ResourceLocation table = ResourceLocation.tryParse(id);
        if (table == null || path.contains(id)) {
            return;
        }
        path.push(id);
        table(server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, table)), chance);
        path.pop();
    }

    private void add(ResourceLocation item, double chance, Span count) {
        if (BuiltInRegistries.ITEM.get(item) == Items.AIR || chance <= 0) {
            return;
        }
        Tally tally = rows.computeIfAbsent(item, key -> new Tally());
        tally.missing *= 1 - Math.min(1, chance);
        tally.low = Math.min(tally.low, Math.max(1, count.low()));
        tally.high = Math.max(tally.high, Math.max(1, count.high()));
        if (tally.via == null || path.isEmpty()) {
            tally.via = path.isEmpty() ? TableRow.DIRECT : path.peek();
        }
    }

    private static List<ResourceLocation> itemsIn(String tag) {
        List<ResourceLocation> items = new ArrayList<>();
        ResourceLocation id = ResourceLocation.tryParse(tag);
        if (id != null) {
            BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, id))
                    .forEach(holder -> holder.unwrapKey().map(ResourceKey::location).ifPresent(items::add));
        }
        return items;
    }

    private static Span countOf(JsonObject... holders) {
        Span count = Span.ONE;
        for (JsonObject holder : holders) {
            for (JsonElement element : array(holder, FUNCTIONS)) {
                JsonObject function = element.getAsJsonObject();
                if (shortType(function, FUNCTION).equals(SET_COUNT)) {
                    Span set = Span.read(function.get(COUNT), Span.ONE);
                    count = function.has(ADD) && function.get(ADD).getAsBoolean() ? count.plus(set) : set;
                }
            }
        }
        return count;
    }

    private static double chanceOf(JsonObject holder) {
        double chance = 1;
        for (JsonElement element : array(holder, CONDITIONS)) {
            JsonObject condition = element.getAsJsonObject();
            String type = shortType(condition, CONDITION);
            if (type.equals(RANDOM_CHANCE)) {
                chance *= Span.read(condition.get(CHANCE), Span.ONE).average();
            } else if (type.equals(ENCHANTED_CHANCE)) {
                chance *= Span.read(condition.get(UNENCHANTED_CHANCE), Span.ONE).average();
            }
        }
        return Math.max(0, Math.min(1, chance));
    }

    private static String shortType(JsonObject holder, String key) {
        if (!holder.has(key)) {
            return "";
        }
        String type = holder.get(key).getAsString();
        return type.startsWith(VANILLA) ? type.substring(VANILLA.length()) : type;
    }

    private static JsonArray array(JsonObject holder, String key) {
        return holder.has(key) && holder.get(key).isJsonArray() ? holder.getAsJsonArray(key) : new JsonArray();
    }
}
