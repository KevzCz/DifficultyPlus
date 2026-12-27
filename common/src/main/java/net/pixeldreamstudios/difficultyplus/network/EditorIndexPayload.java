package net.pixeldreamstudios.difficultyplus.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;
import net.pixeldreamstudios.difficultyplus.loot.editor.IndexEntry;

import java.util.List;

public record EditorIndexPayload(boolean first, boolean last, List<IndexEntry> entries) implements CustomPacketPayload {

    public static final Type<EditorIndexPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DifficultyPlus.MOD_ID, "editor_index"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EditorIndexPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, EditorIndexPayload::first,
            ByteBufCodecs.BOOL, EditorIndexPayload::last,
            IndexEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), EditorIndexPayload::entries,
            EditorIndexPayload::new);

    @Override
    public Type<EditorIndexPayload> type() {
        return TYPE;
    }
}
