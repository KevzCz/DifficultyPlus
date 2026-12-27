package net.pixeldreamstudios.difficultyplus.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;
import net.pixeldreamstudios.difficultyplus.loot.editor.FoundTable;

import java.util.List;
import java.util.Optional;

public record EditorHerePayload(Optional<Integer> level, ResourceLocation dimension, Optional<ResourceLocation> structure, List<FoundTable> looked) implements CustomPacketPayload {

    public static final Type<EditorHerePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DifficultyPlus.MOD_ID, "editor_here"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EditorHerePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(ByteBufCodecs.VAR_INT), EditorHerePayload::level,
            ResourceLocation.STREAM_CODEC, EditorHerePayload::dimension,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), EditorHerePayload::structure,
            FoundTable.STREAM_CODEC.apply(ByteBufCodecs.list()), EditorHerePayload::looked,
            EditorHerePayload::new);

    @Override
    public Type<EditorHerePayload> type() {
        return TYPE;
    }
}
