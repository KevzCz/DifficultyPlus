package net.pixeldreamstudios.difficultyplus.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

public record Replacement(ReplacementType type, ResourceLocation id, int weight, int minCount, int maxCount) {

    public static final int SAME_COUNT = 0;
    public static final int MAX_COUNT = 9999;
    public static final int MAX_WEIGHT = 9999;
    public static final int DEFAULT_WEIGHT = 1;

    private static final Codec<Replacement> FULL = RecordCodecBuilder.create(instance -> instance.group(
            ReplacementType.CODEC.optionalFieldOf("type", ReplacementType.ITEM).forGetter(Replacement::type),
            ResourceLocation.CODEC.fieldOf("id").forGetter(Replacement::id),
            Codec.intRange(1, MAX_WEIGHT).optionalFieldOf("weight", DEFAULT_WEIGHT).forGetter(Replacement::weight),
            Codec.intRange(SAME_COUNT, MAX_COUNT).optionalFieldOf("min_count", SAME_COUNT)
                    .forGetter(Replacement::minCount),
            Codec.intRange(SAME_COUNT, MAX_COUNT).optionalFieldOf("max_count", SAME_COUNT)
                    .forGetter(Replacement::maxCount)
    ).apply(instance, Replacement::new));

    public static final Codec<Replacement> CODEC =
            Codec.withAlternative(FULL, ResourceLocation.CODEC, Replacement::item);

    public static Replacement item(ResourceLocation id) {
        return new Replacement(ReplacementType.ITEM, id, DEFAULT_WEIGHT, SAME_COUNT, SAME_COUNT);
    }

    public boolean counted() {
        return minCount > SAME_COUNT || maxCount > SAME_COUNT;
    }

    public int highest() {
        return Math.max(minCount, maxCount);
    }

    public int rollCount(RandomSource random) {
        int lowest = Math.max(1, minCount);
        return lowest + random.nextInt(Math.max(1, highest() - lowest + 1));
    }
}
