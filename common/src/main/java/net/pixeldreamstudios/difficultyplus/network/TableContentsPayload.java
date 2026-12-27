package net.pixeldreamstudios.difficultyplus.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;
import net.pixeldreamstudios.difficultyplus.loot.editor.TableRow;

import java.util.List;

public record TableContentsPayload(ResourceLocation table, List<TableRow> rows, List<ResourceLocation> insideOf, int unread) implements CustomPacketPayload {

    public static final Type<TableContentsPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DifficultyPlus.MOD_ID, "table_contents"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TableContentsPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, TableContentsPayload::table,
            TableRow.STREAM_CODEC.apply(ByteBufCodecs.list()), TableContentsPayload::rows,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), TableContentsPayload::insideOf,
            ByteBufCodecs.VAR_INT, TableContentsPayload::unread,
            TableContentsPayload::new);

    @Override
    public Type<TableContentsPayload> type() {
        return TYPE;
    }
}
