package net.pixeldreamstudios.difficultyplus.client.gui;

import net.minecraft.network.chat.Component;

public record MenuOption(Component label, Component help, boolean current, Runnable pick) {

    public MenuOption(Component label, boolean current, Runnable pick) {
        this(label, Component.empty(), current, pick);
    }
}
