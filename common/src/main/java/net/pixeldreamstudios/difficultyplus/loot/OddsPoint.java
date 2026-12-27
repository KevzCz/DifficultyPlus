package net.pixeldreamstudios.difficultyplus.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;

import java.util.List;

public record OddsPoint(int level, float multiplier) {

    public static final float UNCHANGED = 1.0F;
    public static final float HIGHEST = 10.0F;

    public static final Codec<OddsPoint> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, LootRule.HIGHEST_LEVEL).fieldOf("level").forGetter(OddsPoint::level),
            Codec.floatRange(0.0F, HIGHEST).fieldOf("multiplier").forGetter(OddsPoint::multiplier)
    ).apply(instance, OddsPoint::new));

    public static float at(List<OddsPoint> points, int level) {
        OddsPoint lower = null;
        OddsPoint upper = null;
        for (OddsPoint point : points) {
            if (point.level() <= level && (lower == null || point.level() > lower.level())) {
                lower = point;
            }
            if (point.level() >= level && (upper == null || point.level() < upper.level())) {
                upper = point;
            }
        }
        if (lower == null || upper == null) {
            OddsPoint only = lower == null ? upper : lower;
            return only == null ? UNCHANGED : only.multiplier();
        }
        if (lower.level() == upper.level()) {
            return lower.multiplier();
        }
        float progress = (level - lower.level()) / (float) (upper.level() - lower.level());
        return Mth.lerp(progress, lower.multiplier(), upper.multiplier());
    }
}
