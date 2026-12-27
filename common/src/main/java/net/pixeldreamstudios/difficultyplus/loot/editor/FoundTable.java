package net.pixeldreamstudios.difficultyplus.loot.editor;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record FoundTable(ResourceLocation table, List<FoundIn> where) {

    private static final StreamCodec<ByteBuf, FoundIn> WHERE = ByteBufCodecs.idMapper(
            index -> FoundIn.values()[index], FoundIn::ordinal);

    public static final StreamCodec<ByteBuf, FoundTable> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, FoundTable::table,
            WHERE.apply(ByteBufCodecs.list()), FoundTable::where,
            FoundTable::new);
}
