package net.pixeldreamstudios.difficultyplus.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

public record NamedRule(ResourceLocation id, LootRule rule, RuleSource source) {

    public static final Codec<NamedRule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(NamedRule::id),
            LootRule.CODEC.fieldOf("rule").forGetter(NamedRule::rule),
            RuleSource.CODEC.fieldOf("source").forGetter(NamedRule::source)
    ).apply(instance, NamedRule::new));
}
