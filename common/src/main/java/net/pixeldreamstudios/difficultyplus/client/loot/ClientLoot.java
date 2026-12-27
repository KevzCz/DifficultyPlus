package net.pixeldreamstudios.difficultyplus.client.loot;

import net.pixeldreamstudios.difficultyplus.client.gui.EditorScreen;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.pixeldreamstudios.difficultyplus.loot.ActiveRule;
import net.pixeldreamstudios.difficultyplus.loot.LootRule;
import net.pixeldreamstudios.difficultyplus.loot.NamedRule;
import net.pixeldreamstudios.difficultyplus.loot.RuleSheet;
import net.pixeldreamstudios.difficultyplus.loot.editor.EditorQuery;
import net.pixeldreamstudios.difficultyplus.loot.editor.FoundTable;
import net.pixeldreamstudios.difficultyplus.loot.editor.IndexEntry;
import net.pixeldreamstudios.difficultyplus.loot.editor.IndexKind;
import net.pixeldreamstudios.difficultyplus.network.EditorHerePayload;
import net.pixeldreamstudios.difficultyplus.network.EditorIndexPayload;
import net.pixeldreamstudios.difficultyplus.network.EditorNoticePayload;
import net.pixeldreamstudios.difficultyplus.network.EditorRequestPayload;
import net.pixeldreamstudios.difficultyplus.network.LootRulesPayload;
import net.pixeldreamstudios.difficultyplus.network.OpenEditorPayload;
import net.pixeldreamstudios.difficultyplus.network.RemoveRulePayload;
import net.pixeldreamstudios.difficultyplus.network.SaveRulePayload;
import net.pixeldreamstudios.difficultyplus.network.StructureLootPayload;
import net.pixeldreamstudios.difficultyplus.network.TableContentsPayload;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class ClientLoot {

    private static final ResourceLocation NO_SUBJECT = ResourceLocation.withDefaultNamespace("empty");

    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();

    private static volatile List<ClientRule> rules = List.of();
    private static volatile boolean joined;
    private static final List<IndexEntry> INDEX = new ArrayList<>();
    private static final Map<ResourceLocation, List<FoundTable>> STRUCTURES = new HashMap<>();
    private static final Map<ResourceLocation, TableContentsPayload> TABLES = new HashMap<>();
    private static boolean indexAsked;
    private static boolean indexComplete;
    private static EditorHerePayload here;
    private static int revision;

    private ClientLoot() {}

    public record ClientRule(RuleSheet sheet, ActiveRule active) {

        public NamedRule named() {
            return sheet.rule();
        }

        public LootRule rule() {
            return sheet.rule().rule();
        }

        public boolean reaches(ResourceLocation table) {
            return active.anyTable() || active.matchesTable(table) || sheet.reachedFrom().contains(table);
        }
    }

    public static void register() {
        receive(LootRulesPayload.TYPE, LootRulesPayload.STREAM_CODEC, ClientLoot::rules);
        receive(OpenEditorPayload.TYPE, OpenEditorPayload.STREAM_CODEC, payload -> open());
        receive(EditorNoticePayload.TYPE, EditorNoticePayload.STREAM_CODEC, ClientLoot::notice);
        receive(EditorHerePayload.TYPE, EditorHerePayload.STREAM_CODEC, payload -> {
            here = payload;
            refresh();
        });
        receive(EditorIndexPayload.TYPE, EditorIndexPayload.STREAM_CODEC, ClientLoot::index);
        receive(StructureLootPayload.TYPE, StructureLootPayload.STREAM_CODEC, payload -> {
            STRUCTURES.put(payload.structure(), payload.tables());
            refresh();
        });
        receive(TableContentsPayload.TYPE, TableContentsPayload.STREAM_CODEC, payload -> {
            TABLES.put(payload.table(), payload);
            refresh();
        });
    }

    private static <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type,
                                                                StreamCodec<RegistryFriendlyByteBuf, T> codec,
                                                                Consumer<T> action) {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, type, codec,
                (payload, context) -> context.queue(() -> action.accept(payload)));
    }

    private static void rules(LootRulesPayload payload) {
        rules = payload.rules().stream().map(sheet -> new ClientRule(sheet, new ActiveRule(sheet.rule().rule()))).toList();
        joined = true;
        forget();
        refresh();
        LISTENERS.forEach(Runnable::run);
    }

    public static void clear() {
        rules = List.of();
        joined = false;
        here = null;
        forget();
        LISTENERS.forEach(Runnable::run);
    }

    private static void forget() {
        revision++;
        INDEX.clear();
        indexAsked = false;
        indexComplete = false;
        STRUCTURES.clear();
        TABLES.clear();
    }

    public static void listen(Runnable listener) {
        LISTENERS.add(listener);
    }

    public static boolean joined() {
        return joined;
    }

    public static boolean serverHasEditor() {
        return NetworkManager.canServerReceive(EditorRequestPayload.TYPE);
    }

    public static List<RuleSheet> sheets() {
        return rules.stream().map(ClientRule::sheet).toList();
    }

    private static void index(EditorIndexPayload payload) {
        if (payload.first()) {
            INDEX.clear();
        }
        INDEX.addAll(payload.entries());
        indexComplete = payload.last();
        refresh();
    }

    private static void notice(EditorNoticePayload payload) {
        if (Minecraft.getInstance().screen instanceof EditorScreen screen) {
            screen.notice(payload.good(), payload.text());
        }
    }

    private static void refresh() {
        if (Minecraft.getInstance().screen instanceof EditorScreen screen) {
            screen.refresh();
        }
    }

    private static void open() {
        Minecraft client = Minecraft.getInstance();
        client.setScreen(new LootHomeScreen(client.screen instanceof EditorScreen ? null : client.screen));
    }

    public static int revision() {
        return revision;
    }

    public static List<ClientRule> rules() {
        return rules;
    }

    public static List<ClientRule> rulesFor(ResourceLocation table, Item item) {
        return rules.stream()
                .filter(rule -> rule.rule().enabled() && rule.reaches(table) && rule.active().matchesItem(item))
                .toList();
    }

    public static EditorHerePayload here() {
        return here;
    }

    public static boolean indexReady() {
        return indexComplete;
    }

    public static List<IndexEntry> index(IndexKind kind) {
        if (!indexAsked) {
            indexAsked = true;
            ask(EditorQuery.INDEX, NO_SUBJECT);
        }
        return INDEX.stream().filter(entry -> entry.kind() == kind).toList();
    }

    public static List<FoundTable> structure(ResourceLocation id) {
        return STRUCTURES.get(id);
    }

    public static TableContentsPayload table(ResourceLocation id) {
        return TABLES.get(id);
    }

    public static void askHere() {
        here = null;
        ask(EditorQuery.HERE, NO_SUBJECT);
    }

    public static void askStructure(ResourceLocation id) {
        ask(EditorQuery.STRUCTURE, id);
    }

    public static void askTable(ResourceLocation id) {
        ask(EditorQuery.TABLE, id);
    }

    private static void ask(EditorQuery query, ResourceLocation subject) {
        NetworkManager.sendToServer(new EditorRequestPayload(query, subject));
    }

    public static void save(NamedRule rule) {
        NetworkManager.sendToServer(new SaveRulePayload(rule));
    }

    public static void remove(ResourceLocation rule) {
        NetworkManager.sendToServer(new RemoveRulePayload(rule));
    }
}
