package net.pixeldreamstudios.difficultyplus.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.pixeldreamstudios.difficultyplus.loot.RuleSheet;
import net.pixeldreamstudios.difficultyplus.loot.editor.RuleEditorServer;

import java.util.function.Consumer;

public final class DPNetwork {
    private DPNetwork() {}

    public static void registerRequests() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S,
                EditorRequestPayload.TYPE, EditorRequestPayload.STREAM_CODEC,
                (payload, context) -> onServer(context, player -> RuleEditorServer.answer(player, payload)));
        NetworkManager.registerReceiver(NetworkManager.Side.C2S,
                SaveRulePayload.TYPE, SaveRulePayload.STREAM_CODEC,
                (payload, context) -> onServer(context, player -> RuleEditorServer.save(player, payload)));
        NetworkManager.registerReceiver(NetworkManager.Side.C2S,
                RemoveRulePayload.TYPE, RemoveRulePayload.STREAM_CODEC,
                (payload, context) -> onServer(context, player -> RuleEditorServer.remove(player, payload)));
    }

    private static void onServer(NetworkManager.PacketContext context, Consumer<ServerPlayer> action) {
        context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) {
                action.accept(player);
            }
        });
    }

    public static void registerServer() {
        if (Platform.getEnvironment() == Env.CLIENT) {
            return;
        }
        NetworkManager.registerS2CPayloadType(ZoneTablePayload.TYPE, ZoneTablePayload.STREAM_CODEC);
        NetworkManager.registerS2CPayloadType(ZoneChunkPayload.TYPE, ZoneChunkPayload.STREAM_CODEC);
        NetworkManager.registerS2CPayloadType(PlayerLevelPayload.TYPE, PlayerLevelPayload.STREAM_CODEC);
        NetworkManager.registerS2CPayloadType(LootRulesPayload.TYPE, LootRulesPayload.STREAM_CODEC);
        NetworkManager.registerS2CPayloadType(OpenEditorPayload.TYPE, OpenEditorPayload.STREAM_CODEC);
        NetworkManager.registerS2CPayloadType(EditorNoticePayload.TYPE, EditorNoticePayload.STREAM_CODEC);
        NetworkManager.registerS2CPayloadType(EditorHerePayload.TYPE, EditorHerePayload.STREAM_CODEC);
        NetworkManager.registerS2CPayloadType(EditorIndexPayload.TYPE, EditorIndexPayload.STREAM_CODEC);
        NetworkManager.registerS2CPayloadType(StructureLootPayload.TYPE, StructureLootPayload.STREAM_CODEC);
        NetworkManager.registerS2CPayloadType(TableContentsPayload.TYPE, TableContentsPayload.STREAM_CODEC);
    }

    public static boolean send(ServerPlayer player, CustomPacketPayload payload) {
        if (!NetworkManager.canPlayerReceive(player, payload.type())) {
            return false;
        }
        NetworkManager.sendToPlayer(player, payload);
        return true;
    }

    public static void sendLootRules(MinecraftServer server) {
        LootRulesPayload payload = new LootRulesPayload(RuleSheet.all(server));
        server.getPlayerList().getPlayers().forEach(player -> send(player, payload));
    }

    public static void sendLootRules(ServerPlayer player) {
        send(player, new LootRulesPayload(RuleSheet.all(player.server)));
    }
}
