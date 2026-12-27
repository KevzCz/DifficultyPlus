package net.pixeldreamstudios.difficultyplus.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;
import net.pixeldreamstudios.difficultyplus.loot.RuleSheet;

import java.util.List;

public record LootRulesPayload(List<RuleSheet> rules) implements CustomPacketPayload {

    public static final Type<LootRulesPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DifficultyPlus.MOD_ID, "loot_rules"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LootRulesPayload> STREAM_CODEC = StreamCodec.composite(
            PackedJson.of(RuleSheet.CODEC.listOf()), LootRulesPayload::rules, LootRulesPayload::new);

    @Override
    public Type<LootRulesPayload> type() {
        return TYPE;
    }
}
