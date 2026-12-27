package net.pixeldreamstudios.difficultyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.storage.loot.LootTable;
import net.pixeldreamstudios.difficultyplus.loot.LootSpot;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(TrialSpawner.class)
public abstract class TrialSpawnerLootMixin {

    @WrapMethod(method = "ejectReward")
    private void difficultyplus$rememberSpot(ServerLevel level, BlockPos pos, ResourceKey<LootTable> table,
                                             Operation<Void> original) {
        LootSpot.during(pos, () -> original.call(level, pos, table));
    }
}
