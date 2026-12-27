package net.pixeldreamstudios.difficultyplus.internal.effect;

import net.minecraft.resources.ResourceLocation;
import net.pixeldreamstudios.difficultyplus.DifficultyPlus;
import net.pixeldreamstudios.difficultyplus.api.DifficultyPlusAPI;

public final class BuiltInEffects {

    public static final ResourceLocation ATTRIBUTE = id("attribute");
    public static final ResourceLocation STATUS_EFFECT = id("status_effect");
    public static final ResourceLocation DAMAGE_OVER_TIME = id("damage_over_time");

    private BuiltInEffects() {}

    public static void register() {
        DifficultyPlusAPI.zoneEffects().register(ATTRIBUTE, AttributeEffect::fromJson);
        DifficultyPlusAPI.zoneEffects().register(STATUS_EFFECT, StatusEffectZoneEffect::fromJson);
        DifficultyPlusAPI.zoneEffects().register(DAMAGE_OVER_TIME, DamageOverTimeEffect::fromJson);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(DifficultyPlus.MOD_ID, path);
    }
}
