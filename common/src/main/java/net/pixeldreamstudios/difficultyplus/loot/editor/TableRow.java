package net.pixeldreamstudios.difficultyplus.loot.editor;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

public record TableRow(ResourceLocation item, float chance, int minCount, int maxCount, String via) {

    public static final String DIRECT = "";

    public static final StreamCodec<ByteBuf, TableRow> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, TableRow::item,
            ByteBufCodecs.FLOAT, TableRow::chance,
            ByteBufCodecs.VAR_INT, TableRow::minCount,
            ByteBufCodecs.VAR_INT, TableRow::maxCount,
            ByteBufCodecs.STRING_UTF8, TableRow::via,
            TableRow::new);
}
