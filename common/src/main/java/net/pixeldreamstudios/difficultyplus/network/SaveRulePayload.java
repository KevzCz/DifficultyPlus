package net.pixeldreamstudios.difficultyplus.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;
import net.pixeldreamstudios.difficultyplus.loot.NamedRule;

public record SaveRulePayload(NamedRule rule) implements CustomPacketPayload {

    public static final Type<SaveRulePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DifficultyPlus.MOD_ID, "save_rule"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaveRulePayload> STREAM_CODEC = StreamCodec.composite(
            PackedJson.of(NamedRule.CODEC), SaveRulePayload::rule, SaveRulePayload::new);

    @Override
    public Type<SaveRulePayload> type() {
        return TYPE;
    }
}
