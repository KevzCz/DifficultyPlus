package net.pixeldreamstudios.difficultyplus.loot.editor;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.storage.loot.LootTable;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;
import net.pixeldreamstudios.difficultyplus.api.DifficultyPlusAPI;
import net.pixeldreamstudios.difficultyplus.internal.structure.StructureTargeting;
import net.pixeldreamstudios.difficultyplus.loot.LootRule;
import net.pixeldreamstudios.difficultyplus.loot.LootRules;
import net.pixeldreamstudios.difficultyplus.loot.NamedRule;
import net.pixeldreamstudios.difficultyplus.loot.Patterns;
import net.pixeldreamstudios.difficultyplus.loot.TableNesting;
import net.pixeldreamstudios.difficultyplus.network.DPNetwork;
import net.pixeldreamstudios.difficultyplus.network.EditorHerePayload;
import net.pixeldreamstudios.difficultyplus.network.EditorIndexPayload;
import net.pixeldreamstudios.difficultyplus.network.EditorNoticePayload;
import net.pixeldreamstudios.difficultyplus.network.EditorRequestPayload;
import net.pixeldreamstudios.difficultyplus.network.RemoveRulePayload;
import net.pixeldreamstudios.difficultyplus.network.SaveRulePayload;
import net.pixeldreamstudios.difficultyplus.network.StructureLootPayload;
import net.pixeldreamstudios.difficultyplus.network.TableContentsPayload;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public final class RuleEditorServer {

    private static final int INDEX_PAGE = 4000;
    private static final String NOTICE = "gui.difficultyplus.loot.notice.";

    private RuleEditorServer() {}

    public static void answer(ServerPlayer player, EditorRequestPayload request) {
        if (!mayEdit(player)) {
            return;
        }
        switch (request.query()) {
            case HERE -> here(player);
            case INDEX -> index(player);
            case STRUCTURE -> structure(player, request.subject());
            case TABLE -> table(player, request.subject());
        }
    }

    public static void save(ServerPlayer player, SaveRulePayload payload) {
        if (!mayEdit(player)) {
            return;
        }
        NamedRule named = payload.rule();
        String problem = problemWith(named.rule());
        if (problem != null) {
            notice(player, false, problem);
        } else if (LootRules.save(named.id(), named.rule())) {
            DPNetwork.sendLootRules(player.server);
            notice(player, true, "saved");
        } else {
            notice(player, false, "not_saved");
        }
    }

    public static void remove(ServerPlayer player, RemoveRulePayload payload) {
        if (!mayEdit(player)) {
            return;
        }
        boolean removed = LootRules.remove(payload.rule());
        if (removed) {
            DPNetwork.sendLootRules(player.server);
        }
        notice(player, removed, removed ? "removed" : "not_removed");
    }

    private static boolean mayEdit(ServerPlayer player) {
        if (DifficultyPlus.mayEdit(player)) {
            return true;
        }
        notice(player, false, "not_allowed");
        return false;
    }

    private static String problemWith(LootRule rule) {
        boolean readable = Stream.of(rule.items(), rule.lootTables(), rule.structures(), rule.dimensions())
                .flatMap(List::stream).allMatch(Patterns::valid);
        if (!readable) {
            return "unreadable";
        }
        if (!rule.acts()) {
            return "no_effect";
        }
        boolean crossed = rule.hasMinimum() && rule.hasMaximum() && rule.minLevel() > rule.maxLevel();
        return crossed ? "crossed_levels" : null;
    }

    private static void notice(ServerPlayer player, boolean good, String key) {
        DPNetwork.send(player, new EditorNoticePayload(good, Component.translatable(NOTICE + key)));
    }

    private static Registry<Structure> structures(MinecraftServer server) {
        return server.registryAccess().registryOrThrow(Registries.STRUCTURE);
    }

    private static void here(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Optional<StructureStart> start = StructureTargeting.resolve(level, player);
        BlockPos pos = start
                .filter(found -> !found.getBoundingBox().isInside(player.blockPosition()))
                .map(found -> found.getBoundingBox().getCenter())
                .filter(level::isLoaded)
                .orElse(player.blockPosition());
        OptionalInt zone = DifficultyPlusAPI.levelAt(level, pos);
        DPNetwork.send(player, new EditorHerePayload(zone.isPresent() ? Optional.of(zone.getAsInt()) : Optional.empty(),
                level.dimension().location(),
                start.map(found -> structures(player.server).getKey(found.getStructure())),
                PlacedLoot.lookedAt(player)));
    }

    private static void index(ServerPlayer player) {
        MinecraftServer server = player.server;
        List<IndexEntry> entries = new ArrayList<>();
        structures(server).keySet().forEach(id -> entries.add(entry(IndexKind.STRUCTURE, id)));
        structures(server).getTagNames().forEach(tag -> entries.add(entry(IndexKind.STRUCTURE_TAG, tag.location())));
        server.levelKeys().forEach(key -> entries.add(entry(IndexKind.DIMENSION, key.location())));
        server.reloadableRegistries().get().registryOrThrow(Registries.LOOT_TABLE).entrySet().forEach(table ->
                entries.add(new IndexEntry(IndexKind.LOOT_TABLE, table.getKey().location(),
                        TableKind.of(table.getValue()))));
        entries.sort(Comparator.comparing(IndexEntry::kind).thenComparing(IndexEntry::id));
        for (int from = 0; from < entries.size(); from += INDEX_PAGE) {
            int to = Math.min(entries.size(), from + INDEX_PAGE);
            DPNetwork.send(player, new EditorIndexPayload(from == 0, to == entries.size(),
                    List.copyOf(entries.subList(from, to))));
        }
    }

    private static IndexEntry entry(IndexKind kind, ResourceLocation id) {
        return new IndexEntry(kind, id, TableKind.OTHER);
    }

    private static void structure(ServerPlayer player, ResourceLocation id) {
        MinecraftServer server = player.server;
        List<FoundTable> placed = StructureTargeting.resolve(player.serverLevel(), player)
                .filter(start -> id.equals(structures(server).getKey(start.getStructure())))
                .map(start -> PlacedLoot.inside(player.serverLevel(), start))
                .orElse(List.of());
        CompletableFuture.supplyAsync(() -> StructureLoot.of(server, id), Util.backgroundExecutor())
                .exceptionally(error -> {
                    DifficultyPlus.LOGGER.warn("Could not look through structure {}", id, error);
                    return List.of();
                })
                .thenAcceptAsync(tables -> {
                    LootFinder finder = new LootFinder(server);
                    finder.include(placed);
                    finder.include(tables);
                    DPNetwork.send(player, new StructureLootPayload(id, finder.found()));
                }, server);
    }

    private static void table(ServerPlayer player, ResourceLocation id) {
        MinecraftServer server = player.server;
        LootTable table = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
        TableContents contents = TableContents.read(server, table);
        DPNetwork.send(player, new TableContentsPayload(id, contents.rows(),
                List.copyOf(TableNesting.containing(server, id)), contents.unread()));
    }
}
