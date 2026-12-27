package net.pixeldreamstudios.difficultyplus.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

public record RuleOutcome(RuleAction action, float chance, boolean all, List<Replacement> with) {

    public static final float ALWAYS = 1.0F;

    public static final RuleOutcome REMOVE = new RuleOutcome(RuleAction.REMOVE, ALWAYS, false, List.of());

    public static final Codec<RuleOutcome> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RuleAction.CODEC.optionalFieldOf("action", RuleAction.REMOVE).forGetter(RuleOutcome::action),
            Codec.floatRange(0.0F, ALWAYS).optionalFieldOf("chance", ALWAYS).forGetter(RuleOutcome::chance),
            Codec.BOOL.optionalFieldOf("give_all", false).forGetter(RuleOutcome::all),
            CompactList.of(Replacement.CODEC).optionalFieldOf("with", List.of())
                    .forGetter(RuleOutcome::with)
    ).apply(instance, RuleOutcome::new));
}
