package net.pixeldreamstudios.difficultyplus.item;

import net.dungeon_difficulty.DungeonDifficulty;
import net.dungeon_difficulty.logic.ItemScaling;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.HashMap;
import java.util.Map;

final class LostScaling {

    private record Key(Holder<Attribute> attribute, ResourceLocation id, AttributeModifier.Operation operation, EquipmentSlotGroup slot) {}

    private LostScaling() {}

    static void clear(ItemStack stack) {
        if (stack.has(DataComponents.UNBREAKABLE) && !ItemScaling.isScaled(stack) && present(stack)) {
            ItemScaling.removeScaling(stack);
        }
    }

    private static boolean present(ItemStack stack) {
        Map<Key, Double> current = amounts(stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY));
        if (current.keySet().stream().anyMatch(key -> key.id().getNamespace().equals(DungeonDifficulty.MODID))) {
            return true;
        }
        Map<Key, Double> original = amounts(original(stack.getItem()));
        return current.keySet().equals(original.keySet()) && !current.equals(original);
    }

    private static ItemAttributeModifiers original(Item item) {
        ItemAttributeModifiers component = item.components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        return component.modifiers().isEmpty() ? item.getDefaultAttributeModifiers() : component;
    }

    private static Map<Key, Double> amounts(ItemAttributeModifiers modifiers) {
        Map<Key, Double> amounts = new HashMap<>();
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            AttributeModifier modifier = entry.modifier();
            amounts.put(new Key(entry.attribute(), modifier.id(), modifier.operation(), entry.slot()), modifier.amount());
        }
        return amounts;
    }
}
