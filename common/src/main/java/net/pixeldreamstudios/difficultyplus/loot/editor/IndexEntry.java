package net.pixeldreamstudios.difficultyplus.loot.editor;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

public record IndexEntry(IndexKind kind, ResourceLocation id, TableKind table) {

    public static final StreamCodec<ByteBuf, IndexEntry> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(index -> IndexKind.values()[index], IndexKind::ordinal), IndexEntry::kind,
            ResourceLocation.STREAM_CODEC, IndexEntry::id,
            ByteBufCodecs.idMapper(index -> TableKind.values()[index], TableKind::ordinal), IndexEntry::table,
            IndexEntry::new);
}
