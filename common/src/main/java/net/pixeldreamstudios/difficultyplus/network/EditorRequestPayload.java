package net.pixeldreamstudios.difficultyplus.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;
import net.pixeldreamstudios.difficultyplus.loot.editor.EditorQuery;

public record EditorRequestPayload(EditorQuery query, ResourceLocation subject) implements CustomPacketPayload {

    private static final StreamCodec<ByteBuf, EditorQuery> QUERY = ByteBufCodecs.idMapper(
            index -> EditorQuery.values()[index], EditorQuery::ordinal);

    public static final Type<EditorRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DifficultyPlus.MOD_ID, "editor_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EditorRequestPayload> STREAM_CODEC = StreamCodec.composite(
            QUERY, EditorRequestPayload::query,
            ResourceLocation.STREAM_CODEC, EditorRequestPayload::subject,
            EditorRequestPayload::new);

    @Override
    public Type<EditorRequestPayload> type() {
        return TYPE;
    }
}
