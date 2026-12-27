package net.pixeldreamstudios.difficultyplus.client.loot;

import net.pixeldreamstudios.difficultyplus.client.gui.PickerOption;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.pixeldreamstudios.difficultyplus.loot.Patterns;
import net.pixeldreamstudios.difficultyplus.loot.editor.IndexKind;

import java.util.List;
import java.util.stream.Stream;

public final class PickerOptions {
    private PickerOptions() {}

    public static List<PickerOption> items() {
        return BuiltInRegistries.ITEM.holders()
                .filter(item -> item.value() != Items.AIR)
                .map(item -> new PickerOption(item.key().location().toString(), item.value().getDescription(),
                        new ItemStack(item)))
                .toList();
    }

    public static List<PickerOption> itemTags() {
        return BuiltInRegistries.ITEM.getTagNames()
                .map(tag -> Patterns.TAG + tag.location())
                .sorted()
                .map(tag -> new PickerOption(tag, LootText.itemName(tag), LootText.itemIcon(tag)))
                .toList();
    }

    public static List<PickerOption> lootTables() {
        return ClientLoot.index(IndexKind.LOOT_TABLE).stream()
                .map(entry -> new PickerOption(entry.id().toString(), Component.literal(LootText.pretty(entry.id())),
                        LootText.tableIcon(entry.table(), entry.id())))
                .toList();
    }

    public static List<PickerOption> structures() {
        ItemStack icon = new ItemStack(Items.FILLED_MAP);
        return Stream.concat(
                ClientLoot.index(IndexKind.STRUCTURE).stream().map(entry -> entry.id().toString()),
                ClientLoot.index(IndexKind.STRUCTURE_TAG).stream().map(entry -> Patterns.TAG + entry.id()))
                .map(pattern -> new PickerOption(pattern, LootText.placeName(pattern), icon))
                .toList();
    }

    public static List<PickerOption> dimensions() {
        ItemStack icon = new ItemStack(Items.ENDER_PEARL);
        return ClientLoot.index(IndexKind.DIMENSION).stream()
                .map(entry -> new PickerOption(entry.id().toString(), LootText.placeName(entry.id().toString()), icon))
                .toList();
    }
}
