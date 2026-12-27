package net.pixeldreamstudios.difficultyplus.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;
import net.pixeldreamstudios.difficultyplus.loot.editor.FoundTable;

import java.util.List;

public record StructureLootPayload(ResourceLocation structure, List<FoundTable> tables) implements CustomPacketPayload {

    public static final Type<StructureLootPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DifficultyPlus.MOD_ID, "structure_loot"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StructureLootPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, StructureLootPayload::structure,
            FoundTable.STREAM_CODEC.apply(ByteBufCodecs.list()), StructureLootPayload::tables,
            StructureLootPayload::new);

    @Override
    public Type<StructureLootPayload> type() {
        return TYPE;
    }
}
