package net.pixeldreamstudios.difficultyplus.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;

public record EditorNoticePayload(boolean good, Component text) implements CustomPacketPayload {

    public static final Type<EditorNoticePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DifficultyPlus.MOD_ID, "editor_notice"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EditorNoticePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, EditorNoticePayload::good,
            ComponentSerialization.STREAM_CODEC, EditorNoticePayload::text,
            EditorNoticePayload::new);

    @Override
    public Type<EditorNoticePayload> type() {
        return TYPE;
    }
}
