package net.pixeldreamstudios.difficultyplus.client.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public record PickerOption(String value, Component name, ItemStack icon) {}
