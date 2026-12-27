package net.pixeldreamstudios.difficultyplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.pixeldreamstudios.difficultyplus.loot.RuledRoll;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;

@Mixin(LootTable.class)
public abstract class LootTableRuleMixin {

    @Shadow
    @Final
    private List<LootPool> pools;

    @WrapOperation(
            method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/functions/LootItemFunction;decorate(Ljava/util/function/BiFunction;Ljava/util/function/Consumer;Lnet/minecraft/world/level/storage/loot/LootContext;)Ljava/util/function/Consumer;"))
    private Consumer<ItemStack> difficultyplus$holdLoot(BiFunction<ItemStack, LootContext, ItemStack> functions,
                                                        Consumer<ItemStack> output, LootContext context,
                                                        Operation<Consumer<ItemStack>> original,
                                                        @Share("ruledRoll") LocalRef<RuledRoll> shared) {
        Consumer<ItemStack> decorated = original.call(functions, output, context);
        RuledRoll roll = RuledRoll.begin((LootTable) (Object) this, pools, context, decorated);
        shared.set(roll);
        return roll == null ? decorated : roll;
    }

    @Inject(
            method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootContext;popVisitedElement(Lnet/minecraft/world/level/storage/loot/LootContext$VisitedEntry;)V"))
    private void difficultyplus$ruleLoot(LootContext context, Consumer<ItemStack> output, CallbackInfo info,
                                         @Share("ruledRoll") LocalRef<RuledRoll> shared) {
        RuledRoll roll = shared.get();
        if (roll != null) {
            roll.finish();
        }
    }
}
