package net.pixeldreamstudios.difficultyplus.mixin;

import net.minecraft.world.level.storage.loot.LootContext;
import net.pixeldreamstudios.difficultyplus.loot.RuleTrail;
import net.pixeldreamstudios.difficultyplus.loot.RuleTrailAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LootContext.class)
public abstract class LootContextMixin implements RuleTrailAccess {

    @Unique
    private RuleTrail difficultyplus$trail;

    @Override
    public RuleTrail difficultyplus$ruleTrail() {
        if (difficultyplus$trail == null) {
            difficultyplus$trail = new RuleTrail();
        }
        return difficultyplus$trail;
    }
}
