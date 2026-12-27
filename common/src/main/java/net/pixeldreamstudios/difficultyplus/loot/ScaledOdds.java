package net.pixeldreamstudios.difficultyplus.loot;

import net.minecraft.world.item.Item;

import java.util.List;

public record ScaledOdds(ActiveRule rule, float multiplier) {

    public static float of(Item item, List<ScaledOdds> odds) {
        float multiplier = OddsPoint.UNCHANGED;
        for (ScaledOdds scaled : odds) {
            if (scaled.rule().matchesItem(item)) {
                multiplier *= scaled.multiplier();
            }
        }
        return Math.min(multiplier, OddsPoint.HIGHEST);
    }
}
