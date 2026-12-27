package net.pixeldreamstudios.difficultyplus.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.util.List;

public record RuleSheet(NamedRule rule, List<ResourceLocation> reachedFrom) {

    public static final Codec<RuleSheet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            NamedRule.CODEC.fieldOf("rule").forGetter(RuleSheet::rule),
            ResourceLocation.CODEC.listOf().optionalFieldOf("reached_from", List.of()).forGetter(RuleSheet::reachedFrom)
    ).apply(instance, RuleSheet::new));

    public static List<RuleSheet> all(MinecraftServer server) {
        return LootRules.all().stream()
                .map(named -> new RuleSheet(named, TableNesting.containing(server, named.rule())))
                .toList();
    }
}
