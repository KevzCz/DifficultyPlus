package net.pixeldreamstudios.difficultyplus.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;

public record RemoveRulePayload(ResourceLocation rule) implements CustomPacketPayload {

    public static final Type<RemoveRulePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DifficultyPlus.MOD_ID, "remove_rule"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RemoveRulePayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, RemoveRulePayload::rule, RemoveRulePayload::new);

    @Override
    public Type<RemoveRulePayload> type() {
        return TYPE;
    }
}
