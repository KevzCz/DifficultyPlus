package net.pixeldreamstudios.difficultyplus.loot;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;

public final class ModifiedLoot {

    private ModifiedLoot() {}

    public static ObjectArrayList<ItemStack> modify(LootTable table, LootContext context, ObjectArrayList<ItemStack> loot,
                                                    UnaryOperator<ObjectArrayList<ItemStack>> modifiers) {
        RuledRoll roll = ((RuleTrailAccess) context).difficultyplus$ruleTrail().recall(table);
        if (roll == null) {
            return modifiers.apply(loot);
        }
        Set<ItemStack> rolled = Collections.newSetFromMap(new IdentityHashMap<>());
        rolled.addAll(loot);
        ObjectArrayList<ItemStack> modified = roll.around(() -> modifiers.apply(loot));
        List<ItemStack> added = modified.stream().filter(stack -> !rolled.contains(stack)).toList();
        if (added.isEmpty()) {
            return modified;
        }
        modified.removeIf(stack -> !rolled.contains(stack));
        roll.later(added, modified::add);
        return modified;
    }
}
